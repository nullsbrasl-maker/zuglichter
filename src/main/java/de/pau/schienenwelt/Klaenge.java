package de.pau.schienenwelt;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Alle Sounds der Mod (selbst erzeugt, siehe tools_sounds.py). */
public final class Klaenge {
    public static final DeferredRegister<SoundEvent> SOUNDS =
        DeferredRegister.create(Registries.SOUND_EVENT, Schienenwelt.MODID);

    public static final String[] NAMEN = {
        "horn_diesel_tief", "horn_diesel_hoch", "horn_ezug_tief", "horn_ezug_hoch",
        "horn_lok_tief", "horn_lok_hoch", "horn_tram_tief", "horn_tram_hoch",
        "motor_diesel", "motor_elektro", "motor_ice", "motor_lok", "motor_tram",
        "rollen", "bremse", "schienenstoss", "tuer_auf", "tuer_zu", "tuer_piepen",
        "gong", "sifa", "zwangsbremsung", "lzb_warnung", "prellbock", "richtung"};

    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> ALLE = new HashMap<>();

    static {
        for (String name : NAMEN)
            ALLE.put(name, SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(Schienenwelt.MODID, name))));
    }

    public static SoundEvent hole(String name) {
        DeferredHolder<SoundEvent, SoundEvent> h = ALLE.get(name);
        return h == null ? ALLE.get("gong").get() : h.get();
    }

    private Klaenge() {}
}
