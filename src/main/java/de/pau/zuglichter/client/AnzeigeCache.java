package de.pau.zuglichter.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import de.pau.zuglichter.anzeige.Anzeige;

/** Anzeige-Inhalte, die der Server geschickt hat. */
public final class AnzeigeCache {
    private static final Map<UUID, Anzeige> INHALTE = new HashMap<>();

    static void setze(UUID id, Anzeige anzeige) {
        INHALTE.put(id, anzeige);
    }

    static Anzeige hole(UUID id) {
        return id == null ? Anzeige.STANDARD : INHALTE.getOrDefault(id, Anzeige.STANDARD);
    }

    static Anzeige hole(UUID id, Anzeige standard) {
        return id == null ? standard : INHALTE.getOrDefault(id, standard);
    }

    static void leeren() {
        INHALTE.clear();
    }

    private AnzeigeCache() {}
}
