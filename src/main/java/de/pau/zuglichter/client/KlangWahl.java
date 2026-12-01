package de.pau.zuglichter.client;

import de.pau.zuglichter.KlangArt;
import de.pau.zuglichter.ZugSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Sucht zu einem Namen den passenden Sound auf diesem PC. */
public final class KlangWahl {

    public static boolean vorhanden(KlangArt art, String id) {
        return !id.startsWith(KlangArt.EIGEN)
            || Minecraft.getInstance().getSoundManager().getSoundEvent(ort(art, id)) != null;
    }

    private static ResourceLocation ort(KlangArt art, String id) {
        return ResourceLocation.fromNamespaceAndPath(KlangArt.RAUM,
            art.ordner() + "/" + id.substring(KlangArt.EIGEN.length()));
    }

    /** Fehlt ein eigener Sound auf diesem PC, kommt der eingebaute Standard. */
    public static SoundEvent finden(KlangArt art, String id) {
        String gueltig = art.geprueft(id);
        if (gueltig.startsWith(KlangArt.EIGEN) && vorhanden(art, gueltig))
            return SoundEvent.createVariableRangeEvent(ort(art, gueltig));
        return ZugSounds.eingebaut(art, gueltig);
    }

    private KlangWahl() {}
}
