package de.pau.schienenwelt;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import de.pau.schienenwelt.strecke.HaltestelleBE;
import de.pau.schienenwelt.strecke.SignalBlock;
import de.pau.schienenwelt.strecke.Streckenblock;
import de.pau.schienenwelt.strecke.TempoBE;
import de.pau.schienenwelt.zug.Gleisweg;
import de.pau.schienenwelt.zug.WagenSpec;
import de.pau.schienenwelt.zug.Zug;
import de.pau.schienenwelt.zug.ZugTyp;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Automatischer Test, der nur laeuft, wenn die Umgebungsvariable SCHIENENWELT_SELBSTTEST=1 gesetzt ist
 * (im GitHub-Build). Baut eine Testschleife, faehrt alle Zuege und prueft Signale, Tafeln und Kollision.
 */
public final class Selbsttest {
    private static final Logger LOG = LogUtils.getLogger();
    private static final int X0 = 0, X1 = 120, Z0 = 0, Z1 = 60, Y = 100;

    private record Schritt(String name, Consumer<ServerLevel> start, BiFunction<ServerLevel, Integer, Boolean> tick) {}

    private static final Deque<Schritt> SCHRITTE = new ArrayDeque<>();
    private static Schritt aktuell;
    private static int zeit;
    private static int fehler;
    private static final List<Zug> ZUEGE = new ArrayList<>();
    private static double strecke;
    private static boolean warSchnell;
    private static boolean zwangGesehen;
    private static double maxV;
    private static boolean schienenFehler;

