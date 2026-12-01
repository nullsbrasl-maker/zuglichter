package de.pau.zuglichter.client;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import org.slf4j.Logger;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;

import de.pau.zuglichter.KlangArt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Macht aus den OGG-Dateien im Ordner config/zuglichter/sounds ein Ressourcenpaket.
 * Der Ordner wird bei jedem Neuladen der Ressourcen neu gelesen.
 */
public final class EigeneSounds {
    private static final Logger LOG = LogUtils.getLogger();
    /** Ab dieser Groesse wird der Sound gestreamt statt komplett geladen. */
    private static final long STREAM_AB = 300_000;

    private static final Map<KlangArt, List<String>> GEFUNDEN = new EnumMap<>(KlangArt.class);
    private static final List<String> STEREO = new ArrayList<>();
    private static int abgelehnt;

    public static Path soundOrdner() {
        return FMLPaths.CONFIGDIR.get().resolve("zuglichter").resolve("sounds");
    }

    private static Path paketOrdner() {
        return FMLPaths.CONFIGDIR.get().resolve("zuglichter").resolve("pack_automatisch");
    }

    /** Namen der eigenen Sounds einer Sorte, jeweils mit Vorsilbe. */
    public static synchronized List<String> liste(KlangArt art) {
        return GEFUNDEN.getOrDefault(art, List.of()).stream().map(n -> KlangArt.EIGEN + n).toList();
    }

    public static synchronized boolean istStereo(KlangArt art, String id) {
        return STEREO.contains(art.ordner() + "/" + id.substring(KlangArt.EIGEN.length()));
    }

    public static synchronized int abgelehnt() {
        return abgelehnt;
    }

