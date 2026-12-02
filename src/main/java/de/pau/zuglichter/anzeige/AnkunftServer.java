package de.pau.zuglichter.anzeige;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.simibubi.create.Create;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;

import de.pau.zuglichter.Pakete;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sammelt jede Sekunde, welche Bahn wo einfaehrt oder haelt, und schickt es den Spielern. */
public final class AnkunftServer {
    /** @param eta Sekunden bis zur Ankunft, -1 = unbekannt */
    public record Eintrag(String station, String linie, String ziel, int eta, boolean halt) {
        public static final StreamCodec<ByteBuf, Eintrag> CODEC = StreamCodec.of(
            (b, e) -> {
                ByteBufCodecs.STRING_UTF8.encode(b, e.station);
                ByteBufCodecs.STRING_UTF8.encode(b, e.linie);
                ByteBufCodecs.STRING_UTF8.encode(b, e.ziel);
                b.writeInt(e.eta);
                b.writeBoolean(e.halt);
            },
            b -> new Eintrag(ByteBufCodecs.STRING_UTF8.decode(b), ByteBufCodecs.STRING_UTF8.decode(b),
                ByteBufCodecs.STRING_UTF8.decode(b), b.readInt(), b.readBoolean()));
    }

    private static final int MAX_EINTRAEGE = 48;
    private static List<Eintrag> letzte = List.of();
    private static final Map<UUID, String> LETZTES_ZIEL = new HashMap<>();
    /** Train-ID -> ID der Zielanzeige am Zug, damit nicht jede Sekunde alle Bloecke durchsucht werden. */
    private static final Map<UUID, UUID> ANZEIGE_AM_ZUG = new HashMap<>();
    private static final Map<UUID, Long> ANZEIGE_GEPRUEFT = new HashMap<>();

    public static void tick(MinecraftServer server) {
        long zeit = server.getTickCount();
        if (zeit % 20 != 0)
            return;
        AnzeigeSpeicher speicher = AnzeigeSpeicher.von(server);
        List<Eintrag> liste = new ArrayList<>();
        Map<UUID, String> ziele = new HashMap<>();
        for (Train zug : Create.RAILWAYS.trains.values()) {
            if (zug.graph == null || zug.derailed)
                continue;
            String station;
            boolean halt = false;
            int eta = -1;
            if (zug.navigation.destination != null) {
                station = zug.navigation.destination.name;
                double tempo = Math.abs(zug.speed);
                double rest = zug.navigation.distanceToDestination;
                eta = tempo > 0.02 ? (int) (rest / tempo / 20) : (rest < 3 ? 0 : -1);
            } else if (zug.getCurrentStation() != null && Math.abs(zug.speed) < 0.01) {
                station = zug.getCurrentStation().name;
                halt = true;
                eta = 0;
            } else
                continue;
            ziele.put(zug.id, station);

            String linie = "";
            String ziel = "";
            UUID anzeige = anzeigeAmZug(zug, zeit);
            if (anzeige != null) {
                Anzeige a = speicher.hole(anzeige);
                linie = a.linie();
                ziel = a.ziel();
            }
            if (linie.isEmpty() && ziel.isEmpty())
                ziel = zug.name.getString();
            liste.add(new Eintrag(station, linie, ziel, eta, halt));
        }
        liste.sort(Comparator.comparing((Eintrag e) -> !e.halt()).thenComparingInt(e -> e.eta() < 0 ? Integer.MAX_VALUE : e.eta()));
        if (liste.size() > MAX_EINTRAEGE)
            liste = new ArrayList<>(liste.subList(0, MAX_EINTRAEGE));
        if (!liste.equals(letzte)) {
            letzte = liste;
            PacketDistributor.sendToAllPlayers(new Pakete.AnkunftStand(liste));
        }
        ansagen(server, ziele);
        LETZTES_ZIEL.keySet().retainAll(ziele.keySet());
    }

    /** Wer im Zug sitzt, sieht kurz, welcher Halt als naechstes kommt. */
    private static void ansagen(MinecraftServer server, Map<UUID, String> ziele) {
        for (ServerPlayer spieler : server.getPlayerList().getPlayers()) {
            Entity wurzel = spieler.getRootVehicle();
            if (!(wurzel instanceof CarriageContraptionEntity waggon))
                continue;
            String station = ziele.get(waggon.trainId);
            if (station == null)
                continue;
            Train zug = Create.RAILWAYS.trains.get(waggon.trainId);
            if (zug == null || zug.navigation.destination == null)
                continue;
            String bisher = LETZTES_ZIEL.get(waggon.trainId);
            if (!station.equals(bisher))
                spieler.displayClientMessage(Component.translatable("meldung.zuglichter.naechster_halt", station), true);
        }
        LETZTES_ZIEL.putAll(ziele);
    }

    private static UUID anzeigeAmZug(Train zug, long zeit) {
        Long geprueft = ANZEIGE_GEPRUEFT.get(zug.id);
        if (geprueft != null && zeit - geprueft < 200)
            return ANZEIGE_AM_ZUG.get(zug.id);
        ANZEIGE_GEPRUEFT.put(zug.id, zeit);
        UUID gefunden = null;
        for (Carriage waggon : zug.carriages) {
            CarriageContraptionEntity entity = waggon.anyAvailableEntity();
            if (entity == null)
                continue;
            List<UUID> ids = ZugAnzeigen.sammeln(List.of(entity));
            if (!ids.isEmpty()) {
                gefunden = ids.get(0);
                break;
            }
        }
        if (gefunden == null)
            ANZEIGE_AM_ZUG.remove(zug.id);
        else
            ANZEIGE_AM_ZUG.put(zug.id, gefunden);
        return gefunden;
    }

    public static void alleSenden(ServerPlayer spieler) {
        PacketDistributor.sendToPlayer(spieler, new Pakete.AnkunftStand(letzte));
    }

    public static void vergessen() {
        letzte = List.of();
        LETZTES_ZIEL.clear();
        ANZEIGE_AM_ZUG.clear();
        ANZEIGE_GEPRUEFT.clear();
    }

    private AnkunftServer() {}
}