    public static void anmelden() {
        if (!"1".equals(System.getenv("SCHIENENWELT_SELBSTTEST")))
            return;
        LOG.info("SELBSTTEST aktiv");
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, e -> planen(e.getServer()));
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, e -> tick(e.getServer()));
    }

    private static void ok(String text) {
        LOG.info("SELBSTTEST OK: " + text);
    }

    private static void fehler(String text) {
        fehler++;
        LOG.error("SELBSTTEST FEHLER: " + text);
    }

    private static void schiene(ServerLevel l, int x, int y, int z, RailShape s) {
        l.setBlock(new BlockPos(x, y - 1, z), Blocks.STONE.defaultBlockState(), 2);
        l.setBlock(new BlockPos(x, y, z), Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, s), 2);
    }

    private static void bauen(ServerLevel l) {
        for (int cx = -2; cx <= 9; cx++)
            for (int cz = -2; cz <= 5; cz++)
                l.setChunkForced(cx, cz, true);
        for (int lauf = 0; lauf < 2; lauf++) {
            for (int x = X0 + 1; x < X1; x++)
                schiene(l, x, Y, Z0, RailShape.EAST_WEST);
            for (int z = Z0 + 1; z < Z1; z++) {
                schiene(l, X0, Y, z, RailShape.NORTH_SOUTH);
                schiene(l, X1, Y, z, RailShape.NORTH_SOUTH);
            }
            for (int x = X0 + 1; x < X1; x++) {
                if (x == 40)
                    schiene(l, x, Y, Z1, RailShape.ASCENDING_EAST);
                else if (x > 40 && x < 50) {
                    l.setBlock(new BlockPos(x, Y, Z1), Blocks.STONE.defaultBlockState(), 2);
                    schiene(l, x, Y + 1, Z1, RailShape.EAST_WEST);
                } else if (x == 50)
                    schiene(l, x, Y, Z1, RailShape.ASCENDING_WEST);
                else
                    schiene(l, x, Y, Z1, RailShape.EAST_WEST);
            }
            schiene(l, X0, Y, Z0, RailShape.SOUTH_EAST);
            schiene(l, X1, Y, Z0, RailShape.SOUTH_WEST);
            schiene(l, X1, Y, Z1, RailShape.NORTH_WEST);
            schiene(l, X0, Y, Z1, RailShape.NORTH_EAST);
        }
        // Pruefen, ob alle Formen stimmen
        int falsch = 0;
        for (int x = X0 + 1; x < X1; x++)
            if (Gleisweg.form(l, new BlockPos(x, Y, Z0)) != RailShape.EAST_WEST)
                falsch++;
        if (falsch > 0)
            fehler("Testschleife: " + falsch + " Schienen haben falsche Form");
        else
            ok("Testschleife gebaut");
    }

    private static Zug setzen(ServerLevel l, ZugTyp typ, int wagen, int nasenX) {
        Gleisweg spitze = Gleisweg.ausBlick(l, new BlockPos(nasenX, Y, Z0), new Vec3(1, 0, 0));
        Zug zug = new Zug(Schienenwelt.ZUG.get(), l);
        if (spitze == null || !zug.einrichten(typ, wagen, 0, spitze)) {
            fehler(typ.id + ": konnte nicht aufgegleist werden");
            return null;
        }
        l.addFreshEntity(zug);
        ZUEGE.add(zug);
        return zug;
    }

    private static void aufraeumen() {
        for (Zug z : ZUEGE)
            z.discard();
        ZUEGE.clear();
    }

    private static boolean pruefeAchsen(ServerLevel l, Zug zug) {
        Gleisweg[] achsen = zug.testAchsen();
        for (Gleisweg g : achsen)
            if (!g.aufSchiene(l))
                return false;
        // Abstand der Drehgestelle eines Wagens darf nicht groesser als der Sollabstand sein
        double[] st = zug.standServer();
        List<WagenSpec> w = zug.wagen();
        for (int i = 0; i < w.size(); i++) {
            double dx = st[i * 6] - st[i * 6 + 3], dy = st[i * 6 + 1] - st[i * 6 + 4], dz = st[i * 6 + 2] - st[i * 6 + 5];
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d > w.get(i).abstand() + 0.05 || d < w.get(i).abstand() * 0.6)
                return false;
        }
        return true;
    }

    private static void planen(MinecraftServer server) {
        SCHRITTE.add(new Schritt("bauen", Selbsttest::bauen, (l, t) -> t > 20));
        for (ZugTyp typ : ZugTyp.values()) {
            SCHRITTE.add(new Schritt("fahren " + typ.id, l -> {
                strecke = 0;
                maxV = 0;
                schienenFehler = false;
                Zug z = setzen(l, typ, typ.standardWagen, 110);
                if (z != null)
                    z.testSteuern(1, 1.0, 0);
            }, (l, t) -> {
                if (ZUEGE.isEmpty())
                    return true;
                Zug z = ZUEGE.get(0);
                strecke += z.testV() / 20;
                maxV = Math.max(maxV, z.testV());
                if (!pruefeAchsen(l, z))
                    schienenFehler = true;
                if (t == 500)
                    z.testSteuern(1, -1, 4);
                if (t > 500 && z.testV() == 0 || t > 1100) {
                    if (schienenFehler)
                        fehler(typ.id + ": Drehgestell nicht auf der Schiene oder falscher Abstand");
                    if (strecke < 30)
                        fehler(typ.id + ": faehrt nicht (nur " + (int) strecke + " m)");
                    else if (z.testV() > 0)
                        fehler(typ.id + ": haelt nicht an");
                    else
                        ok(typ.id + ": " + (int) strecke + " m gefahren, max " + Math.round(maxV * 3.6) + " km/h, "
                            + "Laenge " + (int) z.gesamtlaenge() + " m, Schleife mit Kurven und Rampe ok");
                    aufraeumen();
                    return true;
                }
                return false;
            }));
        }
        // Ein ICE mit 13 Wagen muss auch um die ganze Schleife passen
        SCHRITTE.add(new Schritt("ICE lang", l -> {
            Zug z = setzen(l, ZugTyp.ICE4, 13, 110);
            if (z != null)
                ok("ICE 4 mit 13 Wagen aufgegleist (" + (int) z.gesamtlaenge() + " m)");
        }, (l, t) -> {
            aufraeumen();
            return true;
        }));
        // Signal: Halt zeigend, Zug muss zwangsgebremst werden
        SCHRITTE.add(new Schritt("Signal", l -> {
            zwangGesehen = false;
            BlockPos sp = new BlockPos(95, Y, Z0 - 2);
            l.setBlock(sp, Schienenwelt.SIGNAL.get().defaultBlockState().setValue(Streckenblock.FACING, Direction.WEST)
                .setValue(SignalBlock.FAHRT, false), 3);
            Zug z = setzen(l, ZugTyp.BR612, 2, 50);
            if (z != null)
                z.testSteuern(1, 1.0, 0);
        }, (l, t) -> {
            if (ZUEGE.isEmpty())
                return true;
            Zug z = ZUEGE.get(0);
            if (z.testZwang())
                zwangGesehen = true;
            if (t == 40) {
                boolean gefunden = z.testEreignisse().stream().anyMatch(e -> e.startsWith(Zug.E_SIGNAL + ":"));
                if (gefunden)
                    ok("Signal wird erkannt: " + z.testEreignisse());
                else
                    fehler("Signal wird nicht erkannt: " + z.testEreignisse());
            }
            if (t > 700) {
                if (zwangGesehen)
                    ok("Zwangsbremsung vor Halt zeigendem Signal ausgeloest");
                else
                    fehler("keine Zwangsbremsung am Signal");
                double nase = z.standServer()[0];
                if (nase > 97)
                    fehler("Zug ist am Signal vorbeigefahren (Nase bei x=" + (int) nase + ")");
                else
                    ok("Zug steht vor dem Signal (Nase bei x=" + (int) nase + ")");
                aufraeumen();
                l.setBlock(new BlockPos(95, Y, Z0 - 2), Blocks.AIR.defaultBlockState(), 3);
                return true;
            }
            return false;
        }));
        // Geschwindigkeitstafel, Bahnhof und Tempomat
        SCHRITTE.add(new Schritt("Tafel und Bahnhof", l -> {
            BlockPos tp = new BlockPos(60, Y, Z0 - 2);
            l.setBlock(tp, Schienenwelt.TEMPOTAFEL.get().defaultBlockState().setValue(Streckenblock.FACING, Direction.WEST), 3);
            if (l.getBlockEntity(tp) instanceof TempoBE tafel)
                tafel.setzeKmh(40);
            BlockPos hp = new BlockPos(100, Y, Z0 + 2);
            l.setBlock(hp, Schienenwelt.BAHNHOFSSCHILD.get().defaultBlockState(), 3);
            if (l.getBlockEntity(hp) instanceof HaltestelleBE halt)
                halt.setzeName("Teststadt");
            Zug z = setzen(l, ZugTyp.TALENT2, 3, 40);
            if (z != null)
                z.testAfb(80);
            if (z != null)
                z.testSteuern(1, 0, 0);
        }, (l, t) -> {
            if (ZUEGE.isEmpty())
                return true;
            Zug z = ZUEGE.get(0);
            if (t == 30) {
                List<String> e = z.testEreignisse();
                if (e.stream().anyMatch(s -> s.contains("Teststadt")))
                    ok("Bahnhof erkannt: " + e);
                else
                    fehler("Bahnhof nicht erkannt: " + e);
                if (e.stream().anyMatch(s -> s.startsWith(Zug.E_TEMPO + ":")))
                    ok("Geschwindigkeitstafel erkannt");
                else
                    fehler("Geschwindigkeitstafel nicht erkannt: " + e);
            }
            if (t > 30 && z.testV() * 3.6 > 47 && z.testLimit() == 40)
                fehler("Tempomat haelt 40 km/h nicht ein: " + Math.round(z.testV() * 3.6));
            if (t == 600) {
                if (z.testLimit() == 40)
                    ok("Hoechstgeschwindigkeit 40 nach der Tafel uebernommen, AFB faehrt " + Math.round(z.testV() * 3.6) + " km/h");
                else
                    fehler("Tafel nicht uebernommen, Limit " + z.testLimit());
                if (z.testZwang())
                    fehler("unerwartete Zwangsbremsung mit AFB");
                aufraeumen();
                l.setBlock(new BlockPos(60, Y, Z0 - 2), Blocks.AIR.defaultBlockState(), 3);
                l.setBlock(new BlockPos(100, Y, Z0 + 2), Blocks.AIR.defaultBlockState(), 3);
                return true;
            }
            return false;
        }));
        // Kollision: B faehrt auf stehenden Zug A auf und muss stoppen
        SCHRITTE.add(new Schritt("Kollision", l -> {
            Zug a = setzen(l, ZugTyp.RS1, 1, 115);
            Zug b = setzen(l, ZugTyp.RS1, 1, 60);
            if (b != null)
                b.testSteuern(1, 1.0, 0);
            if (a != null)
                a.testSteuern(0, 0, 0);
        }, (l, t) -> {
            if (ZUEGE.size() < 2)
                return true;
            Zug a = ZUEGE.get(0), b = ZUEGE.get(1);
            if (t > 600) {
                double heckA = a.standServer()[a.standServer().length - 3] - 4;
                double naseB = b.standServer()[0];
                if (naseB < heckA + 2 && b.testV() == 0)
                    ok("Kollision erkannt, Zug B steht (Nase " + (int) naseB + ", Heck A " + (int) heckA + ")");
                else
                    fehler("Kollision nicht erkannt: Nase B " + (int) naseB + ", Heck A " + (int) heckA + ", v " + b.testV());
                aufraeumen();
                return true;
            }
            return false;
        }));
        SCHRITTE.add(new Schritt("Ende", l -> {
            if (fehler == 0)
                LOG.info("SELBSTTEST FERTIG: alle Tests bestanden");
            else
                LOG.error("SELBSTTEST FERTIG: " + fehler + " Fehler");
            server.halt(false);
        }, (l, t) -> false));
    }

    private static void tick(MinecraftServer server) {
        ServerLevel l = server.overworld();
        try {
            if (aktuell == null) {
                aktuell = SCHRITTE.poll();
                if (aktuell == null)
                    return;
                zeit = 0;
                LOG.info("SELBSTTEST Schritt: " + aktuell.name());
                aktuell.start().accept(l);
            }
            if (aktuell.tick().apply(l, zeit++))
                aktuell = null;
        } catch (Exception e) {
            fehler("Ausnahme in " + (aktuell == null ? "?" : aktuell.name()) + ": " + e);
            LOG.error("SELBSTTEST Ausnahme", e);
            aktuell = null;
        }
    }

    private Selbsttest() {}
}
