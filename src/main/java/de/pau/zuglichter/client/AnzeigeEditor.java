package de.pau.zuglichter.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.stream.IntStream;

import de.pau.zuglichter.Pakete;
import de.pau.zuglichter.anzeige.Anzeige;
import de.pau.zuglichter.anzeige.AnzeigeLayout;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Editor des Anzeigen-Werkzeugs mit Live-Vorschau. */
public class AnzeigeEditor extends Screen {
    private static final int BREITE = 300;
    private static final int HOEHE = 232;
    private static final int[] FARBEN = {
        0x1230C8, 0x0A8FE0, 0xD81E1E, 0x118A3A, 0xE8C000, 0xF07000, 0x7A2FB8, 0xD0208A,
        0x6B4423, 0x555B66, 0x000000, 0xFFFFFF, 0xFFA838};
    private static final String[] FARBNAMEN = {
        "blau", "hellblau", "rot", "gruen", "gelb", "orange", "violett", "pink",
        "braun", "grau", "schwarz", "weiss", "led"};
    private static final String[] SCHNELLTEXTE = {
        "Dienstfahrt", "Nicht einsteigen", "Sonderfahrt", "Leerfahrt", "Ersatzverkehr", "Fahrschule"};

    private final int anzahlImZug;
    private String linie;
    private String ziel;
    private String zusatz;
    private int linienFarbe;
    private int nummerFarbe;
    private int zielFarbe;
    private int breite;
    private int effekt;
    private boolean ganzerZug;
    private int vorlage = -1;
    private int schnelltext = -1;
    private List<Anzeige> vorlagen = new ArrayList<>();
    private Component hinweis = Component.empty();
    private int links;
    private int oben;

    public AnzeigeEditor(Anzeige start, int anzahlImZug) {
        super(Component.translatable("editor.zuglichter.titel"));
        this.anzahlImZug = anzahlImZug;
        this.ganzerZug = anzahlImZug > 1;
        uebernehmen(start);
    }

    private void uebernehmen(Anzeige a) {
        linie = a.linie();
        ziel = a.ziel();
        zusatz = a.zusatz();
        linienFarbe = a.linienFarbe();
        nummerFarbe = a.nummerFarbe();
        zielFarbe = a.zielFarbe();
        breite = a.breite();
        effekt = a.effekt();
    }

    private Anzeige aktuell() {
        return new Anzeige(linie, ziel, zusatz, linienFarbe, nummerFarbe, zielFarbe, breite, effekt).geprueft();
    }

    @Override
    protected void init() {
        links = (width - BREITE) / 2;
        oben = (height - HOEHE) / 2;
        vorlagen = AnzeigeVorlagen.laden();

        feld(10, 0, 62, 12, linie, "editor.zuglichter.linie", w -> linie = w);
        feld(76, 0, 214, 48, ziel, "editor.zuglichter.ziel", w -> ziel = w);
        feld(10, 1, 210, 48, zusatz, "editor.zuglichter.zusatz", w -> zusatz = w);
        // Eigene Farbe hinter der Nummer als Hex-Wert, z. B. 1230C8
        EditBox hex = new EditBox(font, links + 224, zeile(1), 66, 18, Component.translatable("editor.zuglichter.hex"));
        hex.setMaxLength(7);
        hex.setValue(String.format(Locale.ROOT, "#%06X", linienFarbe));
        hex.setResponder(w -> {
            String roh = w.startsWith("#") ? w.substring(1) : w;
            if (roh.matches("[0-9a-fA-F]{6}"))
                linienFarbe = Integer.parseInt(roh, 16);
        });
        addRenderableWidget(hex);

        farbe(10, 2, 138, "editor.zuglichter.kasten", linienFarbe, w -> {
            linienFarbe = w;
            rebuildWidgets();
        });
        farbe(152, 2, 138, "editor.zuglichter.nummer", nummerFarbe, w -> nummerFarbe = w);
        farbe(10, 3, 138, "editor.zuglichter.schrift", zielFarbe, w -> zielFarbe = w);

        addRenderableWidget(CycleButton.<Integer>builder(w -> Component.literal(String.valueOf(w)))
            .withValues(IntStream.rangeClosed(1, Anzeige.MAX_BREITE).boxed().toList())
            .withInitialValue(breite)
            .create(links + 152, zeile(3), 138, 20, Component.translatable("editor.zuglichter.breite"),
                (k, w) -> breite = w));
        addRenderableWidget(CycleButton.<Integer>builder(w -> Component.translatable("editor.zuglichter.effekt." + w))
            .withValues(List.of(Anzeige.NORMAL, Anzeige.BLINKEN, Anzeige.WECHSEL))
            .withInitialValue(effekt)
            .create(links + 10, zeile(4), 138, 20, Component.translatable("editor.zuglichter.effekt"),
                (k, w) -> effekt = w));
        knopf(152, 4, 138, Component.translatable("editor.zuglichter.schnelltext"), () -> {
            schnelltext = (schnelltext + 1) % SCHNELLTEXTE.length;
            linie = "";
            zusatz = "";
            ziel = SCHNELLTEXTE[schnelltext];
            rebuildWidgets();
        });

        Button laden = knopf(10, 5, 138, Component.translatable("editor.zuglichter.laden", vorlagen.size()), () -> {
            vorlage = (vorlage + 1) % vorlagen.size();
            uebernehmen(vorlagen.get(vorlage));
            rebuildWidgets();
        });
        laden.active = !vorlagen.isEmpty();
        knopf(152, 5, 90, Component.translatable("editor.zuglichter.merken"), () -> {
            hinweis = Component.translatable(AnzeigeVorlagen.speichern(aktuell())
                ? "editor.zuglichter.gemerkt" : "editor.zuglichter.fehler");
            vorlage = 0;
            rebuildWidgets();
        });
        Button weg = knopf(244, 5, 46, Component.translatable("editor.zuglichter.weg"), () -> {
            AnzeigeVorlagen.loeschen(vorlagen.get(vorlage));
            vorlage = -1;
            rebuildWidgets();
        });
        weg.active = vorlage >= 0 && vorlage < vorlagen.size();

        CycleButton<Boolean> zugKnopf = CycleButton.onOffBuilder(ganzerZug).create(links + 10, zeile(6), 138, 20,
            Component.translatable("editor.zuglichter.ganzer_zug", anzahlImZug), (k, w) -> ganzerZug = w);
        zugKnopf.active = anzahlImZug > 1;
        addRenderableWidget(zugKnopf);
        knopf(152, 6, 68, Component.translatable("editor.zuglichter.speichern"), () -> {
            PacketDistributor.sendToServer(new Pakete.AnzeigeSpeichern(aktuell(), ganzerZug));
            onClose();
        });
        knopf(222, 6, 68, Component.translatable("editor.zuglichter.abbrechen"), this::onClose);
    }

