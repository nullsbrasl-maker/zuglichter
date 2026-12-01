package de.pau.zuglichter.client;

import de.pau.zuglichter.Pakete;
import net.minecraft.client.Minecraft;

/** Pakete vom Server. Wird nur auf dem Client aufgerufen. */
public final class ClientEmpfang {
    public static void horn(Pakete.HornTon paket) {
        HornKlang.empfangen(paket);
    }

    public static void menue(Pakete.MenueDaten daten) {
        Minecraft.getInstance().setScreen(new ZugMenue(daten));
    }

    private ClientEmpfang() {}
}
