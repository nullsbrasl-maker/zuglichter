package de.pau.zuglichter.anzeige;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import de.pau.zuglichter.Pakete;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public final class AnzeigeServer {
    /** Was ein Spieler gerade bearbeiten darf. */
    private record Bearbeitung(UUID einzeln, List<UUID> zug) {}

    private static final Map<UUID, Bearbeitung> OFFEN = new HashMap<>();

    /** @param zug alle Anzeigen desselben Zuges, leer bei einer Anzeige in der Welt */
    public static void oeffnen(ServerPlayer spieler, UUID id, List<UUID> zug) {
        oeffnen(spieler, id, zug, Anzeige.STANDARD);
    }

    public static void oeffnen(ServerPlayer spieler, UUID id, List<UUID> zug, Anzeige standard) {
        OFFEN.put(spieler.getUUID(), new Bearbeitung(id, List.copyOf(zug)));
        PacketDistributor.sendToPlayer(spieler,
            new Pakete.AnzeigeOeffnen(AnzeigeSpeicher.von(spieler.server).hole(id, standard), zug.size()));
    }

    public static void speichern(ServerPlayer spieler, Anzeige anzeige, boolean ganzerZug) {
        Bearbeitung erlaubt = OFFEN.get(spieler.getUUID());
        if (erlaubt == null || spieler.isSpectator())
            return;
        List<UUID> ziele = ganzerZug && !erlaubt.zug().isEmpty() ? erlaubt.zug() : List.of(erlaubt.einzeln());
        AnzeigeSpeicher speicher = AnzeigeSpeicher.von(spieler.server);
        Anzeige sauber = anzeige.geprueft();
        for (UUID id : ziele) {
            speicher.setze(id, sauber);
            PacketDistributor.sendToAllPlayers(new Pakete.AnzeigeStand(id, sauber));
        }
    }

    /** Beim Betreten der Welt bekommt der Spieler alle Inhalte. */
    public static void alleSenden(ServerPlayer spieler) {
        AnzeigeSpeicher.von(spieler.server).alle().forEach((id, anzeige) ->
            PacketDistributor.sendToPlayer(spieler, new Pakete.AnzeigeStand(id, anzeige)));
    }

    public static void vergessen() {
        OFFEN.clear();
    }

    private AnzeigeServer() {}
}
