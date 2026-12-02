package de.pau.zuglichter.client;

import java.util.List;

import de.pau.zuglichter.anzeige.AnkunftServer;
import net.minecraft.client.Minecraft;

final class AnkunftCache {
    private static List<AnkunftServer.Eintrag> liste = List.of();
    private static long stand;

    static void setze(List<AnkunftServer.Eintrag> neu) {
        liste = neu;
        stand = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime();
    }

    static List<AnkunftServer.Eintrag> liste() {
        return liste;
    }

    static float sekundenSeitStand() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : (mc.level.getGameTime() - stand) / 20f;
    }

    static void leeren() {
        liste = List.of();
    }

    private AnkunftCache() {}
}
