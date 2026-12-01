package de.pau.zuglichter.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import de.pau.zuglichter.Aktion;
import de.pau.zuglichter.Einstellungen;
import de.pau.zuglichter.KlangArt;
import de.pau.zuglichter.LichtPaket;
import de.pau.zuglichter.Pakete;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Eigenes Menue: Sounds des Zuges waehlen, anhoeren und Funktionen schalten. */
public class ZugMenue extends Screen {
    private static final int BREITE = 280;
    private static final int HOEHE = 238;
    private static final List<String> LAUTSTAERKEN = List.of("leise", "normal", "laut");

    private final Pakete.MenueDaten daten;
    private String hornTief;
    private String hornHoch;
    private String abfahrt;
    private String klingel;
    private boolean autoAbfahrt;
    private int lautstaerke;
    private int links;
    private int oben;
    private SoundInstance vorschau;

    public ZugMenue(Pakete.MenueDaten daten) {
        super(Component.translatable("menue.zuglichter.titel"));
        this.daten = daten;
        Einstellungen werte = daten.werte();
        hornTief = werte.hornTief();
        hornHoch = werte.hornHoch();
        abfahrt = werte.abfahrt();
        klingel = werte.klingel();
        autoAbfahrt = werte.autoAbfahrt();
        lautstaerke = werte.lautstaerke();
    }

    @Override
    protected void init() {
        links = (width - BREITE) / 2;
        oben = (height - HOEHE) / 2;

        soundZeile(0, KlangArt.HORN_TIEF, "menue.zuglichter.horn_tief", () -> hornTief, w -> hornTief = w);
        soundZeile(1, KlangArt.HORN_HOCH, "menue.zuglichter.horn_hoch", () -> hornHoch, w -> hornHoch = w);
        soundZeile(2, KlangArt.ABFAHRT, "menue.zuglichter.abfahrt", () -> abfahrt, w -> abfahrt = w);
        soundZeile(3, KlangArt.KLINGEL, "menue.zuglichter.klingel", () -> klingel, w -> klingel = w);

        addRenderableWidget(CycleButton.<Integer>builder(
                i -> Component.translatable("lautstaerke.zuglichter." + LAUTSTAERKEN.get(i)))
            .withValues(IntStream.range(0, LAUTSTAERKEN.size()).boxed().toList())
            .withInitialValue(lautstaerke)
            .create(links + 10, zeile(4), 128, 20, Component.translatable("menue.zuglichter.lautstaerke"),
                (knopf, wert) -> {
                    lautstaerke = wert;
                    senden();
                }));
        addRenderableWidget(CycleButton.onOffBuilder(autoAbfahrt).create(links + 142, zeile(4), 128, 20,
            Component.translatable("menue.zuglichter.auto"), (knopf, wert) -> {
                autoAbfahrt = wert;
                senden();
            }));

        funktion(0, 5, "menue.zuglichter.licht", Aktion.LICHT);
        funktion(1, 5, "menue.zuglichter.innen", Aktion.INNENLICHT);
        funktion(2, 5, "menue.zuglichter.warn", Aktion.WARNBLINKER);
        funktion(0, 6, "menue.zuglichter.gruss", Aktion.GRUSS);
        funktion(1, 6, "menue.zuglichter.signal", Aktion.ABFAHRT);
        funktion(2, 6, "menue.zuglichter.klingeln", Aktion.KLINGEL);

        addRenderableWidget(Button.builder(Component.translatable("menue.zuglichter.anzeigen"),
                k -> PacketDistributor.sendToServer(new LichtPaket(Aktion.ANZEIGEN.ordinal())))
            .bounds(links + 10, zeile(8), BREITE - 20, 20).build());

        knopf(0, 7, "menue.zuglichter.ordner", () -> {
            EigeneSounds.soundOrdner().toFile().mkdirs();
            Util.getPlatform().openFile(EigeneSounds.soundOrdner().toFile());
        });
        knopf(1, 7, "menue.zuglichter.neu_laden",
            () -> minecraft.reloadResourcePacks().thenRun(() -> minecraft.execute(() -> {
                if (minecraft.screen == this)
                    rebuildWidgets();
            })));
        knopf(2, 7, "menue.zuglichter.fertig", this::onClose);
    }

