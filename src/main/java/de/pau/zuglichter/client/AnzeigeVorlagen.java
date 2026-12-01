package de.pau.zuglichter.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;

import de.pau.zuglichter.anzeige.Anzeige;
import net.neoforged.fml.loading.FMLPaths;

/** Gespeicherte Anzeigen, die man in jeder Welt wieder laden kann. */
final class AnzeigeVorlagen {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int MAXIMUM = 40;

    private static Path datei() {
        return FMLPaths.CONFIGDIR.get().resolve("zuglichter").resolve("anzeige_vorlagen.json");
    }

    static List<Anzeige> laden() {
        List<Anzeige> ergebnis = new ArrayList<>();
        if (!Files.exists(datei()))
            return ergebnis;
        try {
            List<Anzeige> gelesen = GSON.fromJson(Files.readString(datei(), StandardCharsets.UTF_8),
                new TypeToken<List<Anzeige>>() {}.getType());
            if (gelesen != null)
                gelesen.forEach(a -> ergebnis.add(a.geprueft()));
        } catch (IOException | RuntimeException fehler) {
            LOG.warn("Zuglichter: Vorlagen konnten nicht gelesen werden", fehler);
        }
        return ergebnis;
    }

    /** Gleiche Linie mit gleichem Ziel wird ersetzt. */
    static boolean speichern(Anzeige neu) {
        List<Anzeige> alle = laden();
        alle.removeIf(a -> a.linie().equals(neu.linie()) && a.ziel().equals(neu.ziel()));
        alle.add(0, neu);
        return schreiben(alle.subList(0, Math.min(alle.size(), MAXIMUM)));
    }

    static boolean loeschen(Anzeige weg) {
        List<Anzeige> alle = laden();
        alle.remove(weg);
        return schreiben(alle);
    }

    private static boolean schreiben(List<Anzeige> alle) {
        try {
            Files.createDirectories(datei().getParent());
            Files.writeString(datei(), GSON.toJson(alle), StandardCharsets.UTF_8);
            return true;
        } catch (IOException fehler) {
            LOG.warn("Zuglichter: Vorlagen konnten nicht gespeichert werden", fehler);
            return false;
        }
    }

    private AnzeigeVorlagen() {}
}
