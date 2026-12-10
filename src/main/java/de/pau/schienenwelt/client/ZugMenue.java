package de.pau.schienenwelt.client;

import de.pau.schienenwelt.Netz;
import de.pau.schienenwelt.zug.Zug;
import de.pau.schienenwelt.zug.ZugTyp;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Zug-Menue: Linie, Ziel, Lackierung und Sicherheitssysteme. */
public class ZugMenue extends Screen {
    private static final int BREITE = 260;
    private static final int HOEHE = 196;
    private static final String[] SCHNELLZIELE = {
        "Leipzig Hbf", "Dresden Hbf", "Halle (Saale) Hbf", "Berlin Hbf", "München Hbf", "Hamburg Hbf",
        "Gohlis-Nord", "Nicht einsteigen", "Sonderfahrt", "Betriebsfahrt"};

    private final Zug zug;
    private String linie;
    private String ziel;
    private int lack;
    private boolean sifa, pzb, ansagen;
    private int schnell = -1;
    private EditBox zielFeld;
    private int links, oben;

    public ZugMenue(Zug zug) {
        super(Component.translatable("schienenwelt.menue.titel"));
        this.zug = zug;
        this.linie = zug.linie();
        this.ziel = zug.ziel();
        this.lack = zug.lackNummer();
        this.sifa = zug.hat(Zug.B_SIFA);
        this.pzb = zug.hat(Zug.B_PZB);
        this.ansagen = zug.hat(Zug.B_ANSAGEN);
    }

    private int zeile(int n) {
        return oben + 34 + n * 26;
    }

    @Override
    protected void init() {
        links = (width - BREITE) / 2;
        oben = (height - HOEHE) / 2;
        ZugTyp typ = zug.typ();
        EditBox linieFeld = new EditBox(font, links + 10, zeile(0), 70, 18, Component.translatable("schienenwelt.menue.linie"));
        linieFeld.setMaxLength(12);
        linieFeld.setValue(linie);
        linieFeld.setResponder(w -> linie = w);
        addRenderableWidget(linieFeld);
        zielFeld = new EditBox(font, links + 86, zeile(0), 164, 18, Component.translatable("schienenwelt.menue.ziel"));
        zielFeld.setMaxLength(32);
        zielFeld.setValue(ziel);
        zielFeld.setResponder(w -> ziel = w);
        addRenderableWidget(zielFeld);
        addRenderableWidget(Button.builder(Component.translatable("schienenwelt.menue.schnellziel"), b -> {
            schnell = (schnell + 1) % SCHNELLZIELE.length;
            ziel = SCHNELLZIELE[schnell];
            zielFeld.setValue(ziel);
        }).bounds(links + 10, zeile(1), 118, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("schienenwelt.menue.lack", typ.lack(lack).name()), b -> {
            lack = (lack + 1) % typ.lacke.size();
            b.setMessage(Component.translatable("schienenwelt.menue.lack", typ.lack(lack).name()));
        }).bounds(links + 132, zeile(1), 118, 20).build());
        addRenderableWidget(CycleButton.onOffBuilder(sifa).create(links + 10, zeile(2), 118, 20,
            Component.literal("Sifa"), (b, w) -> sifa = w));
        addRenderableWidget(CycleButton.onOffBuilder(pzb).create(links + 132, zeile(2), 118, 20,
            Component.translatable("schienenwelt.menue.lzb"), (b, w) -> pzb = w));
        addRenderableWidget(CycleButton.onOffBuilder(ansagen).create(links + 10, zeile(3), 118, 20,
            Component.translatable("schienenwelt.menue.ansagen"), (b, w) -> ansagen = w));
        addRenderableWidget(Button.builder(Component.translatable("schienenwelt.menue.fertig"), b -> onClose())
            .bounds(links + 132, zeile(3), 118, 20).build());
        setInitialFocus(zielFeld);
    }

    @Override
    public void onClose() {
        PacketDistributor.sendToServer(new Netz.Einstellen(zug.getId(), linie, ziel, lack, sifa, pzb, ansagen));
        super.onClose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.fill(links - 4, oben - 4, links + BREITE + 4, oben + 28, 0xC00B0F17);
        g.fill(links - 4, oben + 27, links + BREITE + 4, oben + 28, 0xFF22D3EE);
        g.drawString(font, title, links + 6, oben + 2, 0xFF22D3EE, false);
        g.drawString(font, zug.typ().anzeigename + " · " + zug.wagenzahl() + " " +
            Component.translatable("schienenwelt.menue.wagen").getString(), links + 6, oben + 14, 0xFFA855F7, false);
        g.drawString(font, Component.translatable("schienenwelt.menue.hinweis").getString(), links + 6,
            zeile(4) + 4, 0xFF9CA3AF, false);
        // Vorschau der Zielanzeige
        String vorschau = linie + "  " + ziel;
        int vb = Math.min(BREITE, font.width(vorschau) + 16);
        int vx = links + (BREITE - vb) / 2, vy = zeile(4) + 18;
        g.fill(vx, vy, vx + vb, vy + 14, 0xFF0A0B0C);
        g.drawCenteredString(font, font.plainSubstrByWidth(vorschau, vb - 6), links + BREITE / 2, vy + 3, 0xFFFFA21E);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
