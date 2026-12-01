package de.pau.zuglichter.client;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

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

    // GLFW zaehlt nach US-Layout: die Semikolon-Taste ist auf deutschen Tastaturen das Ö.
    private static final KeyMapping SCHALTEN = new KeyMapping("key.zuglichter.schalten",
        KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_SEMICOLON, KATEGORIE);
    // H wie "Hallo". L ist in Minecraft schon mit den Fortschritten belegt.
    private static final KeyMapping GRUSS = new KeyMapping("key.zuglichter.gruss",
        KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, KATEGORIE);

    public ZuglichterClient(IEventBus modBus) {
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            event.register(SCHALTEN);
            event.register(GRUSS);
        });
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> tasten());
    }

    private static void tasten() {
        if (Minecraft.getInstance().player == null)
            return;
        while (SCHALTEN.consumeClick())
            PacketDistributor.sendToServer(new LichtPaket(false));
        while (GRUSS.consumeClick())
            PacketDistributor.sendToServer(new LichtPaket(true));
    }
}