    private int zeile(int nummer) {
        return oben + 36 + nummer * 22;
    }

    private void soundZeile(int zeile, KlangArt art, String titel, Supplier<String> wert, Consumer<String> setzen) {
        List<String> auswahl = new ArrayList<>(art.eingebaut());
        auswahl.addAll(EigeneSounds.liste(art));
        // Vom Server gewaehlter Sound, den es auf diesem PC nicht gibt
        if (!auswahl.contains(wert.get()))
            auswahl.add(wert.get());
        addRenderableWidget(CycleButton.<String>builder(id -> name(art, id))
            .withValues(auswahl)
            .withInitialValue(wert.get())
            .create(links + 10, zeile(zeile), BREITE - 84, 20, Component.translatable(titel), (knopf, neu) -> {
                setzen.accept(neu);
                senden();
            }));
        addRenderableWidget(Button.builder(Component.translatable("menue.zuglichter.test"), k -> {
                stoppeVorschau();
                vorschau = SimpleSoundInstance.forUI(KlangWahl.finden(art, wert.get()), 1.0f, 0.8f);
                minecraft.getSoundManager().play(vorschau);
            })
            .bounds(links + BREITE - 70, zeile(zeile), 60, 20).build());
    }

    private static Component name(KlangArt art, String id) {
        if (id.startsWith(KlangArt.EIGEN)) {
            String kurz = id.substring(KlangArt.EIGEN.length());
            if (!KlangWahl.vorhanden(art, id))
                return Component.translatable("menue.zuglichter.fehlt", kurz);
            return Component.translatable(EigeneSounds.istStereo(art, id)
                ? "menue.zuglichter.eigen_stereo" : "menue.zuglichter.eigen", kurz);
        }
        String praefix = art.istHorn() ? "horn" : art.ordner();
        return Component.translatable(praefix + ".zuglichter." + id);
    }

    private void knopf(int spalte, int zeile, String titel, Runnable tat) {
        addRenderableWidget(Button.builder(Component.translatable(titel), k -> tat.run())
            .bounds(links + 10 + spalte * 88, zeile(zeile), 84, 20).build());
    }

    private void funktion(int spalte, int zeile, String titel, Aktion aktion) {
        knopf(spalte, zeile, titel,
            () -> PacketDistributor.sendToServer(new LichtPaket(aktion.ordinal())));
    }

    private void senden() {
        PacketDistributor.sendToServer(new Pakete.Speichern(daten.zug(),
            new Einstellungen(hornTief, hornHoch, abfahrt, klingel, autoAbfahrt, lautstaerke)));
    }

    private void stoppeVorschau() {
        if (vorschau != null)
            minecraft.getSoundManager().stop(vorschau);
        vorschau = null;
    }

    @Override
    public void onClose() {
        stoppeVorschau();
        super.onClose();
    }

    @Override
    public void renderBackground(GuiGraphics grafik, int mausX, int mausY, float anteil) {
        super.renderBackground(grafik, mausX, mausY, anteil);
        // Rahmen mit Verlauf von Cyan nach Violett
        grafik.fillGradient(links - 2, oben - 2, links + BREITE + 2, oben + HOEHE + 2, 0xFF22D3EE, 0xFFA855F7);
        grafik.fill(links, oben, links + BREITE, oben + HOEHE, 0xF0101420);
        grafik.fillGradient(links, oben + 30, links + BREITE, oben + 32, 0xFF22D3EE, 0xFFA855F7);
    }

    @Override
    public void render(GuiGraphics grafik, int mausX, int mausY, float anteil) {
        super.render(grafik, mausX, mausY, anteil);
        grafik.drawCenteredString(font, title, links + BREITE / 2, oben + 7, 0x22D3EE);
        grafik.drawCenteredString(font, daten.name(), links + BREITE / 2, oben + 19, 0xC4B5FD);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
