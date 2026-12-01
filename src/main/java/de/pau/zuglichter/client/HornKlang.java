package de.pau.zuglichter.client;

import java.util.HashMap;
import java.util.Map;

import de.pau.zuglichter.Pakete;
import de.pau.zuglichter.KlangArt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/** Horn in Endlosschleife, das mit dem Waggon mitfaehrt. */
public class HornKlang extends AbstractTickableSoundInstance {
    private static final Map<String, HornKlang> LAUFEND = new HashMap<>();
    private static final int NOTAUS = 220;

    private final Entity waggon;
    private final float pegel;
    private int alter;
    private int ausklang = -1;

    private HornKlang(Entity waggon, Pakete.HornTon paket) {
        super(KlangWahl.finden(paket.hoch() ? KlangArt.HORN_HOCH : KlangArt.HORN_TIEF, paket.wahl()),
            SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.waggon = waggon;
        this.pegel = paket.pegel();
        this.looping = true;
        this.delay = 0;
        this.volume = pegel;
        folgen();
    }

    static void empfangen(Pakete.HornTon paket) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null)
            return;
        String schluessel = paket.entityId() + (paket.hoch() ? "h" : "t");
        HornKlang alt = LAUFEND.remove(schluessel);
        if (alt != null)
            alt.beenden();
        if (!paket.an())
            return;
        Entity waggon = mc.level.getEntity(paket.entityId());
        if (waggon == null)
            return;
        HornKlang neu = new HornKlang(waggon, paket);
        LAUFEND.put(schluessel, neu);
        mc.getSoundManager().play(neu);
    }

    private void beenden() {
        if (ausklang < 0)
            ausklang = 4;
    }

    private void folgen() {
        x = waggon.getX();
        y = waggon.getY() + 1;
        z = waggon.getZ();
    }

    @Override
    public void tick() {
        if (!waggon.isAlive() || ++alter > NOTAUS) {
            stop();
            return;
        }
        folgen();
        if (ausklang >= 0) {
            volume = pegel * ausklang / 5f;
            if (ausklang-- == 0)
                stop();
        }
    }
}
