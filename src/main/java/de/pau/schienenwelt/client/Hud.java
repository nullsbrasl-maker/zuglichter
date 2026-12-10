package de.pau.schienenwelt.client;

import de.pau.schienenwelt.zug.Sitzplan;
import de.pau.schienenwelt.zug.Zug;
import de.pau.schienenwelt.zug.ZugTyp;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/** Fuehrerstandsanzeige (Tacho, Hebel, Zugbeeinflussung) und Fahrgastinfo. */
public final class Hud {
    private static final int CYAN = 0xFF22D3EE;
    private static final int LILA = 0xFFA855F7;
    private static final int GRUEN = 0xFF34D399;
    private static final int GELB = 0xFFFBBF24;
    private static final int ROT = 0xFFF43F5E;
    private static final int GRAU = 0xFF6B7280;
    private static final int WEISS = 0xFFF3F4F6;

    private static String ansageTitel = "";
    private static String ansageUnter = "";
    private static int ansageZeit;
    private static int blink;

    static void ansage(String titel, String unter) {
        ansageTitel = titel;
        ansageUnter = unter;
        ansageZeit = 120;
    }

    static void tick() {
        if (ansageZeit > 0)
            ansageZeit--;
        blink++;
    }

    static void zeichnen(GuiGraphics g, DeltaTracker zeit) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !(mc.player.getVehicle() instanceof Zug zug))
            return;
        int sitz = zug.sitzVon(mc.player);
        boolean fahrer = sitz == Sitzplan.KABINE_VORN || sitz == Sitzplan.KABINE_HINTEN;
        if (fahrer)
            fuehrerstand(g, mc.font, zug);
        else
            fahrgast(g, mc.font, zug);
        if (ansageZeit > 0)
            ansageZeichnen(g, mc.font);
    }

    private static void kasten(GuiGraphics g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, 0xD00B0F17);
        g.fill(x0, y0, x1, y0 + 1, CYAN);
        g.fill(x0, y1 - 1, x1, y1, LILA);
    }

    private static void fuehrerstand(GuiGraphics g, Font f, Zug zug) {
        int bw = g.guiWidth(), bh = g.guiHeight();
        int w = 210, h = 128;
        int x = bw - w - 6, y = bh - h - 6;
        kasten(g, x, y, x + w, y + h);
        ZugTyp typ = zug.typ();
        CompoundTag info = zug.info();
        float kmh = zug.kmh();
        int limit = info.getInt("lim");
        float erlaubt = info.contains("erl") ? info.getFloat("erl") : (float) typ.vmaxKmh;
        boolean afb = zug.hat(Zug.B_AFB);

        g.drawString(f, typ.anzeigename, x + 6, y + 4, CYAN, false);
        String lz = zug.linie() + " → " + zug.ziel();
        g.drawString(f, f.plainSubstrByWidth(lz, w - 12), x + 6, y + 14, GRAU, false);

        // Grosse Geschwindigkeit
        String zahl = String.valueOf(Math.round(kmh));
        g.pose().pushPose();
        g.pose().translate(x + 8, y + 27, 0);
        g.pose().scale(2.6f, 2.6f, 1);
        g.drawString(f, zahl, 0, 0, kmh > erlaubt + 3 ? ROT : WEISS, false);
        g.pose().popPose();
        g.drawString(f, "km/h", x + 10 + (int) (f.width(zahl) * 2.6f), y + 40, GRAU, false);

        // Tachoband
        int bx = x + 6, by = y + 54, bbreite = w - 12;
        double vmax = typ.vmaxKmh * 1.05;
        g.fill(bx, by, bx + bbreite, by + 6, 0xFF1F2937);
        int fuell = (int) (bbreite * Math.min(1, kmh / vmax));
        g.fill(bx, by, bx + fuell, by + 6, kmh > erlaubt + 3 ? ROT : CYAN);
        if (limit > 0)
            marke(g, bx + (int) (bbreite * Math.min(1, limit / vmax)), by, ROT);
        marke(g, bx + (int) (bbreite * Math.min(1, erlaubt / vmax)), by, GELB);
        if (afb)
            marke(g, bx + (int) (bbreite * Math.min(1, zug.afbZielKmh() / vmax)), by, LILA);

        // Fahrhebel
        float hebel = zug.hebelStellung();
        int hx = x + 6, hy = y + 66, hb = w - 12, mitte = hx + hb / 2;
        g.fill(hx, hy, hx + hb, hy + 5, 0xFF1F2937);
        if (hebel > 0)
            g.fill(mitte, hy, mitte + (int) (hb / 2 * hebel), hy + 5, GRUEN);
        else if (hebel < 0)
            g.fill(mitte + (int) (hb / 2 * hebel), hy, mitte, hy + 5, zug.hat(Zug.B_SCHNELL) || zug.hat(Zug.B_ZWANG) ? ROT : GELB);
        g.fill(mitte, hy - 1, mitte + 1, hy + 6, WEISS);
        String hebelText = hebel > 0.01 ? Component.translatable("schienenwelt.hud.fahren", Math.round(hebel * 100)).getString()
            : hebel < -0.01 ? Component.translatable("schienenwelt.hud.bremsen", Math.round(-hebel * 100)).getString()
            : Component.translatable("schienenwelt.hud.null").getString();
        if (afb)
            hebelText = "AFB " + Math.round(zug.afbZielKmh()) + " km/h";
        g.drawString(f, hebelText, hx, hy + 8, afb ? LILA : WEISS, false);

        // Richtung rechts oben neben der Zahl
        String r = zug.hat(Zug.B_VOR) ? "V" : zug.hat(Zug.B_RUECK) ? "R" : "0";
        int rx = x + w - 30, ry = y + 26;
        g.fill(rx, ry, rx + 24, ry + 20, 0xFF111827);
        g.drawCenteredString(f, r, rx + 12, ry + 6, r.equals("0") ? GELB : GRUEN);
        g.drawCenteredString(f, Component.translatable("schienenwelt.hud.richtung").getString(), rx + 12, ry + 22, GRAU);

        // Meldeleuchten
        int ly = y + 88;
        int lx = x + 6;
        lx = leuchte(g, f, lx, ly, Component.translatable("schienenwelt.hud.tueren").getString(),
            zug.tuerAnteil() > 0.01 || zug.hat(Zug.B_TUER) ? GELB : GRUEN, true);
        lx = leuchte(g, f, lx, ly, Component.translatable("schienenwelt.hud.licht").getString(),
            zug.hat(Zug.B_LICHT) ? WEISS : GRAU, zug.hat(Zug.B_LICHT));
        boolean sifaWarn = zug.hat(Zug.B_SIFA_WARN);
        lx = leuchte(g, f, lx, ly, "SIFA", sifaWarn ? GELB : GRAU, !sifaWarn || blink % 10 < 5);
        boolean zwang = zug.hat(Zug.B_ZWANG);
        boolean lzb = zug.hat(Zug.B_LZB_WARN);
        lx = leuchte(g, f, lx, ly, "LZB", zwang ? ROT : lzb ? GELB : zug.hat(Zug.B_PZB) ? CYAN : GRAU,
            !(zwang || lzb) || blink % 8 < 4);
        leuchte(g, f, lx, ly, "AFB", afb ? LILA : GRAU, afb);

        // Ziel und naechste Ereignisse
        int ty = y + 102;
        int zv = info.getInt("zv");
        if (info.contains("zv") && zv >= 0) {
            g.drawString(f, Component.translatable("schienenwelt.hud.ziel", zv, info.getInt("zd")).getString(),
                x + 6, ty, zv == 0 ? ROT : GELB, false);
        } else {
            g.drawString(f, Component.translatable("schienenwelt.hud.frei", limit > 0 ? limit : (int) typ.vmaxKmh)
                .getString(), x + 6, ty, GRUEN, false);
        }
        String halt = naechsterHalt(info);
        if (!halt.isEmpty())
            g.drawString(f, f.plainSubstrByWidth(halt, w - 12), x + 6, ty + 11, CYAN, false);
        else if (zug.hat(Zug.B_BLOCKIERT))
            g.drawString(f, Component.translatable("schienenwelt.hud.gleisende").getString(), x + 6, ty + 11, ROT, false);

        // Hilfe oben links (kurz)
        if (kmh < 0.5 && !zug.hat(Zug.B_VOR) && !zug.hat(Zug.B_RUECK)) {
            String[] hilfe = Component.translatable("schienenwelt.hud.hilfe").getString().split("\\|");
            int hy2 = 6;
            g.fill(4, 4, 4 + 200, 8 + hilfe.length * 10, 0xA00B0F17);
            for (String zeile : hilfe) {
                g.drawString(f, zeile, 8, hy2, WEISS, false);
                hy2 += 10;
            }
        }
    }

    private static void marke(GuiGraphics g, int x, int y, int farbe) {
        g.fill(x - 1, y - 2, x + 1, y + 8, farbe);
    }

    private static int leuchte(GuiGraphics g, Font f, int x, int y, String text, int farbe, boolean an) {
        int b = f.width(text) + 8;
        g.fill(x, y, x + b, y + 11, an ? (farbe & 0x00FFFFFF) | 0x40000000 : 0x40000000);
        g.fill(x, y + 10, x + b, y + 11, an ? farbe : GRAU);
        g.drawString(f, text, x + 4, y + 2, an ? farbe : GRAU, false);
        return x + b + 3;
    }

    private static String naechsterHalt(CompoundTag info) {
        ListTag liste = info.getList("e", Tag.TAG_COMPOUND);
        for (int i = 0; i < liste.size(); i++) {
            CompoundTag e = liste.getCompound(i);
            if (e.getInt("a") == Zug.E_HALT)
                return Component.translatable("schienenwelt.hud.halt", e.getString("t"), e.getInt("d")).getString();
        }
        return "";
    }

    private static void fahrgast(GuiGraphics g, Font f, Zug zug) {
        int bw = g.guiWidth();
        CompoundTag info = zug.info();
        String oben = zug.linie() + " → " + zug.ziel() + "   " + Math.round(zug.kmh()) + " km/h";
        String halt = naechsterHalt(info);
        if (halt.isEmpty() && !info.getString("akt").isEmpty())
            halt = info.getString("akt");
        int w = Math.max(f.width(oben), f.width(halt)) + 16;
        int x = (bw - w) / 2;
        kasten(g, x, 4, x + w, halt.isEmpty() ? 20 : 31);
        g.drawCenteredString(f, oben, bw / 2, 8, WEISS);
        if (!halt.isEmpty())
            g.drawCenteredString(f, halt, bw / 2, 19, CYAN);
    }

    private static void ansageZeichnen(GuiGraphics g, Font f) {
        int bw = g.guiWidth(), bh = g.guiHeight();
        float alpha = Math.min(1f, ansageZeit / 20f);
        int a = (int) (alpha * 220) << 24;
        int w = Math.max(f.width(ansageTitel) * 2, f.width(ansageUnter)) + 30;
        int x = (bw - w) / 2, y = bh / 4;
        g.fill(x, y, x + w, y + 44, a | 0x0B0F17);
        g.fill(x, y, x + w, y + 2, ((int) (alpha * 255) << 24) | (CYAN & 0xFFFFFF));
        g.fill(x, y + 42, x + w, y + 44, ((int) (alpha * 255) << 24) | (LILA & 0xFFFFFF));
        g.pose().pushPose();
        g.pose().translate(bw / 2f, y + 7, 0);
        g.pose().scale(2, 2, 1);
        g.drawCenteredString(f, ansageTitel, 0, 0, ((int) (alpha * 255) << 24) | 0xFFFFFF);
        g.pose().popPose();
        g.drawCenteredString(f, ansageUnter, bw / 2, y + 29, ((int) (alpha * 255) << 24) | 0x9CA3AF);
    }

    private Hud() {}
}
