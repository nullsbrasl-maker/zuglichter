package de.pau.schienenwelt.client;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import de.pau.schienenwelt.Netz;
import de.pau.schienenwelt.zug.Sitzplan;
import de.pau.schienenwelt.zug.WagenSpec;
import de.pau.schienenwelt.zug.Wagenlage;
import de.pau.schienenwelt.zug.Zug;
import de.pau.schienenwelt.zug.ZugItem;
import de.pau.schienenwelt.zug.ZugTyp;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tasten im Fuehrerstand und Klicks auf Wagen. */
public final class Steuerung {
    private static final String KATEGORIE = "key.categories.schienenwelt";
    static final List<KeyMapping> ALLE = new ArrayList<>();

    static final KeyMapping RICHTUNG = taste("richtung", GLFW.GLFW_KEY_R);
    static final KeyMapping TUEREN = taste("tueren", GLFW.GLFW_KEY_O);
    static final KeyMapping LICHT = taste("licht", GLFW.GLFW_KEY_I);
    static final KeyMapping HORN_TIEF = taste("horn_tief", GLFW.GLFW_KEY_H);
    static final KeyMapping HORN_HOCH = taste("horn_hoch", GLFW.GLFW_KEY_B);
    static final KeyMapping AFB = taste("afb", GLFW.GLFW_KEY_G);
    static final KeyMapping SIFA = taste("sifa", GLFW.GLFW_KEY_V);
    static final KeyMapping MENUE = taste("menue", GLFW.GLFW_KEY_M);

    private static int letzteBits = -1;
    private static boolean hornTief, hornHoch;
    private static float letzteGier = Float.NaN;
    private static int letzterZug = -1;

    private static KeyMapping taste(String name, int code) {
        KeyMapping k = new KeyMapping("key.schienenwelt." + name, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, code, KATEGORIE);
        ALLE.add(k);
        return k;
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer spieler = mc.player;
        if (spieler == null || !(spieler.getVehicle() instanceof Zug zug)) {
            letzteBits = -1;
            hornTief = hornHoch = false;
            letzteGier = Float.NaN;
            for (KeyMapping k : ALLE)
                while (k.consumeClick()) {
                }
            return;
        }
        int sitz = zug.sitzVon(spieler);
        boolean fahrer = sitz == Sitzplan.KABINE_VORN || sitz == Sitzplan.KABINE_HINTEN;
        if (fahrer && mc.screen == null) {
            int bits = (mc.options.keyUp.isDown() ? 1 : 0) | (mc.options.keyDown.isDown() ? 2 : 0)
                | (mc.options.keyJump.isDown() ? 4 : 0);
            if (bits != letzteBits)
                PacketDistributor.sendToServer(new Netz.Steuer(bits));
            letzteBits = bits;
            aktion(RICHTUNG, Zug.A_RICHTUNG);
            aktion(TUEREN, Zug.A_TUEREN);
            aktion(LICHT, Zug.A_LICHT);
            aktion(AFB, Zug.A_AFB);
            aktion(SIFA, Zug.A_SIFA);
            boolean t = HORN_TIEF.isDown();
            if (t != hornTief)
                PacketDistributor.sendToServer(new Netz.Aktion(t ? Zug.A_HORN_TIEF_AN : Zug.A_HORN_TIEF_AUS));
            hornTief = t;
            boolean h = HORN_HOCH.isDown();
            if (h != hornHoch)
                PacketDistributor.sendToServer(new Netz.Aktion(h ? Zug.A_HORN_HOCH_AN : Zug.A_HORN_HOCH_AUS));
            hornHoch = h;
        } else if (fahrer && letzteBits != 0) {
            PacketDistributor.sendToServer(new Netz.Steuer(0));
            letzteBits = 0;
        }
        while (MENUE.consumeClick())
            mc.setScreen(new ZugMenue(zug));
        if (!fahrer)
            for (KeyMapping k : ALLE)
                while (k.consumeClick()) {
                }
        mitdrehen(spieler, zug, sitz);
    }

    private static void aktion(KeyMapping k, int art) {
        while (k.consumeClick())
            PacketDistributor.sendToServer(new Netz.Aktion(art));
    }

