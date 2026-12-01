package de.pau.zuglichter;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Tastendruck vom Client an den Server. */
public record LichtPaket(int aktion) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<LichtPaket> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Zuglichter.MODID, "taste"));

    public static final StreamCodec<ByteBuf, LichtPaket> CODEC =
        StreamCodec.composite(ByteBufCodecs.VAR_INT, LichtPaket::aktion, LichtPaket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void registrieren(RegisterPayloadHandlersEvent event) {
        event.registrar("2").playToServer(TYPE, CODEC, (paket, kontext) -> {
            if (kontext.player() instanceof ServerPlayer spieler
                && paket.aktion() >= 0 && paket.aktion() < Aktion.values().length)
                ZugLichtSteuerung.taste(spieler, Aktion.values()[paket.aktion()]);
        });
    }
}
