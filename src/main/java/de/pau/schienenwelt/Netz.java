package de.pau.schienenwelt;

import de.pau.schienenwelt.client.ClientNetz;
import de.pau.schienenwelt.strecke.HaltestelleBE;
import de.pau.schienenwelt.zug.Zug;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Alle Netzwerkpakete der Mod. */
public final class Netz {

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typ(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Schienenwelt.MODID, name));
    }

    // ------------------------------------------------------------------ Client -> Server

    /** Gehaltene Fahrtasten: Bit 0 = W, Bit 1 = S, Bit 2 = Schnellbremse. */
    public record Steuer(int bits) implements CustomPacketPayload {
        public static final Type<Steuer> TYPE = typ("steuer");
        public static final StreamCodec<ByteBuf, Steuer> CODEC =
            ByteBufCodecs.VAR_INT.map(Steuer::new, Steuer::bits);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Eine einmalige Taste im Fuehrerstand. */
    public record Aktion(int art) implements CustomPacketPayload {
        public static final Type<Aktion> TYPE = typ("aktion");
        public static final StreamCodec<ByteBuf, Aktion> CODEC =
            ByteBufCodecs.VAR_INT.map(Aktion::new, Aktion::art);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Klick auf einen Wagen (Einsteigen oder Entfernen). */
    public record WagenKlick(int zug, int wagen, float lz, boolean angriff, boolean schleichen)
        implements CustomPacketPayload {
        public static final Type<WagenKlick> TYPE = typ("wagen_klick");
        public static final StreamCodec<ByteBuf, WagenKlick> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WagenKlick::zug, ByteBufCodecs.VAR_INT, WagenKlick::wagen,
            ByteBufCodecs.FLOAT, WagenKlick::lz, ByteBufCodecs.BOOL, WagenKlick::angriff,
            ByteBufCodecs.BOOL, WagenKlick::schleichen, WagenKlick::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Einstellungen aus dem Zug-Menue. */
    public record Einstellen(int zug, String linie, String ziel, int lack, boolean sifa, boolean pzb,
                             boolean ansagen) implements CustomPacketPayload {
        public static final Type<Einstellen> TYPE = typ("einstellen");
        public static final StreamCodec<ByteBuf, Einstellen> CODEC = StreamCodec.of((buf, p) -> {
            ByteBufCodecs.VAR_INT.encode(buf, p.zug());
            ByteBufCodecs.STRING_UTF8.encode(buf, p.linie());
            ByteBufCodecs.STRING_UTF8.encode(buf, p.ziel());
            ByteBufCodecs.VAR_INT.encode(buf, p.lack());
            buf.writeBoolean(p.sifa());
            buf.writeBoolean(p.pzb());
            buf.writeBoolean(p.ansagen());
        }, buf -> new Einstellen(ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.STRING_UTF8.decode(buf),
            ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), buf.readBoolean(),
            buf.readBoolean(), buf.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Neuer Name fuer ein Bahnhofsschild. */
    public record HaltName(BlockPos pos, String name) implements CustomPacketPayload {
        public static final Type<HaltName> TYPE = typ("halt_name");
        public static final StreamCodec<ByteBuf, HaltName> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, HaltName::pos, ByteBufCodecs.STRING_UTF8, HaltName::name, HaltName::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ------------------------------------------------------------------ Server -> Client

    /** Lage aller Drehgestelle eines Zuges. Erster Punkt genau, der Rest als Abstand. */
    public record Stand(int zug, double[] werte) implements CustomPacketPayload {
        public static final Type<Stand> TYPE = typ("stand");
        public static final StreamCodec<ByteBuf, Stand> CODEC = StreamCodec.of((buf, p) -> {
            ByteBufCodecs.VAR_INT.encode(buf, p.zug());
            double[] w = p.werte();
            ByteBufCodecs.VAR_INT.encode(buf, w.length);
            if (w.length < 3)
                return;
            buf.writeDouble(w[0]);
            buf.writeDouble(w[1]);
            buf.writeDouble(w[2]);
            for (int i = 3; i < w.length; i++)
                buf.writeFloat((float) (w[i] - w[i % 3]));
        }, buf -> {
            int id = ByteBufCodecs.VAR_INT.decode(buf);
            int n = Math.min(ByteBufCodecs.VAR_INT.decode(buf), 600);
            double[] w = new double[n];
            if (n >= 3) {
                w[0] = buf.readDouble();
                w[1] = buf.readDouble();
                w[2] = buf.readDouble();
                for (int i = 3; i < n; i++)
                    w[i] = w[i % 3] + buf.readFloat();
            }
            return new Stand(id, w);
        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Horn eines Zuges an oder aus. */
    public record Horn(int zug, boolean hoch, boolean an) implements CustomPacketPayload {
        public static final Type<Horn> TYPE = typ("horn");
        public static final StreamCodec<ByteBuf, Horn> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Horn::zug, ByteBufCodecs.BOOL, Horn::hoch, ByteBufCodecs.BOOL, Horn::an,
            Horn::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Grosse Einblendung fuer Fahrgaeste ("Naechster Halt ..."). */
    public record Ansage(String titel, String unter) implements CustomPacketPayload {
        public static final Type<Ansage> TYPE = typ("ansage");
        public static final StreamCodec<ByteBuf, Ansage> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Ansage::titel, ByteBufCodecs.STRING_UTF8, Ansage::unter, Ansage::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Oeffnet den Namens-Editor fuer ein Bahnhofsschild. */
    public record HaltEditor(BlockPos pos, String name) implements CustomPacketPayload {
        public static final Type<HaltEditor> TYPE = typ("halt_editor");
        public static final StreamCodec<ByteBuf, HaltEditor> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, HaltEditor::pos, ByteBufCodecs.STRING_UTF8, HaltEditor::name, HaltEditor::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void registrieren(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar netz = event.registrar("1");
        netz.playToServer(Steuer.TYPE, Steuer.CODEC, (p, k) -> {
            if (k.player() instanceof ServerPlayer s && s.getVehicle() instanceof Zug zug)
                zug.eingabe(s, p.bits());
        });
        netz.playToServer(Aktion.TYPE, Aktion.CODEC, (p, k) -> {
            if (k.player() instanceof ServerPlayer s && s.getVehicle() instanceof Zug zug)
                zug.aktion(s, p.art());
        });
        netz.playToServer(WagenKlick.TYPE, WagenKlick.CODEC, (p, k) -> {
            if (k.player() instanceof ServerPlayer s) {
                Entity e = s.level().getEntity(p.zug());
                if (e instanceof Zug zug)
                    zug.wagenKlick(s, p.wagen(), p.lz(), p.angriff(), p.schleichen());
            }
        });
        netz.playToServer(Einstellen.TYPE, Einstellen.CODEC, (p, k) -> {
            if (k.player() instanceof ServerPlayer s && s.getVehicle() instanceof Zug zug && zug.getId() == p.zug())
                zug.einstellen(s, p);
        });
        netz.playToServer(HaltName.TYPE, HaltName.CODEC, (p, k) -> {
            if (k.player() instanceof ServerPlayer s && s.blockPosition().distSqr(p.pos()) < 100
                && s.level().getBlockEntity(p.pos()) instanceof HaltestelleBE halt)
                halt.setzeName(p.name());
        });
        // Diese Handler laufen nur auf dem Client.
        netz.playToClient(Stand.TYPE, Stand.CODEC, (p, k) -> ClientNetz.stand(p));
        netz.playToClient(Horn.TYPE, Horn.CODEC, (p, k) -> ClientNetz.horn(p));
        netz.playToClient(Ansage.TYPE, Ansage.CODEC, (p, k) -> ClientNetz.ansage(p));
        netz.playToClient(HaltEditor.TYPE, HaltEditor.CODEC, (p, k) -> ClientNetz.haltEditor(p));
    }

    private Netz() {}
}
