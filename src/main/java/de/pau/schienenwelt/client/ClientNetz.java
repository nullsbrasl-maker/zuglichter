package de.pau.schienenwelt.client;

import de.pau.schienenwelt.Netz;
import de.pau.schienenwelt.zug.Zug;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/** Pakete vom Server. Wird nur auf dem Client aufgerufen. */
public final class ClientNetz {
    public static void stand(Netz.Stand p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null)
            return;
        Entity e = mc.level.getEntity(p.zug());
        if (e instanceof Zug zug)
            zug.empfangeStand(p.werte());
    }

    public static void horn(Netz.Horn p) {
    }

    public static void ansage(Netz.Ansage p) {
    }

    public static void haltEditor(Netz.HaltEditor p) {
    }

    private ClientNetz() {}
}
