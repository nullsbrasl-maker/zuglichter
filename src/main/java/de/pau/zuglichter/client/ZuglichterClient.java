package de.pau.zuglichter.client;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import de.pau.zuglichter.Aktion;
import de.pau.zuglichter.LichtPaket;
import de.pau.zuglichter.Zuglichter;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

@Mod(value = Zuglichter.MODID, dist = Dist.CLIENT)
public class ZuglichterClient {
    private static final String KATEGORIE = "key.categories.zuglichter";

    private record ZugTaste(KeyMapping taste, Aktion aktion) {}

    private static final List<ZugTaste> ZUGTASTEN = new ArrayList<>();
    private static final List<KeyMapping> ALLE = new ArrayList<>();

    static {
        // GLFW zaehlt nach US-Layout: die Semikolon-Taste ist auf deutschen Tastaturen das Ö.
        zug("schalten", GLFW.GLFW_KEY_SEMICOLON, Aktion.LICHT);
        zug("gruss", GLFW.GLFW_KEY_H, Aktion.GRUSS);
        zug("blinker_links", GLFW.GLFW_KEY_LEFT, Aktion.BLINKER_LINKS);
        zug("blinker_rechts", GLFW.GLFW_KEY_RIGHT, Aktion.BLINKER_RECHTS);
        zug("warnblinker", GLFW.GLFW_KEY_DOWN, Aktion.WARNBLINKER);
        zug("klingel", GLFW.GLFW_KEY_G, Aktion.KLINGEL);
    }

    private static final KeyMapping KAMERA = taste("kamera", GLFW.GLFW_KEY_K);
    private static final KeyMapping VERFOLGEN = taste("verfolgen", GLFW.GLFW_KEY_J);
    private static final KeyMapping WEICH = taste("weich", GLFW.GLFW_KEY_N);

    private static KeyMapping taste(String name, int code) {
        KeyMapping mapping = new KeyMapping("key.zuglichter." + name,
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, KATEGORIE);
        ALLE.add(mapping);
        return mapping;
    }

    private static void zug(String name, int code, Aktion aktion) {
        ZUGTASTEN.add(new ZugTaste(taste(name, code), aktion));
    }

    public ZuglichterClient(IEventBus modBus) {
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> ALLE.forEach(event::register));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> tasten());
        FreieKamera.registrieren();
    }

    private static void tasten() {
        if (Minecraft.getInstance().player == null)
            return;
        for (ZugTaste eintrag : ZUGTASTEN)
            while (eintrag.taste().consumeClick())
                PacketDistributor.sendToServer(new LichtPaket(eintrag.aktion().ordinal()));
        while (KAMERA.consumeClick())
            FreieKamera.umschalten();
        while (VERFOLGEN.consumeClick())
            FreieKamera.verfolgen();
        while (WEICH.consumeClick())
            FreieKamera.weich();
    }
}