    /** Dreht den Blick mit, wenn der Wagen eine Kurve faehrt. */
    private static void mitdrehen(LocalPlayer spieler, Zug zug, int sitz) {
        double[] st = zug.standNeu;
        if (st == null)
            return;
        int[] w = new int[1];
        if (zug.sitzLokal(sitz, w) == null || st.length < (w[0] + 1) * Wagenlage.PRO_WAGEN)
            return;
        float gier = Wagenlage.mcGier(Wagenlage.lage(st, w[0]));
        if (zug.getId() != letzterZug || Float.isNaN(letzteGier)) {
            // Gerade eingestiegen: im Fuehrerstand nach vorne schauen
            if (sitz == Sitzplan.KABINE_VORN || sitz == Sitzplan.KABINE_HINTEN) {
                float blick = gier + (sitz == Sitzplan.KABINE_HINTEN ? 180 : 0);
                spieler.setYRot(blick);
                spieler.yRotO = blick;
                spieler.setYHeadRot(blick);
                spieler.setXRot(5);
            }
        } else {
            float delta = Mth.wrapDegrees(gier - letzteGier);
            if (Math.abs(delta) < 45) {
                spieler.setYRot(spieler.getYRot() + delta);
                spieler.yRotO += delta;
                spieler.setYHeadRot(spieler.getYHeadRot() + delta);
            }
        }
        letzteGier = gier;
        letzterZug = zug.getId();
    }

    /** Rechts- oder Linksklick: trifft der Blick einen Wagen, geht der Klick an den Zug. */
    static void klick(InputEvent.InteractionKeyMappingTriggered e) {
        if (!e.isUseItem() && !e.isAttack())
            return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer spieler = mc.player;
        if (spieler == null || mc.level == null || spieler.getVehicle() instanceof Zug)
            return;
        if (e.isUseItem() && spieler.getItemInHand(e.getHand()).getItem() instanceof ZugItem)
            return;
        Vec3 auge = spieler.getEyePosition(1f);
        Vec3 blick = spieler.getViewVector(1f);
        double reichweite = 6.0;
        double blockDist = reichweite;
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK)
            blockDist = mc.hitResult.getLocation().distanceTo(auge);
        Zug bester = null;
        int besterWagen = -1;
        double bestT = Double.MAX_VALUE;
        double besteZ = 0;
        for (Entity ent : mc.level.entitiesForRendering()) {
            if (!(ent instanceof Zug zug) || zug.standNeu == null)
                continue;
            List<WagenSpec> wagen = zug.wagen();
            if (zug.standNeu.length < wagen.size() * Wagenlage.PRO_WAGEN)
                continue;
            ZugTyp typ = zug.typ();
            for (int i = 0; i < wagen.size(); i++) {
                WagenSpec w = wagen.get(i);
                double[] l = Wagenlage.lage(zug.standNeu, i);
                if (auge.distanceToSqr(l[0], l[1], l[2]) > Math.pow(w.laenge() / 2 + 10, 2))
                    continue;
                ZugTyp.Profil pr = typ.profil(w.art());
                Vec3 o = Wagenlage.zuLokal(l, auge.x, auge.y, auge.z);
                Vec3 d = Wagenlage.richtungZuLokal(l, blick.x, blick.y, blick.z);
                double hw = pr.breite() / 2 + 0.1;
                double t = strahl(o, d, -hw, 0, -w.laenge() / 2, hw, pr.dachOben(), w.laenge() / 2);
                if (t >= 0 && t < bestT && t <= reichweite) {
                    bestT = t;
                    bester = zug;
                    besterWagen = i;
                    besteZ = o.z + d.z * t;
                }
            }
        }
        if (bester == null || bestT > blockDist + 0.05)
            return;
        e.setCanceled(true);
        e.setSwingHand(e.isAttack());
        PacketDistributor.sendToServer(new Netz.WagenKlick(bester.getId(), besterWagen, (float) besteZ, e.isAttack(),
            spieler.isShiftKeyDown()));
    }

    /** Schnittpunkt Strahl/Quader (Slab-Verfahren), -1 wenn keiner. */
    private static double strahl(Vec3 o, Vec3 d, double x0, double y0, double z0, double x1, double y1, double z1) {
        double tmin = 0, tmax = Double.MAX_VALUE;
        double[] os = {o.x, o.y, o.z}, ds = {d.x, d.y, d.z}, mi = {x0, y0, z0}, ma = {x1, y1, z1};
        for (int a = 0; a < 3; a++) {
            if (Math.abs(ds[a]) < 1e-9) {
                if (os[a] < mi[a] || os[a] > ma[a])
                    return -1;
                continue;
            }
            double t1 = (mi[a] - os[a]) / ds[a], t2 = (ma[a] - os[a]) / ds[a];
            if (t1 > t2) {
                double s = t1;
                t1 = t2;
                t2 = s;
            }
            tmin = Math.max(tmin, t1);
            tmax = Math.min(tmax, t2);
            if (tmin > tmax)
                return -1;
        }
        return tmin;
    }

    private Steuerung() {}
}
