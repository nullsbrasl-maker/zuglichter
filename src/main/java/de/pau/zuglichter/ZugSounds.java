package de.pau.zuglichter;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Alle waehlbaren Sounds. Die Reihenfolge der Listen ist die Nummer in den Einstellungen. */
public final class ZugSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
        DeferredRegister.create(Registries.SOUND_EVENT, Zuglichter.MODID);

    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> ALLE = new HashMap<>();

    static {
        for (String art : KlangArt.HORN_TIEF.eingebaut()) {
            anmelden("horn_" + art + "_tief");
            anmelden("horn_" + art + "_hoch");
        }
        for (String name : KlangArt.ABFAHRT.eingebaut())
            anmelden("abfahrt_" + name);
    }

    private static void anmelden(String name) {
        ALLE.put(name, SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath(Zuglichter.MODID, name))));
    }

    /** Der eingebaute Sound. Unbekannte Namen ergeben den Standard der Sorte. */
    public static SoundEvent eingebaut(KlangArt art, String id) {
        String name = art.eingebaut().contains(id) ? id : art.standard();
        return switch (art) {
            case HORN_TIEF -> ALLE.get("horn_" + name + "_tief").get();
            case HORN_HOCH -> ALLE.get("horn_" + name + "_hoch").get();
            case ABFAHRT -> ALLE.get("abfahrt_" + name).get();
            case KLINGEL -> SoundEvents.NOTE_BLOCK_BELL.value();
        };
    }

    private ZugSounds() {}
}
