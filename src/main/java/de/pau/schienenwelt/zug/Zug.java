package de.pau.schienenwelt.zug;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import de.pau.schienenwelt.Klaenge;
import de.pau.schienenwelt.Netz;
import de.pau.schienenwelt.strecke.HaltestelleBE;
import de.pau.schienenwelt.strecke.SignalBlock;
import de.pau.schienenwelt.strecke.Streckenblock;
import de.pau.schienenwelt.strecke.Streckenregister;
import de.pau.schienenwelt.strecke.TempoBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Ein ganzer Zug als eine Entity. Jeder Wagen hat zwei Drehgestelle, die einzeln auf den Schienen
 * laufen. Alle Drehgestelle werden immer um dieselbe Strecke bewegt, dadurch bleiben die Abstaende exakt.
 */
public class Zug extends Entity {
    // ------------------------------------------------------------------ synchronisierte Daten
    private static final EntityDataAccessor<String> D_TYP = SynchedEntityData.defineId(Zug.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> D_WAGEN = SynchedEntityData.defineId(Zug.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> D_LACK = SynchedEntityData.defineId(Zug.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> D_LINIE = SynchedEntityData.defineId(Zug.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> D_ZIEL = SynchedEntityData.defineId(Zug.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> D_V = SynchedEntityData.defineId(Zug.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> D_HEBEL = SynchedEntityData.defineId(Zug.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> D_TUER = SynchedEntityData.defineId(Zug.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> D_AFB = SynchedEntityData.defineId(Zug.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> D_ZUSTAND = SynchedEntityData.defineId(Zug.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> D_ENDE = SynchedEntityData.defineId(Zug.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> D_SITZE = SynchedEntityData.defineId(Zug.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> D_INFO = SynchedEntityData.defineId(Zug.class, EntityDataSerializers.COMPOUND_TAG);

    // Bits in D_ZUSTAND
    public static final int B_VOR = 1, B_RUECK = 2, B_LICHT = 4, B_TUER = 8, B_AFB = 16, B_ZWANG = 32,
        B_SIFA_WARN = 64, B_LZB_WARN = 128, B_SIFA = 256, B_PZB = 512, B_ANSAGEN = 1024, B_TUER_L = 2048,
        B_TUER_R = 4096, B_BREMST = 8192, B_SCHNELL = 16384, B_BLOCKIERT = 32768;

    // Aktionen aus dem Fuehrerstand
    public static final int A_RICHTUNG = 0, A_TUEREN = 1, A_LICHT = 2, A_AFB = 3, A_SIFA = 4,
        A_HORN_TIEF_AN = 5, A_HORN_TIEF_AUS = 6, A_HORN_HOCH_AN = 7, A_HORN_HOCH_AUS = 8;

    // Ereignisarten auf der Strecke
    public static final int E_SIGNAL = 0, E_TEMPO = 1, E_HALT = 2, E_ENDE = 3;

    private static final double LZB_BREMSE = 0.6;

    // ------------------------------------------------------------------ Server-Zustand
    private Gleisweg[] achsen;
    private double[] stand;
    private double v;
    private int sinn = 1;
    private double hebel;
    private int richtung;
    private boolean licht = true;
    private boolean tuerOffen;
    private double tuerAnteil;
    private int schliessZeit;
    private boolean afb;
    private double afbZiel;
    private boolean zwang;
    private boolean schnell;
    private int zwangZeit;
    private int sifaZeit;
    private boolean sifaAn = true;
    private boolean pzbAn = true;
    private boolean ansagenAn = true;
    private int eingabe;
    private int lzbWarnZeit;
    private int limitKmh = -1;
    private final Map<UUID, Integer> sitze = new HashMap<>();
    private final List<Ereignis> ereignisse = new ArrayList<>();
    private String angesagt = "";
    private String aktuelleStation = "";
    private double erlaubt = 99;
    private int zielKmh = -1;
    private double zielDist;
    private boolean warVorherInFahrt;
    private boolean hornTief, hornHoch;
    /** Nur fuer den automatischen Selbsttest: faehrt ohne Spieler im Fuehrerstand. */
    private boolean testModus;

    // ------------------------------------------------------------------ Client-Zustand
    public double[] standAlt;
    public double[] standNeu;
    private boolean frisch;
    public float tuerAnimAlt, tuerAnim;
    public double fahrweg;

    private List<WagenSpec> wagenCache;
    private String cacheSchluessel = "";

    private static final class Ereignis {
        final int art;
        double dist;
        final int wert;
        final String text;
        final BlockPos pos;
        boolean fahrt;
        boolean ausgeloest;

        Ereignis(int art, double dist, int wert, String text, BlockPos pos, boolean fahrt) {
            this.art = art;
            this.dist = dist;
            this.wert = wert;
            this.text = text;
            this.pos = pos;
            this.fahrt = fahrt;
        }
    }

    public Zug(EntityType<? extends Zug> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(D_TYP, ZugTyp.BR612.id);
        b.define(D_WAGEN, 2);
        b.define(D_LACK, 0);
        b.define(D_LINIE, "RE 6");
        b.define(D_ZIEL, "Leipzig Hbf");
        b.define(D_V, 0f);
        b.define(D_HEBEL, 0f);
        b.define(D_TUER, 0f);
        b.define(D_AFB, 0f);
        b.define(D_ZUSTAND, B_LICHT | B_SIFA | B_PZB | B_ANSAGEN);
        b.define(D_ENDE, -1);
        b.define(D_SITZE, new CompoundTag());
        b.define(D_INFO, new CompoundTag());
    }

    // ------------------------------------------------------------------ Grunddaten

    public ZugTyp typ() {
        return ZugTyp.vonId(entityData.get(D_TYP));
    }

    public int wagenzahl() {
        return entityData.get(D_WAGEN);
    }

    public Lack lack() {
        return typ().lack(entityData.get(D_LACK));
    }

    public int lackNummer() {
        return entityData.get(D_LACK);
    }

    public String linie() {
        return entityData.get(D_LINIE);
    }

    public String ziel() {
        return entityData.get(D_ZIEL);
    }

    public float geschwindigkeit() {
        return entityData.get(D_V);
    }

    public float kmh() {
        return entityData.get(D_V) * 3.6f;
    }

    public float hebelStellung() {
        return entityData.get(D_HEBEL);
    }

    public float tuerAnteil() {
        return entityData.get(D_TUER);
    }

    public float afbZielKmh() {
        return entityData.get(D_AFB);
    }

    public int zustand() {
        return entityData.get(D_ZUSTAND);
    }

    public boolean hat(int bit) {
        return (zustand() & bit) != 0;
    }

    /** Aktiver Fuehrerstand: -1 keiner, 0 vorne (Wagen 0), 1 hinten (letzter Wagen). */
    public int aktivesEnde() {
        return entityData.get(D_ENDE);
    }

    public CompoundTag info() {
        return entityData.get(D_INFO);
    }

    public List<WagenSpec> wagen() {
        String schluessel = entityData.get(D_TYP) + ":" + entityData.get(D_WAGEN);
        if (wagenCache == null || !schluessel.equals(cacheSchluessel)) {
            wagenCache = typ().wagen(wagenzahl());
            cacheSchluessel = schluessel;
        }
        return wagenCache;
    }

    /** Abstaende entlang des Gleises ab der Zugspitze: {vorderes, hinteres Drehgestell} je Wagen. */
    public static double[] achsAbstaende(ZugTyp typ, List<WagenSpec> wagen) {
        double[] r = new double[wagen.size() * 2];
        double mitte = wagen.get(0).laenge() / 2;
        for (int i = 0; i < wagen.size(); i++) {
            WagenSpec w = wagen.get(i);
            if (i > 0)
                mitte += wagen.get(i - 1).laenge() / 2 + typ.luecke + w.laenge() / 2;
            r[2 * i] = mitte - w.abstand() / 2;
            r[2 * i + 1] = mitte + w.abstand() / 2;
        }
        return r;
    }

    public double gesamtlaenge() {
        List<WagenSpec> w = wagen();
        double l = (w.size() - 1) * typ().luecke;
        for (WagenSpec s : w)
            l += s.laenge();
        return l;
    }

    /** Richtet einen neuen Zug ein. Die Zugspitze steht am Punkt "spitze". */
    public boolean einrichten(ZugTyp typ, int anzahl, int lack, Gleisweg spitze) {
        entityData.set(D_TYP, typ.id);
        entityData.set(D_WAGEN, typ.wagenBegrenzt(anzahl));
        entityData.set(D_LACK, Math.floorMod(lack, typ.lacke.size()));
        entityData.set(D_LINIE, standardLinie(typ));
        List<WagenSpec> liste = wagen();
        double[] ab = achsAbstaende(typ, liste);
        achsen = new Gleisweg[ab.length];
        for (int i = 0; i < ab.length; i++) {
            Gleisweg g = spitze.kopie();
            double soll = -ab[i];
            double ist = g.gehe(level(), soll);
            if (Math.abs(ist - soll) > 0.01)
                return false;
            achsen[i] = g;
        }
        standBerechnen();
        ankern();
        return true;
    }

    private static String standardLinie(ZugTyp typ) {
        return switch (typ) {
            case ICE4 -> "ICE 1511";
            case TALENT2 -> "S 3";
            case RS1 -> "RB 110";
            case BR146 -> "RE 50";
            case TRAM -> "12";
            default -> "RE 6";
        };
    }

    // ------------------------------------------------------------------ Tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (!frisch)
                standAlt = standNeu;
            frisch = false;
            tuerAnimAlt = tuerAnim;
            float soll = tuerAnteil();
            tuerAnim += Math.max(-0.08f, Math.min(0.08f, soll - tuerAnim));
            fahrweg += geschwindigkeit() / 20.0;
            return;
        }
        if (achsen == null || achsen.length != wagen().size() * 2) {
            discard();
            return;
        }
        serverTick();
    }

    private void serverTick() {
        Player fahrer = fahrer();
        int ende = fahrer == null ? -1 : (sitzVon(fahrer) == Sitzplan.KABINE_HINTEN ? 1 : 0);
        ZugTyp typ = typ();
        double vmax = typ.vmaxKmh / 3.6;

        // ---- Eingaben
        boolean bedient = fahrer != null || testModus;
        boolean w = bedient && (eingabe & 1) != 0;
        boolean s = bedient && (eingabe & 2) != 0;
        boolean sb = bedient && (eingabe & 4) != 0;
        if (afb) {
            if (w)
                afbZiel = Math.min(typ.vmaxKmh, afbZiel + 0.5);
            if (s)
                afbZiel = Math.max(0, afbZiel - 0.5);
        } else {
            if (w)
                hebel = Math.min(1, hebel + 0.04);
            if (s)
                hebel = Math.max(-1, hebel - 0.04);
        }
        if (sb) {
            schnell = true;
            afb = false;
            hebel = -1;
        }
        if (w || s || sb)
            sifaZeit = 0;
        if (!bedient) {
            afb = false;
            hebel = Math.min(hebel, -0.6);
            hornAus();
        }

        tuerLogik(fahrer);

        // ---- Zugbeeinflussung
        erlaubt = erlaubteGeschwindigkeit(vmax);
        boolean lzbWarn = false;
        if (pzbAn && bedient && v > 0.3) {
            if (v > erlaubt + 2.0)
                zwangsbremsung("schienenwelt.meldung.lzb_zwang");
            else if (v > erlaubt + 0.8) {
                lzbWarn = true;
                if (lzbWarnZeit++ % 20 == 0 && fahrer instanceof ServerPlayer sp)
                    sp.playNotifySound(Klaenge.hole("lzb_warnung"), SoundSource.PLAYERS, 0.8f, 1f);
            }
        }
        if (!lzbWarn)
            lzbWarnZeit = 0;

        // ---- Sifa
        boolean sifaWarn = false;
        if (sifaAn && fahrer != null && v > 0.5 && !zwang) {
            sifaZeit++;
            if (sifaZeit >= 600) {
                sifaWarn = true;
                if (sifaZeit % 20 == 0 && fahrer instanceof ServerPlayer sp)
                    sp.playNotifySound(Klaenge.hole("sifa"), SoundSource.PLAYERS, 0.9f, 1f);
            }
            if (sifaZeit >= 700) {
                zwangsbremsung("schienenwelt.meldung.sifa_zwang");
                sifaZeit = 0;
            }
        } else if (v <= 0.5) {
            sifaZeit = 0;
        }

        // ---- Fahrdynamik
        boolean tuerenZu = !tuerOffen && tuerAnteil <= 0;
        int sinnSoll = richtung * (ende == 1 ? -1 : 1);
        if (v < 0.05 && sinnSoll != 0)
            sinn = sinnSoll;
        double a = 0;
        double hebelAnzeige = hebel;
        boolean bremst = false;
        if (zwang || schnell) {
            a = -typ.schnellbremse;
            bremst = true;
            hebelAnzeige = -1;
        } else if (afb && bedient && richtung != 0) {
            double ziel = Math.min(afbZiel / 3.6, erlaubt - 0.8);
            double cmd = Math.max(-1, Math.min(1, (ziel - v) * 0.6));
            if (cmd > 0 && (!tuerenZu || sinnSoll != sinn))
                cmd = 0;
            a = cmd > 0 ? cmd * zugkraft(typ, v, vmax) : cmd * typ.bremse;
            bremst = cmd < -0.05;
            hebelAnzeige = cmd;
        } else if (hebel > 0.001) {
            if (richtung != 0 && tuerenZu && sinnSoll == sinn)
                a = hebel * zugkraft(typ, v, vmax);
        } else if (hebel < -0.001) {
            a = hebel * typ.bremse;
            bremst = true;
        }
        if (v > 0)
            a -= 0.008 + 0.00002 * v * v;
        a -= steigung() * sinn * 9.81 * 0.06;
        v = Math.max(0, v + a / 20);
        if (v > vmax * 1.05)
            v = vmax * 1.05;
        if (v < 0.02 && a <= 0)
            v = 0;
        if (schnell && v == 0)
            schnell = false;
        if (zwang && v == 0 && ++zwangZeit > 60) {
            zwang = false;
            zwangZeit = 0;
            meldung(fahrer, Component.translatable("schienenwelt.meldung.zwang_geloest"));
        }

        // ---- Bewegen
        boolean bewegt = false;
        boolean blockiert = false;
        double d = v / 20.0 * sinn;
        if (Math.abs(d) > 1e-6) {
            int lead = sinn > 0 ? 0 : achsen.length - 1;
            Gleisweg probe = achsen[lead].kopie();
            double m = probe.gehe(level(), d);
            if (kollision(probe, lead)) {
                if (v > 3)
                    level().playSound(null, getX(), getY(), getZ(), Klaenge.hole("prellbock"), SoundSource.NEUTRAL, 1.5f, 0.8f);
                meldungAlle(Component.translatable("schienenwelt.meldung.kollision"));
                v = 0;
                m = 0;
            } else {
                achsen[lead] = probe;
                for (int i = 0; i < achsen.length; i++)
                    if (i != lead)
                        achsen[i].gehe(level(), m);
            }
            if (probe.blockiert && Math.abs(m) < Math.abs(d) - 1e-4) {
                blockiert = true;
                if (v > 4) {
                    level().playSound(null, getX(), getY(), getZ(), Klaenge.hole("prellbock"), SoundSource.NEUTRAL, 1.5f, 1f);
                    meldungAlle(Component.translatable("schienenwelt.meldung.gleisende"));
                }
                v = 0;
            }
            if (Math.abs(m) > 1e-6) {
                bewegt = true;
                ereignisseZaehlen(Math.abs(m), fahrer);
            }
        }
        if (v == 0 && warVorherInFahrt)
            angehalten();
        warVorherInFahrt = v > 0;

        standBerechnen();
        ankern();
        if (bewegt || tickCount % 40 == 0)
            PacketDistributor.sendToPlayersTrackingEntity(this, new Netz.Stand(getId(), stand));

        if (tickCount % 10 == 0 && (bedient || !getPassengers().isEmpty()))
            scannen(fahrer);

        // ---- Synchronisieren
        int z = 0;
        if (richtung > 0) z |= B_VOR;
        if (richtung < 0) z |= B_RUECK;
        if (licht) z |= B_LICHT;
        if (tuerOffen) z |= B_TUER;
        if (afb) z |= B_AFB;
        if (zwang) z |= B_ZWANG;
        if (sifaWarn) z |= B_SIFA_WARN;
        if (lzbWarn) z |= B_LZB_WARN;
        if (sifaAn) z |= B_SIFA;
        if (pzbAn) z |= B_PZB;
        if (ansagenAn) z |= B_ANSAGEN;
        z |= entityData.get(D_ZUSTAND) & (B_TUER_L | B_TUER_R);
        if (bremst && v > 0.3) z |= B_BREMST;
        if (schnell) z |= B_SCHNELL;
        if (blockiert) z |= B_BLOCKIERT;
        entityData.set(D_ZUSTAND, z);
        entityData.set(D_V, (float) v);
        entityData.set(D_HEBEL, (float) hebelAnzeige);
        entityData.set(D_TUER, (float) tuerAnteil);
        entityData.set(D_AFB, (float) afbZiel);
        entityData.set(D_ENDE, ende);
    }

    private static double zugkraft(ZugTyp typ, double v, double vmax) {
        if (v >= vmax)
            return 0;
        double f = typ.beschleunigung;
        double knick = vmax * 0.35;
        if (v > knick)
            f *= knick / v;
        return f;
    }

    /** Sinus der Neigung zwischen Zugspitze und Zugende (positiv = bergauf nach vorne). */
    private double steigung() {
        if (stand == null)
            return 0;
        int n = stand.length;
        double dy = stand[1] - stand[n - 2];
        double dx = stand[0] - stand[n - 3];
        double dz = stand[2] - stand[n - 1];
        double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        return l < 1 ? 0 : dy / l;
    }

    private void standBerechnen() {
        double[] neu = new double[achsen.length * 3];
        for (int i = 0; i < achsen.length; i++) {
            Vec3 p = achsen[i].punkt(level());
            neu[i * 3] = p.x;
            neu[i * 3 + 1] = p.y;
            neu[i * 3 + 2] = p.z;
        }
        stand = neu;
    }

    /** Die Entity sitzt am Wagen des Fuehrers, damit sie dort geladen bleibt. */
    private void ankern() {
        if (stand == null)
            return;
        int wagen = aktivesEnde() == 1 ? wagen().size() - 1 : 0;
        double[] l = Wagenlage.lage(stand, wagen);
        setPos(l[0], l[1], l[2]);
    }

    public double[] standServer() {
        return stand;
    }

    /** Aktuelle Drehgestellpunkte auf der jeweiligen Seite. */
    public double[] standAktuell() {
        return level().isClientSide ? standNeu : stand;
    }

    // ------------------------------------------------------------------ Tueren

    private void tuerLogik(Player fahrer) {
        if (tuerOffen) {
            if (tuerAnteil <= 0) {
                seitenBestimmen();
                laerm("tuer_auf", 1f, 1f);
            }
            schliessZeit = 0;
            tuerAnteil = Math.min(1, tuerAnteil + 0.05);
        } else if (tuerAnteil > 0) {
            if (schliessZeit == 0)
                laerm("tuer_piepen", 1f, 1f);
            schliessZeit++;
            if (schliessZeit > 34) {
                tuerAnteil = Math.max(0, tuerAnteil - 0.06);
                if (tuerAnteil <= 0) {
                    laerm("tuer_zu", 1f, 1f);
                    schliessZeit = 0;
                }
            }
        }
    }

    /** Oeffnet nur auf der Bahnsteigseite, wenn eine erkennbar ist. */
    private void seitenBestimmen() {
        int bits = 0;
        if (stand != null) {
            WagenSpec w = wagen().get(0);
            ZugTyp.Profil p = typ().profil(w.art());
            double[] l = Wagenlage.lage(stand, 0);
            for (int seite = 0; seite < 2; seite++) {
                double x = (seite == 0 ? 1 : -1) * (p.breite() / 2 + 0.6);
                for (double z : new double[] {0, w.laenge() / 4, -w.laenge() / 4}) {
                    Vec3 pkt = Wagenlage.zuWelt(l, x, p.boden() - 0.4, z);
                    BlockPos bp = BlockPos.containing(pkt);
                    if (!level().getBlockState(bp).getCollisionShape(level(), bp).isEmpty()) {
                        bits |= seite == 0 ? B_TUER_L : B_TUER_R;
                        break;
                    }
                }
            }
        }
        if (bits == 0)
            bits = B_TUER_L | B_TUER_R;
        int z = entityData.get(D_ZUSTAND) & ~(B_TUER_L | B_TUER_R);
        entityData.set(D_ZUSTAND, z | bits);
    }

    private void laerm(String sound, float laut, float hoehe) {
        level().playSound(null, getX(), getY() + 2, getZ(), Klaenge.hole(sound), SoundSource.NEUTRAL, laut, hoehe);
    }

    // ------------------------------------------------------------------ Kollision

    private boolean kollision(Gleisweg probe, int lead) {
        if (stand == null)
            return false;
        Vec3 p = probe.punkt(level());
        WagenSpec w = lead == 0 ? wagen().get(0) : wagen().get(wagen().size() - 1);
        Vec3 r = probe.richtung(level()).scale(lead == 0 ? 1 : -1);
        Vec3 nase = p.add(r.scale((w.laenge() - w.abstand()) / 2));
        AABB suche = new AABB(nase, nase).inflate(400);
        for (Zug anderer : level().getEntitiesOfClass(Zug.class, suche)) {
            if (anderer == this || anderer.stand == null)
                continue;
            List<WagenSpec> aw = anderer.wagen();
            for (int i = 0; i < aw.size(); i++) {
                double[] l = Wagenlage.lage(anderer.stand, i);
                double halb = aw.get(i).laenge() / 2;
                Vec3 a = Wagenlage.zuWelt(l, 0, 1, halb);
                Vec3 b = Wagenlage.zuWelt(l, 0, 1, -halb);
                if (abstandZuStrecke(nase.add(0, 1, 0), a, b) < 1.3)
                    return true;
            }
        }
        return false;
    }

    private static double abstandZuStrecke(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double l2 = ab.lengthSqr();
        double t = l2 < 1e-9 ? 0 : Math.max(0, Math.min(1, p.subtract(a).dot(ab) / l2));
        return p.distanceTo(a.add(ab.scale(t)));
    }

    // ------------------------------------------------------------------ Strecke lesen

    private int fahrtSinnFuerScan() {
        int ende = aktivesEnde();
        if (v > 0.05)
            return sinn;
        if (richtung != 0)
            return richtung * (ende == 1 ? -1 : 1);
        return ende == 1 ? -1 : 1;
    }

    private void scannen(Player fahrer) {
        int s = fahrtSinnFuerScan();
        int lead = s > 0 ? 0 : achsen.length - 1;
        WagenSpec lw = s > 0 ? wagen().get(0) : wagen().get(wagen().size() - 1);
        double ueberhang = (lw.laenge() - lw.abstand()) / 2;
        Gleisweg g = achsen[lead].kopie();
        Map<Long, double[]> pfad = new HashMap<>();
        Vec3 alt = g.punkt(level());
        double dist = 0;
        double ende = -1;
        BlockPos letzte = null;
        for (int i = 0; i < 1800; i++) {
            double m = Math.abs(g.gehe(level(), 0.5 * s));
            if (m < 0.25) {
                ende = dist + m;
                break;
            }
            dist += m;
            Vec3 neu = g.punkt(level());
            if (!g.pos.equals(letzte)) {
                long key = BlockPos.asLong(g.pos.getX(), 0, g.pos.getZ());
                pfad.putIfAbsent(key, new double[] {dist, g.pos.getY(), neu.x - alt.x, neu.z - alt.z});
                letzte = g.pos;
            }
            alt = neu;
        }
        BlockPos start = achsen[lead].pos;
        List<Ereignis> neu = new ArrayList<>();
        for (BlockPos sp : Streckenregister.alle(level())) {
            if (sp.distSqr(start) > 950 * 950 || !level().isLoaded(sp))
                continue;
            double[] best = null;
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    double[] p = pfad.get(BlockPos.asLong(sp.getX() + dx, 0, sp.getZ() + dz));
                    if (p != null && Math.abs(p[1] - sp.getY()) <= 4 && (best == null || p[0] < best[0]))
                        best = p;
                }
            if (best == null)
                continue;
            BlockState zustand = level().getBlockState(sp);
            BlockEntity be = level().getBlockEntity(sp);
            double ed = best[0] - ueberhang;
            if (be instanceof HaltestelleBE halt) {
                neu.add(new Ereignis(E_HALT, ed, 0, halt.name(), sp, true));
                continue;
            }
            if (!zustand.hasProperty(Streckenblock.FACING))
                continue;
            Direction f = zustand.getValue(Streckenblock.FACING);
            double dot = f.getStepX() * best[2] + f.getStepZ() * best[3];
            if (dot > 0.01)
                continue;
            if (zustand.getBlock() instanceof SignalBlock)
                neu.add(new Ereignis(E_SIGNAL, ed, 0, "", sp, zustand.getValue(SignalBlock.FAHRT)));
            else if (be instanceof TempoBE tafel)
                neu.add(new Ereignis(E_TEMPO, ed, tafel.kmh(), "", sp, true));
        }
        if (ende >= 0)
            neu.add(new Ereignis(E_ENDE, ende - ueberhang, 0, "", null, false));
        // Bereits passierte Haltestellen behalten (fuer die Ankunft)
        for (Ereignis e : ereignisse)
            if (e.art == E_HALT && e.dist < 0 && e.dist > -80)
                neu.add(e);
        neu.sort((x, y) -> Double.compare(x.dist, y.dist));
        ereignisse.clear();
        ereignisse.addAll(neu);
        erlaubt = erlaubteGeschwindigkeit(typ().vmaxKmh / 3.6);
        ansagenPruefen();
        infoSchreiben();
    }

    private void ereignisseZaehlen(double gefahren, Player fahrer) {
        for (Ereignis e : ereignisse) {
            e.dist -= gefahren;
            if (e.dist <= 0 && !e.ausgeloest) {
                e.ausgeloest = true;
                switch (e.art) {
                    case E_SIGNAL -> {
                        BlockState st = level().getBlockState(e.pos);
                        boolean fahrt = !(st.getBlock() instanceof SignalBlock) || st.getValue(SignalBlock.FAHRT);
                        if (!fahrt && pzbAn && (fahrer != null || testModus))
                            zwangsbremsung("schienenwelt.meldung.signal_zwang");
                    }
                    case E_TEMPO -> {
                        limitKmh = e.wert;
                        meldung(fahrer, Component.translatable("schienenwelt.meldung.tempo", e.wert));
                    }
                    default -> {}
                }
            }
        }
        ereignisse.removeIf(e -> e.dist < -80 || (e.ausgeloest && e.art != E_HALT));
    }

    private double erlaubteGeschwindigkeit(double vmax) {
        double grenze = vmax;
        if (limitKmh > 0)
            grenze = Math.min(grenze, limitKmh / 3.6);
        double erl = grenze;
        zielKmh = -1;
        zielDist = 0;
        double aktuelleGrenze = limitKmh > 0 ? limitKmh : 9999;
        for (Ereignis e : ereignisse) {
            if (e.dist < 0 || e.ausgeloest)
                continue;
            double vt;
            double d;
            if (e.art == E_SIGNAL && !e.fahrt) {
                vt = 0;
                d = e.dist - 6;
            } else if (e.art == E_ENDE) {
                vt = 0;
                d = e.dist - 3;
            } else if (e.art == E_TEMPO && e.wert < aktuelleGrenze) {
                vt = e.wert / 3.6;
                d = e.dist;
            } else {
                continue;
            }
            double moeglich = Math.sqrt(vt * vt + 2 * LZB_BREMSE * Math.max(0, d));
            if (moeglich < erl) {
                erl = moeglich;
            }
            if (d < 1500 && (zielKmh < 0 || vt * 3.6 < zielKmh)) {
                zielKmh = (int) Math.round(vt * 3.6);
                zielDist = Math.max(0, d);
            }
        }
        return erl;
    }

    private void zwangsbremsung(String grund) {
        if (zwang)
            return;
        zwang = true;
        zwangZeit = 0;
        afb = false;
        Player fahrer = fahrer();
        if (fahrer instanceof ServerPlayer sp) {
            sp.playNotifySound(Klaenge.hole("zwangsbremsung"), SoundSource.PLAYERS, 1f, 1f);
            sp.displayClientMessage(Component.translatable(grund), true);
        }
    }

    private void ansagenPruefen() {
        Ereignis naechster = null;
        for (Ereignis e : ereignisse)
            if (e.art == E_HALT && e.dist > 0 && (naechster == null || e.dist < naechster.dist))
                naechster = e;
        if (naechster != null && ansagenAn && v > 1 && naechster.dist < 420 && !naechster.text.equals(angesagt)) {
            angesagt = naechster.text;
            boolean endstation = naechster.text.equalsIgnoreCase(ziel().strip());
            ansage(Component.translatable("schienenwelt.ansage.naechster").getString() + " " + naechster.text,
                endstation ? Component.translatable("schienenwelt.ansage.endstation").getString()
                    : Component.translatable("schienenwelt.ansage.ausstieg").getString());
        }
    }

    private void angehalten() {
        Ereignis da = null;
        for (Ereignis e : ereignisse)
            if (e.art == E_HALT && Math.abs(e.dist) < 70 && (da == null || Math.abs(e.dist) < Math.abs(da.dist)))
                da = e;
        if (da == null)
            return;
        aktuelleStation = da.text;
        if (ansagenAn) {
            boolean endstation = da.text.equalsIgnoreCase(ziel().strip());
            ansage(da.text, endstation ? Component.translatable("schienenwelt.ansage.alle_aussteigen").getString()
                : linie() + " " + Component.translatable("schienenwelt.ansage.nach").getString() + " " + ziel());
        }
        infoSchreiben();
    }

    private void ansage(String titel, String unter) {
        for (Entity p : getPassengers())
            if (p instanceof ServerPlayer sp) {
                PacketDistributor.sendToPlayer(sp, new Netz.Ansage(titel, unter));
                sp.playNotifySound(Klaenge.hole("gong"), SoundSource.NEUTRAL, 0.8f, 1f);
            }
    }

    private void infoSchreiben() {
        CompoundTag t = new CompoundTag();
        t.putInt("lim", limitKmh);
        t.putFloat("erl", (float) (erlaubt * 3.6));
        t.putInt("zv", zielKmh);
        t.putInt("zd", (int) zielDist);
        t.putString("akt", aktuelleStation);
        ListTag liste = new ListTag();
        int n = 0;
        for (Ereignis e : ereignisse) {
            if (e.dist < 0 || n >= 5)
                continue;
            CompoundTag c = new CompoundTag();
            c.putInt("a", e.art);
            c.putInt("d", (int) e.dist);
            c.putInt("w", e.wert);
            c.putString("t", e.text);
            c.putBoolean("f", e.fahrt);
            liste.add(c);
            n++;
        }
        t.put("e", liste);
        entityData.set(D_INFO, t);
    }

    // ------------------------------------------------------------------ Fahrgaeste und Fuehrer

    public Player fahrer() {
        Player gefunden = null;
        for (Entity p : getPassengers()) {
            if (p instanceof Player pl) {
                int sitz = sitzVon(pl);
                if (sitz == Sitzplan.KABINE_VORN)
                    return pl;
                if (sitz == Sitzplan.KABINE_HINTEN && gefunden == null)
                    gefunden = pl;
            }
        }
        return gefunden;
    }

    public boolean istFahrer(Player p) {
        return p != null && p == fahrer();
    }

    public int sitzVon(Entity p) {
        if (!level().isClientSide) {
            Integer s = sitze.get(p.getUUID());
            return s == null ? -1 : s;
        }
        CompoundTag t = entityData.get(D_SITZE);
        String k = p.getUUID().toString();
        return t.contains(k) ? t.getInt(k) : -1;
    }

    private void sitzeSync() {
        CompoundTag t = new CompoundTag();
        for (Map.Entry<UUID, Integer> e : sitze.entrySet())
            t.putInt(e.getKey().toString(), e.getValue());
        entityData.set(D_SITZE, t);
    }

    /** Lokale Sitzposition {x, y, z} und Wagennummer. */
    public Vec3 sitzLokal(int sitz, int[] wagenAus) {
        List<WagenSpec> liste = wagen();
        if (sitz == Sitzplan.KABINE_VORN) {
            wagenAus[0] = 0;
            return Sitzplan.fuehrersitz(typ(), liste.get(0), 0);
        }
        if (sitz == Sitzplan.KABINE_HINTEN) {
            wagenAus[0] = liste.size() - 1;
            return Sitzplan.fuehrersitz(typ(), liste.get(liste.size() - 1), 1);
        }
        if (sitz < 0)
            return null;
        int wagen = sitz / 100;
        int nr = sitz % 100;
        if (wagen >= liste.size())
            return null;
        List<double[]> plan = Sitzplan.sitze(typ(), liste.get(wagen));
        if (nr >= plan.size())
            return null;
        wagenAus[0] = wagen;
        double[] s = plan.get(nr);
        return new Vec3(s[0], s[1], s[2]);
    }

    public Vec3 sitzWelt(int sitz, double[] st) {
        if (st == null)
            return null;
        int[] w = new int[1];
        Vec3 lok = sitzLokal(sitz, w);
        if (lok == null || st.length < (w[0] + 1) * Wagenlage.PRO_WAGEN)
            return null;
        return Wagenlage.zuWelt(Wagenlage.lage(st, w[0]), lok.x, lok.y - 0.62, lok.z);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && getPassengers().size() < 300;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!hasPassenger(passenger))
            return;
        Vec3 pos = sitzWelt(sitzVon(passenger), standAktuell());
        if (pos != null)
            move.accept(passenger, pos.x, pos.y, pos.z);
        else
            move.accept(passenger, getX(), getY() + 1, getZ());
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide) {
            if (sitze.remove(passenger.getUUID()) != null)
                sitzeSync();
            if (fahrer() == null) {
                eingabe = 0;
                hornAus();
            }
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        double[] st = standAktuell();
        int sitz = sitzVon(passenger);
        int[] w = new int[1];
        Vec3 lok = sitzLokal(sitz, w);
        if (st != null && lok != null) {
            WagenSpec spec = wagen().get(w[0]);
            ZugTyp.Profil p = typ().profil(spec.art());
            double[] l = Wagenlage.lage(st, w[0]);
            double z = lok.z;
            double[] tueren = spec.tueren();
            if (tueren.length > 0) {
                double best = tueren[0];
                for (double t : tueren)
                    if (Math.abs(t - z) < Math.abs(best - z))
                        best = t;
                z = best;
            }
            for (int seite : new int[] {1, -1}) {
                Vec3 pkt = Wagenlage.zuWelt(l, seite * (p.breite() / 2 + 0.9), p.boden(), z);
                BlockPos bp = BlockPos.containing(pkt);
                for (int dy : new int[] {0, -1, 1, -2}) {
                    BlockPos fuss = bp.above(dy);
                    if (!level().getBlockState(fuss.below()).getCollisionShape(level(), fuss.below()).isEmpty()
                        && level().getBlockState(fuss).getCollisionShape(level(), fuss).isEmpty()
                        && level().getBlockState(fuss.above()).getCollisionShape(level(), fuss.above()).isEmpty())
                        return new Vec3(pkt.x, fuss.getY(), pkt.z);
                }
            }
            Vec3 pkt = Wagenlage.zuWelt(l, p.breite() / 2 + 0.9, p.boden(), z);
            return new Vec3(pkt.x, pkt.y, pkt.z);
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    // ------------------------------------------------------------------ Bedienung (vom Netz)

    public void wagenKlick(ServerPlayer p, int wagenNr, double lz, boolean angriff, boolean schleichen) {
        List<WagenSpec> liste = wagen();
        if (wagenNr < 0 || wagenNr >= liste.size() || stand == null)
            return;
        double[] l = Wagenlage.lage(stand, wagenNr);
        if (p.distanceToSqr(l[0], l[1], l[2]) > Math.pow(liste.get(wagenNr).laenge() / 2 + 8, 2))
            return;
        if (angriff) {
            if (schleichen)
                entfernen(p);
            else
                p.displayClientMessage(Component.translatable("schienenwelt.meldung.entfernen_hilfe"), true);
            return;
        }
        if (p.getVehicle() == this)
            return;
        if (v > 0.3) {
            p.displayClientMessage(Component.translatable("schienenwelt.meldung.faehrt_noch"), true);
            return;
        }
        if (fahrer() != null && tuerAnteil < 0.95 && !p.isCreative()) {
            p.displayClientMessage(Component.translatable("schienenwelt.meldung.tueren_zu"), true);
            return;
        }
        WagenSpec w = liste.get(wagenNr);
        double kabinenZone = w.laenge() / 2 - w.nase() - 2.5;
        int sitz = -1;
        if (wagenNr == 0 && w.kabineVorn() && lz > kabinenZone && !belegt(Sitzplan.KABINE_VORN))
            sitz = Sitzplan.KABINE_VORN;
        else if (wagenNr == liste.size() - 1 && w.kabineHinten() && lz < -kabinenZone && !belegt(Sitzplan.KABINE_HINTEN))
            sitz = Sitzplan.KABINE_HINTEN;
        else if (w.art() == WagenSpec.Bauart.LOK146 && !belegt(Sitzplan.KABINE_VORN) && wagenNr == 0)
            sitz = Sitzplan.KABINE_VORN;
        else {
            List<double[]> plan = Sitzplan.sitze(typ(), w);
            double best = Double.MAX_VALUE;
            for (int i = 0; i < plan.size() && i < 100; i++) {
                int id = wagenNr * 100 + i;
                double d = Math.abs(plan.get(i)[2] - lz);
                if (!belegt(id) && d < best) {
                    best = d;
                    sitz = id;
                }
            }
        }
        if (sitz < 0) {
            p.displayClientMessage(Component.translatable("schienenwelt.meldung.voll"), true);
            return;
        }
        sitze.put(p.getUUID(), sitz);
        sitzeSync();
        if (!p.startRiding(this, true)) {
            sitze.remove(p.getUUID());
            sitzeSync();
            return;
        }
        if (sitz == Sitzplan.KABINE_VORN || sitz == Sitzplan.KABINE_HINTEN) {
            int[] wn = new int[1];
            sitzLokal(sitz, wn);
            float gier = Wagenlage.mcGier(Wagenlage.lage(stand, wn[0])) + (sitz == Sitzplan.KABINE_HINTEN ? 180 : 0);
            p.setYRot(gier);
            p.setYHeadRot(gier);
            p.displayClientMessage(Component.translatable("schienenwelt.meldung.fuehrerstand"), false);
        }
    }

    private boolean belegt(int sitz) {
        return sitze.containsValue(sitz);
    }

    private void entfernen(ServerPlayer p) {
        ejectPassengers();
        if (!p.isCreative()) {
            ItemStack stack = ZugItem.stapel(typ(), wagenzahl(), lackNummer());
            if (!p.getInventory().add(stack))
                spawnAtLocation(stack);
        }
        hornAus();
        discard();
    }

    public void eingabe(ServerPlayer p, int bits) {
        if (istFahrer(p))
            eingabe = bits;
    }

    public void aktion(ServerPlayer p, int art) {
        if (!istFahrer(p))
            return;
        switch (art) {
            case A_RICHTUNG -> {
                if (v > 0.1) {
                    p.displayClientMessage(Component.translatable("schienenwelt.meldung.erst_halten"), true);
                    return;
                }
                richtung = richtung == 0 ? 1 : richtung == 1 ? -1 : 0;
                p.playNotifySound(Klaenge.hole("richtung"), SoundSource.PLAYERS, 0.7f, 1f);
                p.displayClientMessage(Component.translatable("schienenwelt.richtung." + richtung), true);
            }
            case A_TUEREN -> {
                if (v > 0.1 && !tuerOffen) {
                    p.displayClientMessage(Component.translatable("schienenwelt.meldung.erst_halten"), true);
                    return;
                }
                tuerOffen = !tuerOffen;
            }
            case A_LICHT -> licht = !licht;
            case A_AFB -> {
                afb = !afb;
                if (afb) {
                    afbZiel = Math.max(20, Math.round(v * 3.6 / 5.0) * 5.0);
                    hebel = 0;
                }
                p.displayClientMessage(Component.translatable(afb ? "schienenwelt.meldung.afb_an"
                    : "schienenwelt.meldung.afb_aus"), true);
            }
            case A_SIFA -> sifaZeit = 0;
            case A_HORN_TIEF_AN -> horn(false, true);
            case A_HORN_TIEF_AUS -> horn(false, false);
            case A_HORN_HOCH_AN -> horn(true, true);
            case A_HORN_HOCH_AUS -> horn(true, false);
            default -> {}
        }
    }

    private void horn(boolean hoch, boolean an) {
        if (hoch) {
            if (hornHoch == an)
                return;
            hornHoch = an;
        } else {
            if (hornTief == an)
                return;
            hornTief = an;
        }
        PacketDistributor.sendToPlayersTrackingEntity(this, new Netz.Horn(getId(), hoch, an));
    }

    private void hornAus() {
        horn(false, false);
        horn(true, false);
    }

    public void einstellen(ServerPlayer p, Netz.Einstellen e) {
        String linie = e.linie().strip();
        String ziel = e.ziel().strip();
        entityData.set(D_LINIE, linie.length() > 12 ? linie.substring(0, 12) : linie);
        entityData.set(D_ZIEL, ziel.length() > 32 ? ziel.substring(0, 32) : ziel);
        entityData.set(D_LACK, Math.floorMod(e.lack(), typ().lacke.size()));
        if (istFahrer(p) || fahrer() == null) {
            sifaAn = e.sifa();
            pzbAn = e.pzb();
            ansagenAn = e.ansagen();
        }
        angesagt = "";
    }

    private void meldung(Player p, Component text) {
        if (p != null)
            p.displayClientMessage(text, true);
    }

    private void meldungAlle(Component text) {
        for (Entity p : getPassengers())
            if (p instanceof Player pl)
                pl.displayClientMessage(text, true);
    }

    // ------------------------------------------------------------------ Selbsttest

    public void testSteuern(int richtung, double hebel, int eingabeBits) {
        testModus = true;
        this.richtung = richtung;
        this.hebel = hebel;
        this.eingabe = eingabeBits;
    }

    public void testAfb(double zielKmh) {
        testModus = true;
        afb = true;
        afbZiel = zielKmh;
    }

    public double testV() {
        return v;
    }

    public boolean testZwang() {
        return zwang;
    }

    public Gleisweg[] testAchsen() {
        return achsen;
    }

    public List<String> testEreignisse() {
        List<String> r = new ArrayList<>();
        for (Ereignis e : ereignisse)
            r.add(e.art + ":" + (int) e.dist + ":" + e.wert + ":" + e.text + ":" + e.fahrt);
        return r;
    }

    public int testLimit() {
        return limitKmh;
    }

    // ------------------------------------------------------------------ Client

    public void empfangeStand(double[] neu) {
        standAlt = standNeu == null ? neu : standNeu;
        standNeu = neu;
        frisch = true;
    }

    public double[] standInterpoliert(float anteil) {
        if (standNeu == null)
            return null;
        return Wagenlage.mischen(standAlt, standNeu, anteil);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double[] st = standAktuell();
        if (st == null || st.length < 3)
            return super.getBoundingBoxForCulling();
        double x0 = st[0], y0 = st[1], z0 = st[2], x1 = x0, y1 = y0, z1 = z0;
        for (int i = 0; i + 2 < st.length; i += 3) {
            x0 = Math.min(x0, st[i]);
            x1 = Math.max(x1, st[i]);
            y0 = Math.min(y0, st[i + 1]);
            y1 = Math.max(y1, st[i + 1]);
            z0 = Math.min(z0, st[i + 2]);
            z1 = Math.max(z1, st[i + 2]);
        }
        return new AABB(x0 - 8, y0 - 1, z0 - 8, x1 + 8, y1 + 7, z1 + 8);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double abstand) {
        double r = 320 + gesamtlaenge();
        return abstand < r * r;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer spieler) {
        super.startSeenByPlayer(spieler);
        if (stand != null)
            PacketDistributor.sendToPlayer(spieler, new Netz.Stand(getId(), stand));
    }

    // ------------------------------------------------------------------ Verhalten als Entity

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource quelle, float menge) {
        return false;
    }

    @Override
    public boolean ignoreExplosion(net.minecraft.world.level.Explosion explosion) {
        return true;
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(D_TYP, tag.getString("Typ"));
        entityData.set(D_WAGEN, tag.getInt("Wagen"));
        entityData.set(D_LACK, tag.getInt("Lack"));
        if (tag.contains("Linie"))
            entityData.set(D_LINIE, tag.getString("Linie"));
        if (tag.contains("Ziel"))
            entityData.set(D_ZIEL, tag.getString("Ziel"));
        ListTag liste = tag.getList("Achsen", Tag.TAG_COMPOUND);
        achsen = new Gleisweg[liste.size()];
        for (int i = 0; i < liste.size(); i++)
            achsen[i] = Gleisweg.laden(liste.getCompound(i));
        v = tag.getDouble("V");
        sinn = tag.getInt("Sinn") == 0 ? 1 : tag.getInt("Sinn");
        hebel = tag.getDouble("Hebel");
        richtung = tag.getInt("Richtung");
        licht = !tag.contains("Licht") || tag.getBoolean("Licht");
        tuerOffen = tag.getBoolean("TuerOffen");
        tuerAnteil = tag.getDouble("TuerAnteil");
        sifaAn = !tag.contains("Sifa") || tag.getBoolean("Sifa");
        pzbAn = !tag.contains("Pzb") || tag.getBoolean("Pzb");
        ansagenAn = !tag.contains("Ansagen") || tag.getBoolean("Ansagen");
        limitKmh = tag.contains("Limit") ? tag.getInt("Limit") : -1;
        aktuelleStation = tag.getString("Station");
        if (achsen.length > 0)
            standBerechnen();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("Typ", entityData.get(D_TYP));
        tag.putInt("Wagen", entityData.get(D_WAGEN));
        tag.putInt("Lack", entityData.get(D_LACK));
        tag.putString("Linie", linie());
        tag.putString("Ziel", ziel());
        ListTag liste = new ListTag();
        if (achsen != null)
            for (Gleisweg g : achsen)
                liste.add(g.speichern());
        tag.put("Achsen", liste);
        tag.putDouble("V", v);
        tag.putInt("Sinn", sinn);
        tag.putDouble("Hebel", hebel);
        tag.putInt("Richtung", richtung);
        tag.putBoolean("Licht", licht);
        tag.putBoolean("TuerOffen", tuerOffen);
        tag.putDouble("TuerAnteil", tuerAnteil);
        tag.putBoolean("Sifa", sifaAn);
        tag.putBoolean("Pzb", pzbAn);
        tag.putBoolean("Ansagen", ansagenAn);
        tag.putInt("Limit", limitKmh);
        tag.putString("Station", aktuelleStation);
    }
}
