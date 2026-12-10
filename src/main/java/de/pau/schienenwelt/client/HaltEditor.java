package de.pau.schienenwelt.client;

import de.pau.schienenwelt.Netz;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Namenseingabe fuer ein Bahnhofsschild. */
public class HaltEditor extends Screen {
    private final BlockPos pos;
    private String name;
    private EditBox feld;

    public HaltEditor(BlockPos pos, String name) {
        super(Component.translatable("schienenwelt.halt.titel"));
        this.pos = pos;
        this.name = name;
    }

    @Override
    protected void init() {
        int x = width / 2 - 110, y = height / 2 - 20;
        feld = new EditBox(font, x, y, 220, 20, Component.translatable("schienenwelt.halt.titel"));
        feld.setMaxLength(40);
        feld.setValue(name);
        feld.setResponder(w -> name = w);
        addRenderableWidget(feld);
        addRenderableWidget(Button.builder(Component.translatable("schienenwelt.menue.fertig"), b -> fertig())
            .bounds(x + 60, y + 28, 100, 20).build());
        setInitialFocus(feld);
    }

    private void fertig() {
        PacketDistributor.sendToServer(new Netz.HaltName(pos, name));
        onClose();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 257 || key == 335) {
            fertig();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawCenteredString(font, title, width / 2, height / 2 - 44, 0xFF22D3EE);
        g.drawCenteredString(font, Component.translatable("schienenwelt.halt.hinweis"), width / 2, height / 2 - 32, 0xFF9CA3AF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
