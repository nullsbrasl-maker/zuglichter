package de.pau.zuglichter.tuer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/** Tueren an Zuegen: per Taste und automatisch am Bahnhof. */
public final class ZugTueren {
    private record Liste(Contraption contraption, List<BlockPos> positionen) {}

    private static final Map<AbstractContraptionEntity, Liste> CACHE = new WeakHashMap<>();
    /** Zuege, die zuletzt an einem Bahnhof standen. */
    private static final Map<UUID, Boolean> HALT = new HashMap<>();
    /** Zuege, bei denen die Automatik ausgeschaltet wurde (bis zum Neustart). */
    private static final Set<UUID> AUTO_AUS = new HashSet<>();

    private record Animation(AbstractContraptionEntity entity, BlockPos pos) {}

    private static final List<Animation> ANIMATIONEN = new ArrayList<>();

    private static List<BlockPos> tueren(AbstractContraptionEntity entity) {
        Contraption contraption = entity.getContraption();
        if (contraption == null)
            return List.of();
        Liste liste = CACHE.get(entity);
        if (liste == null || liste.contraption() != contraption) {
            List<BlockPos> positionen = new ArrayList<>();
            contraption.getBlocks().forEach((pos, info) -> {
                if (info.state().getBlock() instanceof TuerBlock)
                    positionen.add(pos);
            });
            liste = new Liste(contraption, positionen);
            CACHE.put(entity, liste);
        }
        return liste.positionen();
    }

    private static UUID zugId(AbstractContraptionEntity entity) {
        return entity instanceof CarriageContraptionEntity c ? c.trainId : entity.getUUID();
    }

    /** @return Anzahl der Tueren, die ihren Zustand geaendert haben */
    public static int setzen(List<AbstractContraptionEntity> waggons, boolean offen) {
        int geaendert = 0;
        for (AbstractContraptionEntity waggon : waggons) {
            if (!waggon.isAlive() || waggon.getContraption() == null)
                continue;
            int hier = 0;
            for (BlockPos pos : tueren(waggon)) {
                StructureBlockInfo info = waggon.getContraption().getBlocks().get(pos);
                if (info == null || !(info.state().getBlock() instanceof TuerBlock)
                    || info.state().getValue(TuerBlock.OFFEN) == offen)
                    continue;
                BlockState neu = info.state().setValue(TuerBlock.OFFEN, offen);
                waggon.setBlock(pos, new StructureBlockInfo(info.pos(), neu, info.nbt()));
                Animation anim = new Animation(waggon, pos);
                if (!ANIMATIONEN.contains(anim))
                    ANIMATIONEN.add(anim);
                hier++;
            }
            if (hier > 0)
                waggon.level().playSound(null, waggon.getX(), waggon.getY(), waggon.getZ(),
                    offen ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.8f, 1.1f);
            geaendert += hier;
        }
        return geaendert;
    }

    private static boolean gibtTueren(List<AbstractContraptionEntity> waggons) {
        for (AbstractContraptionEntity waggon : waggons)
            if (!tueren(waggon).isEmpty())
                return true;
        return false;
    }

    private static boolean irgendeineOffen(List<AbstractContraptionEntity> waggons) {
        for (AbstractContraptionEntity waggon : waggons)
            for (BlockPos pos : tueren(waggon)) {
                StructureBlockInfo info = waggon.getContraption().getBlocks().get(pos);
                if (info != null && info.state().getBlock() instanceof TuerBlock && info.state().getValue(TuerBlock.OFFEN))
                    return true;
            }
        return false;
    }

    /** @return &gt; 0 geoeffnet, &lt; 0 geschlossen, 0 keine Tueren */
    public static int umschalten(List<AbstractContraptionEntity> waggons) {
        if (!gibtTueren(waggons))
            return 0;
        boolean schliessen = irgendeineOffen(waggons);
        setzen(waggons, !schliessen);
        return schliessen ? -1 : 1;
    }

    /** @return true, wenn die Automatik jetzt an ist */
    public static boolean autoUmschalten(AbstractContraptionEntity ziel) {
        UUID id = zugId(ziel);
        if (AUTO_AUS.remove(id))
            return true;
        AUTO_AUS.add(id);
        return false;
    }

    public static boolean hatTueren(List<AbstractContraptionEntity> waggons) {
        return gibtTueren(waggons);
    }

    /** Oeffnet beim Halt am Bahnhof und schliesst beim Anfahren. */
    private static void animieren() {
        for (java.util.Iterator<Animation> it = ANIMATIONEN.iterator(); it.hasNext(); ) {
            Animation a = it.next();
            Contraption contraption = a.entity().isAlive() ? a.entity().getContraption() : null;
            StructureBlockInfo info = contraption == null ? null : contraption.getBlocks().get(a.pos());
            if (info == null || !(info.state().getBlock() instanceof TuerBlock)) {
                it.remove();
                continue;
            }
            BlockState neu = TuerBlock.schritt(info.state());
            if (neu != info.state())
                a.entity().setBlock(a.pos(), new StructureBlockInfo(info.pos(), neu, info.nbt()));
            if (neu.getValue(TuerBlock.STUFE) == TuerBlock.ziel(neu))
                it.remove();
        }
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % TuerBlock.SCHRITT_TICKS == 0)
            animieren();
        if (server.getTickCount() % 10 != 0)
            return;
        for (Train zug : Create.RAILWAYS.trains.values()) {
            if (zug.graph == null)
                continue;
            boolean steht = zug.getCurrentStation() != null && Math.abs(zug.speed) < 0.01;
            boolean faehrt = Math.abs(zug.speed) > 0.05;
            Boolean vorher = HALT.get(zug.id);
            if (vorher == null) {
                HALT.put(zug.id, steht);
                continue;
            }
            if (!vorher && steht)
                HALT.put(zug.id, true);
            else if (vorher && faehrt)
                HALT.put(zug.id, false);
            else
                continue;
            if (AUTO_AUS.contains(zug.id))
                continue;
            List<AbstractContraptionEntity> waggons = new ArrayList<>();
            for (Carriage c : zug.carriages) {
                CarriageContraptionEntity e = c.anyAvailableEntity();
                if (e != null)
                    waggons.add(e);
            }
            setzen(waggons, steht);
        }
    }

    public static void vergessen() {
        HALT.clear();
        ANIMATIONEN.clear();
    }

    private ZugTueren() {}
}