    static void paketAnmelden(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES)
            return;
        event.addRepositorySource(abnehmer -> {
            try {
                einlesen();
            } catch (IOException fehler) {
                LOG.error("Zuglichter: Eigene Sounds konnten nicht geladen werden", fehler);
                return;
            }
            Pack paket = Pack.readMetaAndCreate(
                new PackLocationInfo("zuglichter_eigene_sounds",
                    Component.literal("Zuglichter: Eigene Sounds"), PackSource.BUILT_IN, Optional.empty()),
                new PathPackResources.PathResourcesSupplier(paketOrdner()),
                PackType.CLIENT_RESOURCES,
                new PackSelectionConfig(true, Pack.Position.TOP, false));
            if (paket != null)
                abnehmer.accept(paket);
        });
    }

    private static synchronized void einlesen() throws IOException {
        Path quelle = soundOrdner();
        for (KlangArt art : KlangArt.values())
            Files.createDirectories(quelle.resolve(art.ordner()));
        Path hilfe = quelle.resolve("LIES_MICH.txt");
        Files.writeString(hilfe, """
            Eigene Sounds fuer Create: Zuglichter

            1. Lege .ogg-Dateien (OGG Vorbis) in den passenden Ordner:
               horn_tief, horn_hoch, abfahrt, klingel
            2. Im Spiel: Taste U -> "Sounds neu laden"
            3. Im Zug-Menue den Sound auswaehlen.

            - Am besten MONO. Stereo ist ueberall gleich laut, egal wie weit der Zug weg ist.
            - MP3 oder WAV gehen nicht. Umwandeln z. B. mit Audacity (Export als OGG Vorbis).
              Nur die Endung umzubenennen reicht nicht.
            - Horn-Sounds laufen in Schleife, solange die Taste gehalten wird.
            - Mehrspieler: Alle, die den Sound hoeren sollen, brauchen dieselbe Datei mit
              demselben Namen. Sonst hoeren sie den eingebauten Standard.
            """, StandardCharsets.UTF_8);

        Path paket = paketOrdner();
        loeschen(paket);
        Path assets = paket.resolve("assets").resolve(KlangArt.RAUM);
        Files.createDirectories(assets.resolve("sounds"));
        Files.writeString(paket.resolve("pack.mcmeta"),
            "{\"pack\":{\"pack_format\":34,\"description\":\"Eigene Zug-Sounds\"}}");

        GEFUNDEN.clear();
        STEREO.clear();
        abgelehnt = 0;
        JsonObject verzeichnis = new JsonObject();
        for (KlangArt art : KlangArt.values()) {
            List<String> namen = new ArrayList<>();
            List<Path> dateien;
            try (Stream<Path> inhalt = Files.list(quelle.resolve(art.ordner()))) {
                dateien = inhalt.filter(Files::isRegularFile).sorted().toList();
            }
            for (Path datei : dateien) {
                String dateiname = datei.getFileName().toString();
                int kanaele = dateiname.toLowerCase(Locale.ROOT).endsWith(".ogg") ? kanaele(datei) : 0;
                if (kanaele == 0) {
                    abgelehnt++;
                    LOG.warn("Zuglichter: {} ist keine OGG-Vorbis-Datei und wird uebersprungen", datei);
                    continue;
                }
                String name = sichererName(dateiname.substring(0, dateiname.length() - 4), namen);
                Path ziel = assets.resolve("sounds").resolve(art.ordner()).resolve(name + ".ogg");
                Files.createDirectories(ziel.getParent());
                Files.copy(datei, ziel, StandardCopyOption.REPLACE_EXISTING);
                namen.add(name);
                if (kanaele > 1)
                    STEREO.add(art.ordner() + "/" + name);

                JsonObject sound = new JsonObject();
                sound.addProperty("name", KlangArt.RAUM + ":" + art.ordner() + "/" + name);
                sound.addProperty("stream", Files.size(datei) > STREAM_AB);
                JsonArray sounds = new JsonArray();
                sounds.add(sound);
                JsonObject eintrag = new JsonObject();
                eintrag.add("sounds", sounds);
                verzeichnis.add(art.ordner() + "/" + name, eintrag);
            }
            GEFUNDEN.put(art, namen);
        }
        Files.writeString(assets.resolve("sounds.json"), verzeichnis.toString(), StandardCharsets.UTF_8);
    }

    /** Minecraft erlaubt in Dateinamen nur Kleinbuchstaben, Ziffern und Unterstrich. */
    private static String sichererName(String roh, List<String> vergeben) {
        String name = roh.toLowerCase(Locale.ROOT)
            .replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")
            .replaceAll("[^a-z0-9_]", "_");
        if (name.isEmpty())
            name = "sound";
        if (name.length() > 40)
            name = name.substring(0, 40);
        String ergebnis = name;
        for (int i = 2; vergeben.contains(ergebnis); i++)
            ergebnis = name + "_" + i;
        return ergebnis;
    }

    /** Anzahl der Kanaele laut Vorbis-Kopf, 0 wenn es keine Vorbis-Datei ist. */
    private static int kanaele(Path datei) throws IOException {
        byte[] anfang;
        try (InputStream ein = Files.newInputStream(datei)) {
            anfang = ein.readNBytes(256);
        }
        String text = new String(anfang, StandardCharsets.ISO_8859_1);
        int kopf = text.indexOf("\u0001vorbis");
        // Aufbau: Kennung (7 Bytes), Version (4 Bytes), Kanaele (1 Byte)
        if (!text.startsWith("OggS") || kopf < 0 || kopf + 11 >= anfang.length)
            return 0;
        return anfang[kopf + 11] & 0xFF;
    }

    /** Leert nur den von der Mod selbst erzeugten Paketordner. */
    private static void loeschen(Path ordner) throws IOException {
        if (!Files.exists(ordner))
            return;
        Files.walkFileTree(ordner, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path datei, BasicFileAttributes attribute) throws IOException {
                Files.delete(datei);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path verzeichnis, IOException fehler) throws IOException {
                Files.delete(verzeichnis);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private EigeneSounds() {}
}
