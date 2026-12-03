package de.pau.zuglichter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import de.pau.zuglichter.anzeige.AnzeigeServer;
import de.pau.zuglichter.tuer.ZugTueren;
import de.pau.zuglichter.anzeige.ZugAnzeigen;

import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraption;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ZugLichtSteuerung {
    /** Dauer eines Blinkschritts in Ticks (20 Ticks = 1 Sekunde). */
    private static final int SCHRITT = 6;
    /** 3x Fernlicht mit Pausen. */
    private static final int SCHRITTE = 6;
    private static final double BLICKWEITE = 48;

    private static final Map<UUID, Gruss> GRUESSE = new HashMap<>();
    private static final Map<AbstractContraptionEntity, Vec3> LETZTE_POSITION = new WeakHashMap<>();
    private static final Map<AbstractContraptionEntity, Lampenliste> LAMPEN = new WeakHashMap<>();
    private static final Map<UUID, Long> SPERRE = new HashMap<>();
    private static long ticks;

    /** Laufende Hoerner je Spieler und Tonlage. */
    private static final Map<HornSchluessel, LaufendesHorn> HUPEN = new HashMap<>();
    private static final Map<UUID, Long> STEHT_SEIT = new HashMap<>();
    /** Welchen Zug ein Spieler gerade im Menue bearbeitet. */
    private static final Map<UUID, UUID> MENUE_ZUG = new HashMap<>();
    /** So lange muss ein Zug stehen, damit das Anfahren als Abfahrt zaehlt. */
    private static final int HALTEZEIT = 60;
    private static final int MAX_HORNDAUER = 200;

    private record HornSchluessel(UUID spieler, boolean hoch) {}

    private record LaufendesHorn(AbstractContraptionEntity waggon, String wahl, float pegel, long ende) {}

    /** Fahrtrichtung der Waggons, nur solange sie fahren. */
    private static final Map<AbstractContraptionEntity, Vec3> FAHRTRICHTUNG = new WeakHashMap<>();
    private static final Map<UUID, Double> LETZTES_TEMPO = new HashMap<>();
    private static final Map<UUID, Long> BREMST_BIS = new HashMap<>();
    /** Zweiter Schlag der Klingel: Zug und Zeitpunkt. */
    private static final Map<AbstractContraptionEntity, Long> NACHKLANG = new HashMap<>();

    private record Lampenliste(Contraption contraption, List<BlockPos> positionen) {}

    private static final class Gruss {
        final List<AbstractContraptionEntity> waggons;
        /** War die Beleuchtung vor dem Gruss an? */
        final boolean vorherAn;
        int alter;

        Gruss(List<AbstractContraptionEntity> waggons, boolean vorherAn) {
            this.waggons = waggons;
            this.vorherAn = vorherAn;
        }
    }

    private ZugLichtSteuerung() {}

    // ---------------------------------------------------------------- Tasten

    public static void taste(ServerPlayer spieler, Aktion aktion) {
        if (spieler.isSpectator())
            return;
        long jetzt = ticks;
        Long zuletzt = SPERRE.get(spieler.getUUID());
        if (zuletzt != null && jetzt - zuletzt < 4)
            return;
        SPERRE.put(spieler.getUUID(), jetzt);

        AbstractContraptionEntity ziel = findeZiel(spieler);
        if (ziel == null) {
            melden(spieler, "meldung.zuglichter.kein_zug");
            return;
        }

        if (aktion == Aktion.MENUE) {
            menueOeffnen(spieler, ziel);
            return;
        }
        if (aktion == Aktion.ANZEIGEN) {
            List<UUID> anzeigen = ZugAnzeigen.sammeln(alleWaggons(ziel));
            if (anzeigen.isEmpty())
                melden(spieler, "meldung.zuglichter.keine_anzeige");
            else
                AnzeigeServer.oeffnen(spieler, anzeigen.get(0), anzeigen);
            return;
        }
        if (aktion == Aktion.TUEREN) {
            int n = ZugTueren.umschalten(alleWaggons(ziel));
            melden(spieler, n == 0 ? "meldung.zuglichter.keine_tueren"
                : n > 0 ? "meldung.zuglichter.tueren_auf" : "meldung.zuglichter.tueren_zu");
            return;
        }
        if (aktion == Aktion.TUER_AUTO) {
            if (!ZugTueren.hatTueren(alleWaggons(ziel)))
                melden(spieler, "meldung.zuglichter.keine_tueren");
            else
                melden(spieler, ZugTueren.autoUmschalten(ziel) ? "meldung.zuglichter.auto_an" : "meldung.zuglichter.auto_aus");
            return;
        }
        if (aktion == Aktion.ABFAHRT) {
            abfahrtssignal(spieler.server, ziel, schluessel(ziel));
            return;
        }
        if (aktion == Aktion.INNENLICHT) {
            innenlicht(spieler, alleWaggons(ziel));
            return;
        }
        if (aktion == Aktion.KLINGEL) {
            // Die eingebaute Glocke schlaegt zweimal, eigene Sounds laufen einmal.
            if (!klingeln(spieler.server, ziel).startsWith(KlangArt.EIGEN))
                NACHKLANG.put(ziel, ticks + 5);
            return;
        }

        List<AbstractContraptionEntity> waggons = alleWaggons(ziel);
        if (aktion == Aktion.BLINKER_LINKS || aktion == Aktion.BLINKER_RECHTS || aktion == Aktion.WARNBLINKER) {
            blinken(spieler, ziel, waggons, aktion);
            return;
        }
        boolean gruss = aktion == Aktion.GRUSS;
        UUID schluessel = schluessel(ziel);

        boolean hatLampen = false;
        boolean hatFront = false;
        boolean alleAn = true;
        for (AbstractContraptionEntity waggon : waggons) {
            for (BlockPos pos : lampen(waggon)) {
                BlockState state = zustand(waggon, pos);
                if (state == null)
                    continue;
                LampenArt art = ((LampenBlock) state.getBlock()).art();
                if (!art.istZuglicht())
                    continue;
                hatLampen = true;
                if (art != LampenArt.SCHLUSS)
                    hatFront = true;
                if (state.getValue(LampenBlock.MODUS) == LichtModus.AUS)
                    alleAn = false;
            }
        }
        if (!hatLampen) {
            melden(spieler, "meldung.zuglichter.keine_lampen");
            return;
        }

        if (gruss) {
            if (GRUESSE.containsKey(schluessel))
                return;
            if (!hatFront) {
                melden(spieler, "meldung.zuglichter.kein_scheinwerfer");
                return;
            }
            Gruss neu = new Gruss(waggons, alleAn);
            GRUESSE.put(schluessel, neu);
            grussSchritt(neu, true);
            melden(spieler, "meldung.zuglichter.gruss");
        } else {
            GRUESSE.remove(schluessel);
            LichtModus modus = alleAn ? LichtModus.AUS : LichtModus.AN;
            for (AbstractContraptionEntity waggon : waggons)
                for (BlockPos pos : lampen(waggon))
                    if (istZuglicht(zustand(waggon, pos)))
                        setzeModus(waggon, pos, modus);
            melden(spieler, alleAn ? "meldung.zuglichter.aus" : "meldung.zuglichter.an");
        }
        spieler.serverLevel().playSound(null, spieler.blockPosition(), SoundEvents.LEVER_CLICK,
            SoundSource.PLAYERS, 0.5f, gruss ? 1.8f : 1.3f);
    }

    private static void melden(ServerPlayer spieler, String schluessel) {
        spieler.displayClientMessage(Component.translatable(schluessel), true);
    }

    /** 1. Sitzplatz, 2. angeschauter Zug, 3. naechster Zug in direkter Naehe. */
    private static AbstractContraptionEntity findeZiel(ServerPlayer spieler) {
        Entity fahrzeug = spieler.getRootVehicle();
        if (fahrzeug instanceof AbstractContraptionEntity sitz)
            return sitz;

        ServerLevel level = spieler.serverLevel();
        Vec3 auge = spieler.getEyePosition();
        Vec3 ende = auge.add(spieler.getLookAngle().scale(BLICKWEITE));

        // Wer auf oder im Zug steht (z. B. am Fuehrerstand), steuert diesen Zug.
        AbstractContraptionEntity nah = null;
        double besteNaehe = Double.MAX_VALUE;
        for (AbstractContraptionEntity kandidat : level.getEntitiesOfClass(AbstractContraptionEntity.class,
            spieler.getBoundingBox().inflate(2.5))) {
            if (!waehlbar(kandidat))
                continue;
            double abstand = kandidat.getBoundingBox().getCenter().distanceToSqr(spieler.position());
            if (abstand < besteNaehe) {
                besteNaehe = abstand;
                nah = kandidat;
            }
        }
        if (nah != null)
            return nah;

        AbstractContraptionEntity gesehen = null;
        double besteSicht = Double.MAX_VALUE;
        for (AbstractContraptionEntity kandidat : level.getEntitiesOfClass(AbstractContraptionEntity.class,
            new AABB(auge, ende).inflate(2))) {
            if (!waehlbar(kandidat))
                continue;
            var treffer = kandidat.getBoundingBox().clip(auge, ende);
            if (treffer.isEmpty())
                continue;
            double abstand = treffer.get().distanceToSqr(auge);
            if (abstand < besteSicht) {
                besteSicht = abstand;
                gesehen = kandidat;
            }
        }
        return gesehen;
    }

    private static boolean waehlbar(AbstractContraptionEntity entity) {
        return entity instanceof CarriageContraptionEntity || !lampen(entity).isEmpty();
    }

    private static Train zugVon(AbstractContraptionEntity entity) {
        if (entity instanceof CarriageContraptionEntity waggon && waggon.trainId != null)
            return Create.RAILWAYS.trains.get(waggon.trainId);
        return null;
    }

    private static UUID schluessel(AbstractContraptionEntity entity) {
        Train zug = zugVon(entity);
        return zug != null ? zug.id : entity.getUUID();
    }

    public static List<AbstractContraptionEntity> alleWaggons(AbstractContraptionEntity entity) {
        List<AbstractContraptionEntity> ergebnis = new ArrayList<>();
        Train zug = zugVon(entity);
        if (zug != null) {
            for (Carriage waggon : zug.carriages)
                waggon.forEachPresentEntity(ergebnis::add);
        }
        if (!ergebnis.contains(entity))
            ergebnis.add(entity);
        return ergebnis;
    }

    // ---------------------------------------------------------------- Sounds und Menue

    private static Einstellungen einstellungen(MinecraftServer server, UUID zug) {
        return ZugDaten.von(server).hole(zug);
    }

    public static void horn(ServerPlayer spieler, boolean hoch, boolean an) {
        HornSchluessel schluessel = new HornSchluessel(spieler.getUUID(), hoch);
        if (!an) {
            LaufendesHorn alt = HUPEN.remove(schluessel);
            if (alt != null)
                hornStoppen(alt, hoch);
            return;
        }
        if (spieler.isSpectator() || HUPEN.containsKey(schluessel))
            return;
        AbstractContraptionEntity ziel = findeZiel(spieler);
        if (ziel == null) {
            melden(spieler, "meldung.zuglichter.kein_zug");
            return;
        }
        Einstellungen werte = einstellungen(spieler.server, schluessel(ziel));
        String wahl = hoch ? werte.hornHoch() : werte.hornTief();
        HUPEN.put(schluessel, new LaufendesHorn(ziel, wahl, werte.pegel(), ticks + MAX_HORNDAUER));
        PacketDistributor.sendToPlayersTrackingEntity(ziel,
            new Pakete.HornTon(ziel.getId(), wahl, hoch, true, werte.pegel()));
    }

    private static void hornStoppen(LaufendesHorn horn, boolean hoch) {
        if (horn.waggon().isAlive())
            PacketDistributor.sendToPlayersTrackingEntity(horn.waggon(),
                new Pakete.HornTon(horn.waggon().getId(), horn.wahl(), hoch, false, horn.pegel()));
    }

    private static void abfahrtssignal(MinecraftServer server, AbstractContraptionEntity entity, UUID zug) {
        Einstellungen werte = einstellungen(server, zug);
        PacketDistributor.sendToPlayersTrackingEntity(entity, new Pakete.Klang(entity.getId(),
            KlangArt.ABFAHRT.ordinal(), werte.abfahrt(), werte.pegel()));
    }

    /** Spielt das Signal, wenn ein Zug nach laengerem Halt anfaehrt. */
    private static void abfahrtPruefen(MinecraftServer server, Train zug) {
        if (Math.abs(zug.speed) < 0.001) {
            STEHT_SEIT.putIfAbsent(zug.id, ticks);
            return;
        }
        Long seit = STEHT_SEIT.remove(zug.id);
        if (seit == null || ticks - seit < HALTEZEIT || !einstellungen(server, zug.id).autoAbfahrt())
            return;
        // Nur ein Signal je Waggon, damit sich nichts ueberlagert; nur Zuege mit Teilen dieser Mod.
        boolean ausgestattet = false;
        List<AbstractContraptionEntity> waggons = new ArrayList<>();
        for (Carriage waggon : zug.carriages)
            waggon.forEachPresentEntity(waggons::add);
        for (AbstractContraptionEntity waggon : waggons)
            ausgestattet |= !lampen(waggon).isEmpty();
        if (ausgestattet)
            abfahrtssignal(server, waggons.get(waggons.size() / 2), zug.id);
    }

    private static void menueOeffnen(ServerPlayer spieler, AbstractContraptionEntity ziel) {
        UUID zugId = schluessel(ziel);
        Train zug = zugVon(ziel);
        MENUE_ZUG.put(spieler.getUUID(), zugId);
        PacketDistributor.sendToPlayer(spieler, new Pakete.MenueDaten(zugId,
            zug != null ? zug.name.getString() : "Fahrzeug", einstellungen(spieler.server, zugId)));
    }

    /** Nur der Zug, dessen Menue der Server selbst geoeffnet hat, darf geaendert werden. */
    public static void speichern(ServerPlayer spieler, UUID zug, Einstellungen werte) {
        if (spieler.isSpectator() || !zug.equals(MENUE_ZUG.get(spieler.getUUID())))
            return;
        ZugDaten.von(spieler.server).setze(zug, werte.geprueft());
    }

    private static void innenlicht(ServerPlayer spieler, List<AbstractContraptionEntity> waggons) {
        boolean vorhanden = false;
        boolean alleAn = true;
        for (AbstractContraptionEntity waggon : waggons)
            for (BlockPos pos : lampen(waggon)) {
                BlockState state = zustand(waggon, pos);
                if (state == null || ((LampenBlock) state.getBlock()).art() != LampenArt.INNEN)
                    continue;
                vorhanden = true;
                alleAn &= state.getValue(LampenBlock.MODUS) != LichtModus.AUS;
            }
        if (!vorhanden) {
            melden(spieler, "meldung.zuglichter.kein_innenlicht");
            return;
        }
        for (AbstractContraptionEntity waggon : waggons)
            for (BlockPos pos : lampen(waggon)) {
                BlockState state = zustand(waggon, pos);
                if (state != null && ((LampenBlock) state.getBlock()).art() == LampenArt.INNEN)
                    setzeModus(waggon, pos, alleAn ? LichtModus.AUS : LichtModus.AN);
            }
        melden(spieler, alleAn ? "meldung.zuglichter.innen_aus" : "meldung.zuglichter.innen_an");
    }

    // ---------------------------------------------------------------- Strassenbahn

    private static String klingeln(MinecraftServer server, AbstractContraptionEntity entity) {
        Einstellungen werte = einstellungen(server, schluessel(entity));
        PacketDistributor.sendToPlayersTrackingEntity(entity, new Pakete.Klang(entity.getId(),
            KlangArt.KLINGEL.ordinal(), werte.klingel(), werte.pegel()));
        return werte.klingel();
    }

    /**
     * Links und rechts gelten in Fahrtrichtung. Steht der Zug, gilt die Richtung,
     * in die der Spieler entlang des Zuges schaut. So passt es auch bei Zweirichtungsbahnen.
     */
    private static Vec3 vorwaerts(ServerPlayer spieler, AbstractContraptionEntity ziel) {
        Vec3 fahrt = FAHRTRICHTUNG.get(ziel);
        if (fahrt != null)
            return fahrt;
        Vec3 blick = spieler.getLookAngle();
        Vec3 achse = achse(ziel);
        if (achse == null)
            return blick;
        return achse.dot(blick) < 0 ? achse.scale(-1) : achse;
    }

    /** Laengsachse eines Waggons in Weltkoordinaten. */
    private static Vec3 achse(AbstractContraptionEntity entity) {
        if (!(entity.getContraption() instanceof CarriageContraption waggon))
            return null;
        var richtung = waggon.getAssemblyDirection();
        return entity.applyRotation(
            new Vec3(richtung.getStepX(), richtung.getStepY(), richtung.getStepZ()), 1f);
    }

    private static void blinken(ServerPlayer spieler, AbstractContraptionEntity ziel,
                                List<AbstractContraptionEntity> waggons, Aktion aktion) {
        Vec3 bezug = vorwaerts(spieler, ziel);
        record Blinker(AbstractContraptionEntity waggon, BlockPos pos, boolean gewuenscht, boolean an) {}
        List<Blinker> alle = new ArrayList<>();

        for (AbstractContraptionEntity waggon : waggons) {
            Vec3 vorn = achse(waggon);
            if (vorn == null)
                vorn = bezug;
            else if (vorn.dot(bezug) < 0)
                vorn = vorn.scale(-1);
            Vec3 rechts = new Vec3(-vorn.z, 0, vorn.x).normalize();
            Vec3 mitte = waggon.toGlobalVector(Vec3.atCenterOf(BlockPos.ZERO), 1f);
            for (BlockPos pos : lampen(waggon)) {
                BlockState state = zustand(waggon, pos);
                if (state == null || ((LampenBlock) state.getBlock()).art() != LampenArt.BLINKER)
                    continue;
                double seite = waggon.toGlobalVector(Vec3.atCenterOf(pos), 1f).subtract(mitte).dot(rechts);
                boolean gewuenscht = aktion == Aktion.WARNBLINKER
                    || (aktion == Aktion.BLINKER_RECHTS ? seite > 0.25 : seite < -0.25);
                alle.add(new Blinker(waggon, pos, gewuenscht, state.getValue(LampenBlock.MODUS) != LichtModus.AUS));
            }
        }
        if (alle.stream().noneMatch(Blinker::gewuenscht)) {
            melden(spieler, "meldung.zuglichter.keine_blinker");
            return;
        }
        // Zweiter Druck auf dieselbe Taste schaltet wieder aus.
        boolean laeuftSchon = alle.stream().allMatch(b -> b.gewuenscht() == b.an());
        for (Blinker blinker : alle)
            setzeModus(blinker.waggon(), blinker.pos(),
                !laeuftSchon && blinker.gewuenscht() ? LichtModus.AN : LichtModus.AUS);
        melden(spieler, laeuftSchon ? "meldung.zuglichter.blinker_aus"
            : "meldung.zuglichter." + aktion.name().toLowerCase(Locale.ROOT));
        spieler.serverLevel().playSound(null, spieler.blockPosition(), SoundEvents.LEVER_CLICK,
            SoundSource.PLAYERS, 0.5f, 1.6f);
    }

    /** Bremslichter gehen an, solange der Zug langsamer wird, und leuchten kurz nach. */
    private static void bremslichter(Train zug) {
        double tempo = Math.abs(zug.speed);
        Double vorher = LETZTES_TEMPO.put(zug.id, tempo);
        if (vorher != null && vorher - tempo > 0.001)
            BREMST_BIS.put(zug.id, ticks + 16);
        LichtModus soll = BREMST_BIS.getOrDefault(zug.id, 0L) > ticks ? LichtModus.AN : LichtModus.AUS;
        for (Carriage waggon : zug.carriages) {
            waggon.forEachPresentEntity(entity -> {
                for (BlockPos pos : lampen(entity)) {
                    BlockState state = zustand(entity, pos);
                    if (state != null && ((LampenBlock) state.getBlock()).art() == LampenArt.BREMS)
                        setzeModus(entity, pos, soll);
                }
            });
        }
    }

    // ---------------------------------------------------------------- Lampen

    private static List<BlockPos> lampen(AbstractContraptionEntity entity) {
        Contraption contraption = entity.getContraption();
        if (contraption == null)
            return List.of();
        Lampenliste liste = LAMPEN.get(entity);
        if (liste == null || liste.contraption() != contraption) {
            List<BlockPos> positionen = new ArrayList<>();
            contraption.getBlocks().forEach((pos, info) -> {
                if (info.state().getBlock() instanceof LampenBlock)
                    positionen.add(pos);
            });
            liste = new Lampenliste(contraption, positionen);
            LAMPEN.put(entity, liste);
        }
        return liste.positionen();
    }

    private static boolean istZuglicht(BlockState state) {
        return state != null && ((LampenBlock) state.getBlock()).art().istZuglicht();
    }

    private static BlockState zustand(AbstractContraptionEntity entity, BlockPos pos) {
        Contraption contraption = entity.getContraption();
        if (contraption == null)
            return null;
        StructureBlockInfo info = contraption.getBlocks().get(pos);
        if (info == null || !(info.state().getBlock() instanceof LampenBlock))
            return null;
        return info.state();
    }

    private static void ersetze(AbstractContraptionEntity entity, BlockPos pos, BlockState neu) {
        StructureBlockInfo info = entity.getContraption().getBlocks().get(pos);
        if (info.state() != neu)
            entity.setBlock(pos, new StructureBlockInfo(info.pos(), neu, info.nbt()));
    }

    private static void setzeModus(AbstractContraptionEntity entity, BlockPos pos, LichtModus modus) {
        BlockState state = zustand(entity, pos);
        if (state != null)
            ersetze(entity, pos, state.setValue(LampenBlock.MODUS, modus));
    }

    private static void grussSchritt(Gruss gruss, boolean hell) {
        LichtModus grund = gruss.vorherAn ? LichtModus.AN : LichtModus.AUS;
        for (AbstractContraptionEntity waggon : gruss.waggons) {
            if (!waggon.isAlive())
                continue;
            for (BlockPos pos : lampen(waggon)) {
                BlockState state = zustand(waggon, pos);
                if (!istZuglicht(state) || ((LampenBlock) state.getBlock()).art() == LampenArt.SCHLUSS)
                    continue;
                // Rote Wechsellichter blinken nicht mit.
                if (hell && state.getBlock() instanceof WechsellichtBlock && state.getValue(WechsellichtBlock.ROT))
                    continue;
                setzeModus(waggon, pos, hell ? LichtModus.FERN : grund);
            }
        }
    }

    // ---------------------------------------------------------------- Ticks

    public static void tick(MinecraftServer server) {
        ticks++;

        for (Iterator<Gruss> it = GRUESSE.values().iterator(); it.hasNext(); ) {
            Gruss gruss = it.next();
            gruss.alter++;
            if (gruss.alter % SCHRITT != 0)
                continue;
            int schritt = gruss.alter / SCHRITT;
            grussSchritt(gruss, schritt % 2 == 0 && schritt < SCHRITTE);
            if (schritt >= SCHRITTE - 1)
                it.remove();
        }

        for (var it = NACHKLANG.entrySet().iterator(); it.hasNext(); ) {
            var eintrag = it.next();
            if (ticks < eintrag.getValue())
                continue;
            if (eintrag.getKey().isAlive())
                klingeln(server, eintrag.getKey());
            it.remove();
        }

        for (var it = HUPEN.entrySet().iterator(); it.hasNext(); ) {
            var eintrag = it.next();
            if (ticks < eintrag.getValue().ende()
                && server.getPlayerList().getPlayer(eintrag.getKey().spieler()) != null)
                continue;
            hornStoppen(eintrag.getValue(), eintrag.getKey().hoch());
            it.remove();
        }

        if (ticks % 2 != 0)
            return;
        for (Train zug : Create.RAILWAYS.trains.values()) {
            bremslichter(zug);
            abfahrtPruefen(server, zug);
            for (Carriage waggon : zug.carriages) {
                waggon.forEachPresentEntity(entity -> {
                    if (entity.level() instanceof ServerLevel level && entity.isAlive())
                        waggonTick(level, entity);
                });
            }
        }
    }

    private static void waggonTick(ServerLevel level, AbstractContraptionEntity entity) {
        List<BlockPos> positionen = lampen(entity);
        if (positionen.isEmpty())
            return;

        Vec3 jetzt = entity.position();
        Vec3 vorher = LETZTE_POSITION.put(entity, jetzt);
        Vec3 bewegung = vorher == null ? Vec3.ZERO : jetzt.subtract(vorher);
        // Spruenge (Portale, Neuladen) nicht als Fahrt werten.
        boolean faehrt = bewegung.lengthSqr() > 0.0025 && bewegung.lengthSqr() < 64;
        if (faehrt)
            FAHRTRICHTUNG.put(entity, bewegung.normalize());
        else
            FAHRTRICHTUNG.remove(entity);

        for (BlockPos pos : positionen) {
            BlockState state = zustand(entity, pos);
            if (state == null)
                continue;
            var facing = state.getValue(LampenBlock.FACING);
            Vec3 richtung = entity.applyRotation(
                new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ()), 1f);

            if (faehrt && state.getBlock() instanceof WechsellichtBlock) {
                double anteil = richtung.dot(bewegung.normalize());
                // Seitlich montierte Lampen behalten ihre Farbe.
                if (Math.abs(anteil) > 0.5) {
                    state = state.setValue(WechsellichtBlock.ROT, anteil < 0);
                    ersetze(entity, pos, state);
                }
            }

            LichtModus modus = state.getValue(LampenBlock.MODUS);
            LampenArt art = ((LampenBlock) state.getBlock()).art();
            boolean rot = state.getBlock() instanceof WechsellichtBlock && state.getValue(WechsellichtBlock.ROT);
            if (modus != LichtModus.AUS && art == LampenArt.INNEN) {
                Vec3 innen = entity.toGlobalVector(Vec3.atCenterOf(pos), 1f);
                LichtscheinBlock.setzen(level, BlockPos.containing(innen.add(richtung.scale(1))));
                continue;
            }
            if (modus == LichtModus.AUS || (art != LampenArt.FRONT && art != LampenArt.WECHSEL) || rot)
                continue;

            Vec3 lampe = entity.toGlobalVector(Vec3.atCenterOf(pos), 1f);
            LichtscheinBlock.setzen(level, BlockPos.containing(lampe.add(richtung.scale(2))));
            LichtscheinBlock.setzen(level, BlockPos.containing(lampe.add(richtung.scale(7))));
            if (modus == LichtModus.FERN)
                LichtscheinBlock.setzen(level, BlockPos.containing(lampe.add(richtung.scale(13))));
        }
    }

    public static void beenden() {
        // Laufende Gruesse sauber abschliessen, damit nichts auf Fernlicht stehen bleibt.
        GRUESSE.values().forEach(g -> grussSchritt(g, false));
        GRUESSE.clear();
        LETZTE_POSITION.clear();
        LAMPEN.clear();
        SPERRE.clear();
        FAHRTRICHTUNG.clear();
        LETZTES_TEMPO.clear();
        BREMST_BIS.clear();
        NACHKLANG.clear();
        HUPEN.clear();
        STEHT_SEIT.clear();
        MENUE_ZUG.clear();
        LichtscheinBlock.vergessen();
    }
}
