package de.pau.zuglichter.client;

import de.pau.zuglichter.KlangArt;
import de.pau.zuglichter.Pakete;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/** Pakete vom Server. Wird nur auf dem Client aufgerufen. */
public final class ClientEmpfang {
    public static void horn(Pakete.HornTon paket) {
        HornKlang.empfangen(paket);
    }

    public static void klang(Pakete.Klang paket) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || paket.art() < 0 || paket.art() >= KlangArt.values().length)
            return;
        Entity waggon = mc.level.getEntity(paket.entityId());
        if (waggon == null)
            return;
        KlangArt art = KlangArt.values()[paket.art()];
        mc.getSoundManager().play(new SimpleSoundInstance(KlangWahl.finden(art, paket.wahl()),
            SoundSource.BLOCKS, paket.pegel(), art == KlangArt.KLINGEL && !paket.wahl().startsWith(KlangArt.EIGEN)
                ? 1.2f : 1.0f,
            SoundInstance.createUnseededRandom(), waggon.getX(), waggon.getY() + 1, waggon.getZ()));
    }

    public static void editor(Pakete.AnzeigeOeffnen paket) {
        Minecraft.getInstance().setScreen(new AnzeigeEditor(paket.anzeige(), paket.imZug()));
    }

    public static void ankunft(Pakete.AnkunftStand paket) {
        AnkunftCache.setze(paket.liste());
    }

    public static void stand(Pakete.AnzeigeStand paket) {
        AnzeigeCache.setze(paket.id(), paket.anzeige());
    }

    public static void menue(Pakete.MenueDaten daten) {
        Minecraft.getInstance().setScreen(new ZugMenue(daten));
    }

    private ClientEmpfang() {}
}
