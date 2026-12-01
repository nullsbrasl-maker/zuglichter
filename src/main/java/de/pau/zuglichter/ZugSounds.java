package de.pau.zuglichter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Alle waehlbaren Sounds. Die Reihenfolge der Listen ist die Nummer in den Einstellungen. */
public final class ZugSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
        DeferredRegister.create(Registries.SOUND_EVENT, Zuglichter.MODID);

    /** Namensteile der Hornarten. */
    public static final List<String> HOERNER = List.of("lok", "ezug", "diesel", "tram");
    /** Abfahrtssignale. */
    public static final List<String> ABFAHRTEN = List.of("tuerpiepen", "gong", "pfiff", "doppelton");

    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> ALLE = new HashMap<>();

    static {
        for (String art : HOERNER) {
            anmelden("horn_" + art + "_tief");
            anmelden("horn_" + art + "_hoch");
        }
        for (String name : ABFAHRTEN)
            anmelden("abfahrt_" + name);
    }

    private static void anmelden(String name) {
        ALLE.put(name, SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath(Zuglichter.MODID, name))));
    }

    public static SoundEvent horn(int art, boolean hoch) {
        int index = Math.floorMod(art, HOERNER.size());
        return ALLE.get("horn_" + HOERNER.get(index) + (hoch ? "_hoch" : "_tief")).get();
    }

    public static SoundEvent abfahrt(int art) {
        return ALLE.get("abfahrt_" + ABFAHRTEN.get(Math.floorMod(art, ABFAHRTEN.size()))).get();
    }

    private ZugSounds() {}
}
