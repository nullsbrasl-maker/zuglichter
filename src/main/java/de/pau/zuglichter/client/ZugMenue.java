package de.pau.zuglichter.client;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.stream.IntStream;

import de.pau.zuglichter.Aktion;
import de.pau.zuglichter.Einstellungen;
import de.pau.zuglichter.LichtPaket;
import de.pau.zuglichter.Pakete;
import de.pau.zuglichter.ZugSounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Eigenes Menue: Sounds des Zuges waehlen, anhoeren und Funktionen schalten. */
public class ZugMenue extends Screen {
    private static final int BREITE = 280;
    private static final int HOEHE = 214;

    private final Pakete.MenueDaten daten;
    private int hornTief;
    private int hornHoch;
    private int abfahrt;
    private boolean autoAbfahrt;
    private int lautstaerke;
    private int links;
    private int oben;

    public ZugMenue(Pakete.MenueDaten daten) {
        super(Component.translatable("menue.zuglichter.titel"));
        this.daten = daten;
        Einstellungen werte = daten.werte();
        hornTief = werte.hornTief();
        hornHoch = werte.hornHoch();
        abfahrt = werte.abfahrt();
        autoAbfahrt = werte.autoAbfahrt();
        lautstaerke = werte.lautstaerke();
    }

    @Override
    protected void init() {
        links = (width - BREITE) / 2;
        oben = (height - HOEHE) / 2;

        auswahl(0, "menue.zuglichter.horn_tief", "horn.zuglichter.", ZugSounds.HOERNER, hornTief,
            wert -> hornTief = wert);
        probe(0, () -> ZugSounds.horn(hornTief, false));
        auswahl(1, "menue.zuglichter.horn_hoch", "horn.zuglichter.", ZugSounds.HOERNER, hornHoch,
            wert -> hornHoch = wert);
        probe(1, () -> ZugSounds.horn(hornHoch, true));
        auswahl(2, "menue.zuglichter.abfahrt", "abfahrt.zuglichter.", ZugSounds.ABFAHRTEN, abfahrt,
            wert -> abfahrt = wert);
        probe(2, () -> ZugSounds.abfahrt(abfahrt));
        auswahl(3, "menue.zuglichter.lautstaerke", "lautstaerke.zuglichter.", List.of("leise", "normal", "laut"),
            lautstaerke, wert -> lautstaerke = wert);

        addRenderableWidget(CycleButton.onOffBuilder(autoAbfahrt).create(links + 10, zeile(4), BREITE - 20, 20,
            Component.translatable("menue.zuglichter.auto"), (knopf, wert) -> {
                autoAbfahrt = wert;
                senden();
            }));

        funktion(0, 5, "menue.zuglichter.licht", Aktion.LICHT);
        funktion(1, 5, "menue.zuglichter.innen", Aktion.INNENLICHT);
        funktion(2, 5, "menue.zuglichter.warn", Aktion.WARNBLINKER);
        funktion(0, 6, "menue.zuglichter.gruss", Aktion.GRUSS);
        funktion(1, 6, "menue.zuglichter.signal", Aktion.ABFAHRT);
        addRenderableWidget(Button.builder(Component.translatable("menue.zuglichter.fertig"), k -> onClose())
            .bounds(links + 10 + 2 * 88, zeile(6), 84, 20).build());
    }

    private int zeile(int nummer) {
        return oben + 38 + nummer * 24;
    }

    private void auswahl(int zeile, String titel, String praefix, List<String> namen, int start, IntConsumer ziel) {
        int breite = zeile == 3 ? BREITE - 20 : BREITE - 84;
        addRenderableWidget(CycleButton.<Integer>builder(i -> Component.translatable(praefix + namen.get(i)))
            .withValues(IntStream.range(0, namen.size()).boxed().toList())
            .withInitialValue(start)
            .create(links + 10, zeile(zeile), breite, 20, Component.translatable(titel), (knopf, wert) -> {
                ziel.accept(wert);
                senden();
            }));
    }

    private void probe(int zeile, java.util.function.Supplier<SoundEvent> sound) {
        addRenderableWidget(Button.builder(Component.translatable("menue.zuglichter.test"),
                k -> minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound.get(), 1.0f, 0.8f)))
            .bounds(links + BREITE - 70, zeile(zeile), 60, 20).build());
    }

    private void funktion(int spalte, int zeile, String titel, Aktion aktion) {
        addRenderableWidget(Button.builder(Component.translatable(titel),
                k -> PacketDistributor.sendToServer(new LichtPaket(aktion.ordinal())))
            .bounds(links + 10 + spalte * 88, zeile(zeile), 84, 20).build());
    }

    private void senden() {
        PacketDistributor.sendToServer(new Pakete.Speichern(daten.zug(),
            new Einstellungen(hornTief, hornHoch, abfahrt, autoAbfahrt, lautstaerke)));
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