    private int zeile(int nummer) {
        return oben + 62 + nummer * 23;
    }

    private void feld(int x, int zeile, int weite, int maximum, String wert, String titel,
                      java.util.function.Consumer<String> setzen) {
        EditBox feld = new EditBox(font, links + x, zeile(zeile), weite, 18, Component.translatable(titel));
        feld.setMaxLength(maximum);
        feld.setHint(Component.translatable(titel));
        feld.setValue(wert);
        feld.setResponder(setzen);
        addRenderableWidget(feld);
    }

    private Button knopf(int x, int zeile, int weite, Component titel, Runnable tat) {
        return addRenderableWidget(Button.builder(titel, k -> tat.run())
            .bounds(links + x, zeile(zeile), weite, 20).build());
    }

    private void farbe(int x, int zeile, int weite, String titel, int start, IntConsumer setzen) {
        List<Integer> werte = new ArrayList<>(Arrays.stream(FARBEN).boxed().toList());
        if (!werte.contains(start))
            werte.add(start);
        addRenderableWidget(CycleButton.<Integer>builder(AnzeigeEditor::farbName)
            .withValues(werte)
            .withInitialValue(start)
            .create(links + x, zeile(zeile), weite, 20, Component.translatable(titel),
                (k, w) -> setzen.accept(w)));
    }

    private static Component farbName(int farbe) {
        for (int i = 0; i < FARBEN.length; i++)
            if (FARBEN[i] == farbe)
                return Component.translatable("farbe.zuglichter." + FARBNAMEN[i]);
        return Component.translatable("farbe.zuglichter.eigene");
    }

    @Override
    public void renderBackground(GuiGraphics grafik, int mausX, int mausY, float anteil) {
        super.renderBackground(grafik, mausX, mausY, anteil);
        grafik.fillGradient(links - 2, oben - 2, links + BREITE + 2, oben + HOEHE + 2, 0xFF22D3EE, 0xFFA855F7);
        grafik.fill(links, oben, links + BREITE, oben + HOEHE, 0xF0101420);
    }

    @Override
    public void render(GuiGraphics grafik, int mausX, int mausY, float anteil) {
        super.render(grafik, mausX, mausY, anteil);
        grafik.drawCenteredString(font, title, links + BREITE / 2, oben + 5, 0x22D3EE);
        grafik.drawCenteredString(font, hinweis, links + BREITE / 2, oben + 53, 0xC4B5FD);
        vorschau(grafik);
    }

    private void vorschau(GuiGraphics grafik) {
        Anzeige a = aktuell();
        // So gross wie moeglich, aber hoechstens 36 Pixel hoch
        float skala = Math.min(3f, (BREITE - 20f) / (a.breite() * AnzeigeLayout.JE_BLOCK));
        float x = links + (BREITE - a.breite() * AnzeigeLayout.JE_BLOCK * skala) / 2f;
        long zeit = minecraft.level == null ? 0 : minecraft.level.getGameTime();
        grafik.pose().pushPose();
        grafik.pose().translate(x, oben + 16, 0);
        grafik.pose().scale(skala, skala, 1);
        AnzeigeLayout.zeichnen(a, zeit, font::width, font::plainSubstrByWidth, new AnzeigeLayout.Maler() {
            @Override
            public void flaeche(float x0, float y0, float x1, float y1, int argb, int ebene) {
                grafik.fill((int) x0, (int) y0, (int) x1, (int) y1, argb);
            }

            @Override
            public void text(String text, float tx, float ty, float breiteSkala, float hoeheSkala, int argb) {
                grafik.pose().pushPose();
                grafik.pose().translate(tx, ty, 0);
                grafik.pose().scale(breiteSkala, hoeheSkala, 1);
                grafik.drawString(font, text, 0, 0, argb, false);
                grafik.pose().popPose();
            }
        });
        grafik.pose().popPose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
