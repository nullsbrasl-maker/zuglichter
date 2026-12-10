package de.pau.schienenwelt.strecke;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Merkt sich alle geladenen Signale, Tafeln und Bahnhofsschilder je Dimension (nur Server). */
public final class Streckenregister {
    private static final Map<ResourceKey<Level>, Set<BlockPos>> BLOECKE = new HashMap<>();

    public static void hinzu(Level level, BlockPos pos) {
        BLOECKE.computeIfAbsent(level.dimension(), k -> new HashSet<>()).add(pos.immutable());
    }

    public static void weg(Level level, BlockPos pos) {
        Set<BlockPos> s = BLOECKE.get(level.dimension());
        if (s != null)
            s.remove(pos);
    }

    public static Set<BlockPos> alle(Level level) {
        Set<BlockPos> s = BLOECKE.get(level.dimension());
        return s == null ? Collections.emptySet() : s;
    }

    public static void leeren() {
        BLOECKE.clear();
    }

    private Streckenregister() {}
}
