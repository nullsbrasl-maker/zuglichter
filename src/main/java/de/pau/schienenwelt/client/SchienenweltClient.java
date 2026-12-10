package de.pau.schienenwelt.client;

import de.pau.schienenwelt.Schienenwelt;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Schienenwelt.MODID, dist = Dist.CLIENT)
public class SchienenweltClient {
    public SchienenweltClient(IEventBus modBus) {
        modBus.addListener(RegisterKeyMappingsEvent.class, e -> Steuerung.ALLE.forEach(e::register));
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, e -> {
            e.registerEntityRenderer(Schienenwelt.ZUG.get(), ZugRenderer::new);
            e.registerBlockEntityRenderer(Schienenwelt.SIGNAL_BE.get(), StreckenRenderer.Signal::new);
            e.registerBlockEntityRenderer(Schienenwelt.TEMPO_BE.get(), StreckenRenderer.Tempo::new);
            e.registerBlockEntityRenderer(Schienenwelt.HALT_BE.get(), StreckenRenderer.Halt::new);
        });
        modBus.addListener(RegisterGuiLayersEvent.class, e -> e.registerAboveAll(
            ResourceLocation.fromNamespaceAndPath(Schienenwelt.MODID, "fuehrerstand"), Hud::zeichnen));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> {
            Steuerung.tick();
            ZugKlaenge.tick();
            Hud.tick();
        });
        NeoForge.EVENT_BUS.addListener(InputEvent.InteractionKeyMappingTriggered.class, Steuerung::klick);
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> ZugKlaenge.allesAus());
    }
}
