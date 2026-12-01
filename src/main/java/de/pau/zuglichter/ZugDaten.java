package de.pau.zuglichter;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Speichert die Sound-Einstellungen aller Zuege mit der Welt. */
public class ZugDaten extends SavedData {
    private final Map<UUID, Einstellungen> zuege = new HashMap<>();

    public static ZugDaten von(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(ZugDaten::new, ZugDaten::laden, null), "zuglichter_zuege");
    }

    private static ZugDaten laden(CompoundTag tag, HolderLookup.Provider registries) {
        ZugDaten daten = new ZugDaten();
        for (String schluessel : tag.getAllKeys())
            daten.zuege.put(UUID.fromString(schluessel), Einstellungen.laden(tag.getCompound(schluessel)));
        return daten;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        zuege.forEach((id, werte) -> tag.put(id.toString(), werte.speichern()));
        return tag;
    }

    public Einstellungen hole(UUID zug) {
        return zuege.getOrDefault(zug, Einstellungen.STANDARD);
    }

    public void setze(UUID zug, Einstellungen werte) {
        zuege.put(zug, werte);
        setDirty();
    }
}
