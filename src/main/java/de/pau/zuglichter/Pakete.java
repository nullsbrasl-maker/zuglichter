package de.pau.zuglichter;

import de.pau.zuglichter.anzeige.Anzeige;
import de.pau.zuglichter.anzeige.AnkunftServer;
import de.pau.zuglichter.anzeige.AnzeigeServer;
import de.pau.zuglichter.client.ClientEmpfang;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.UUID;

/** Alle Netzwerkpakete der Mod. */
public final class Pakete {

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typ(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Zuglichter.MODID, name));
    }

    /** Client -> Server: Horntaste gedrueckt oder losgelassen. */
    public record HornTaste(boolean hoch, boolean an) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<HornTaste> TYPE = typ("horn_taste");
        public static final StreamCodec<ByteBuf, HornTaste> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, HornTaste::hoch, ByteBufCodecs.BOOL, HornTaste::an, HornTaste::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> Client: Horn an einem Waggon starten oder stoppen. */
    public record HornTon(int entityId, String wahl, boolean hoch, boolean an, float pegel)
        implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<HornTon> TYPE = typ("horn_ton");
        public static final StreamCodec<ByteBuf, HornTon> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HornTon::entityId, ByteBufCodecs.STRING_UTF8, HornTon::wahl,
            ByteBufCodecs.BOOL, HornTon::hoch, ByteBufCodecs.BOOL, HornTon::an,
            ByteBufCodecs.FLOAT, HornTon::pegel, HornTon::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> Client: Abfahrtssignal oder Klingel einmal abspielen. */
    public record Klang(int entityId, int art, String wahl, float pegel) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Klang> TYPE = typ("klang");
        public static final StreamCodec<ByteBuf, Klang> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Klang::entityId, ByteBufCodecs.VAR_INT, Klang::art,
            ByteBufCodecs.STRING_UTF8, Klang::wahl, ByteBufCodecs.FLOAT, Klang::pegel, Klang::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> Client: Zug-Menue oeffnen. */
    public record MenueDaten(UUID zug, String name, Einstellungen werte) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<MenueDaten> TYPE = typ("menue");
        public static final StreamCodec<ByteBuf, MenueDaten> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, MenueDaten::zug, ByteBufCodecs.STRING_UTF8, MenueDaten::name,
            Einstellungen.CODEC, MenueDaten::werte, MenueDaten::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client -> Server: Im Menue wurde etwas geaendert. */
    public record Speichern(UUID zug, Einstellungen werte) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Speichern> TYPE = typ("speichern");
        public static final StreamCodec<ByteBuf, Speichern> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Speichern::zug, Einstellungen.CODEC, Speichern::werte, Speichern::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> Client: Anzeigen-Editor oeffnen. */
    public record AnzeigeOeffnen(Anzeige anzeige, int imZug) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<AnzeigeOeffnen> TYPE = typ("anzeige_oeffnen");
        public static final StreamCodec<ByteBuf, AnzeigeOeffnen> CODEC = StreamCodec.composite(
            Anzeige.CODEC, AnzeigeOeffnen::anzeige, ByteBufCodecs.VAR_INT, AnzeigeOeffnen::imZug, AnzeigeOeffnen::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client -> Server: Editor gespeichert. */
    public record AnzeigeSpeichern(Anzeige anzeige, boolean ganzerZug) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<AnzeigeSpeichern> TYPE = typ("anzeige_speichern");
        public static final StreamCodec<ByteBuf, AnzeigeSpeichern> CODEC = StreamCodec.composite(
            Anzeige.CODEC, AnzeigeSpeichern::anzeige, ByteBufCodecs.BOOL, AnzeigeSpeichern::ganzerZug, AnzeigeSpeichern::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> Client: alle einfahrenden und haltenden Bahnen. */
    public record AnkunftStand(java.util.List<AnkunftServer.Eintrag> liste) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<AnkunftStand> TYPE = typ("ankunft_stand");
        public static final StreamCodec<ByteBuf, AnkunftStand> CODEC = StreamCodec.composite(
            AnkunftServer.Eintrag.CODEC.apply(ByteBufCodecs.list()), AnkunftStand::liste, AnkunftStand::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> Client: aktueller Inhalt einer Anzeige. */
    public record AnzeigeStand(UUID id, Anzeige anzeige) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<AnzeigeStand> TYPE = typ("anzeige_stand");
        public static final StreamCodec<ByteBuf, AnzeigeStand> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, AnzeigeStand::id, Anzeige.CODEC, AnzeigeStand::anzeige, AnzeigeStand::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void registrieren(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar netz = event.registrar("6");
        netz.playToServer(LichtPaket.TYPE, LichtPaket.CODEC, (paket, kontext) -> {
            if (kontext.player() instanceof ServerPlayer spieler
                && paket.aktion() >= 0 && paket.aktion() < Aktion.values().length)
                ZugLichtSteuerung.taste(spieler, Aktion.values()[paket.aktion()]);
        });
        netz.playToServer(HornTaste.TYPE, HornTaste.CODEC, (paket, kontext) -> {
            if (kontext.player() instanceof ServerPlayer spieler)
                ZugLichtSteuerung.horn(spieler, paket.hoch(), paket.an());
        });
        netz.playToServer(Speichern.TYPE, Speichern.CODEC, (paket, kontext) -> {
            if (kontext.player() instanceof ServerPlayer spieler)
                ZugLichtSteuerung.speichern(spieler, paket.zug(), paket.werte());
        });
        netz.playToServer(AnzeigeSpeichern.TYPE, AnzeigeSpeichern.CODEC, (paket, kontext) -> {
            if (kontext.player() instanceof ServerPlayer spieler)
                AnzeigeServer.speichern(spieler, paket.anzeige(), paket.ganzerZug());
        });
        // Diese Handler laufen nur auf dem Client.
        netz.playToClient(HornTon.TYPE, HornTon.CODEC, (paket, kontext) -> ClientEmpfang.horn(paket));
        netz.playToClient(Klang.TYPE, Klang.CODEC, (paket, kontext) -> ClientEmpfang.klang(paket));
        netz.playToClient(AnzeigeOeffnen.TYPE, AnzeigeOeffnen.CODEC,
            (paket, kontext) -> ClientEmpfang.editor(paket));
        netz.playToClient(AnkunftStand.TYPE, AnkunftStand.CODEC,
            (paket, kontext) -> ClientEmpfang.ankunft(paket));
        netz.playToClient(AnzeigeStand.TYPE, AnzeigeStand.CODEC,
            (paket, kontext) -> ClientEmpfang.stand(paket));
        netz.playToClient(MenueDaten.TYPE, MenueDaten.CODEC, (paket, kontext) -> ClientEmpfang.menue(paket));
    }

    private Pakete() {}
}
