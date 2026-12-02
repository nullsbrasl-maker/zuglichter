package de.pau.zuglichter.anzeige;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Alle Anzeige-Inhalte der Welt. */
public class AnzeigeSpeicher extends SavedData {
    private final Map<UUID, Anzeige> inhalte = new HashMap<>();

    public static AnzeigeSpeicher von(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(AnzeigeSpeicher::new, AnzeigeSpeicher::laden, null), "zuglichter_anzeigen");
    }

    private static AnzeigeSpeicher laden(CompoundTag tag, HolderLookup.Provider registries) {
        AnzeigeSpeicher speicher = new AnzeigeSpeicher();
        for (String schluessel : tag.getAllKeys())
            speicher.inhalte.put(UUID.fromString(schluessel), Anzeige.laden(tag.getCompound(schluessel)));
        return speicher;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        inhalte.forEach((id, anzeige) -> tag.put(id.toString(), anzeige.speichern()));
        return tag;
    }

    public Anzeige hole(UUID id) {
        return inhalte.getOrDefault(id, Anzeige.STANDARD);
    }

    public Anzeige hole(UUID id, Anzeige standard) {
        return inhalte.getOrDefault(id, standard);
    }

    public Map<UUID, Anzeige> alle() {
        return inhalte;
    }

    public void setze(UUID id, Anzeige anzeige) {
        inhalte.put(id, anzeige);
        setDirty();
    }
}
