package de.pau.schienenwelt.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import de.pau.schienenwelt.Klaenge;
import de.pau.schienenwelt.zug.WagenSpec;
import de.pau.schienenwelt.zug.Wagenlage;
import de.pau.schienenwelt.zug.Zug;
import de.pau.schienenwelt.zug.ZugTyp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Motor, Rollgeraeusch, Bremse, Schienenstoesse und Horn — alles auf der Client-Seite. */
public final class ZugKlaenge {
    private static final double HOERWEITE = 96;
    private static final Map<Integer, Satz> SAETZE = new HashMap<>();
    private static final Map<String, Schleife> HOERNER = new HashMap<>();

    private static final class Satz {
        Schleife motor, rollen, bremse;
        double naechsterStoss = 18;
    }

    /** Endlosschleife, deren Lautstaerke und Tonhoehe jeden Tick neu berechnet werden. */
    static final class Schleife extends AbstractTickableSoundInstance {
        final Zug zug;
        final ToDoubleFunction<Zug> laut;
        final ToDoubleFunction<Zug> hoehe;
        final boolean ansKabine;
        boolean aus;
        int ausklang = -1;

        Schleife(String sound, Zug zug, ToDoubleFunction<Zug> laut, ToDoubleFunction<Zug> hoehe, boolean ansKabine) {
            super(Klaenge.hole(sound), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
            this.zug = zug;
            this.laut = laut;
            this.hoehe = hoehe;
            this.ansKabine = ansKabine;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.001f;
            this.pitch = 1;
            this.attenuation = Attenuation.LINEAR;
            folgen();
        }

        void folgen() {
            Vec3 p = ansKabine ? kabinenPunkt(zug) : naechsterPunkt(zug);
            x = p.x;
            y = p.y;
            z = p.z;
        }

        void beenden() {
            if (ausklang < 0)
                ausklang = 4;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            if (!zug.isAlive() || aus) {
                stop();
                return;
            }
            folgen();
            float l = (float) Math.max(0, Math.min(1.5, laut.applyAsDouble(zug)));
            if (ausklang >= 0) {
                l *= ausklang / 5f;
                if (ausklang-- == 0) {
                    stop();
                    return;
                }
            }
            volume = Math.max(0.0001f, l);
            pitch = (float) Math.max(0.5, Math.min(2.0, hoehe.applyAsDouble(zug)));
        }

        void abbrechen() {
            aus = true;
        }
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            allesAus();
            return;
        }
        Vec3 ohr = mc.player.getEyePosition();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof Zug zug) || zug.standNeu == null)
                continue;
            boolean nah = naechsterPunkt(zug).distanceTo(ohr) < HOERWEITE;
            Satz s = SAETZE.get(zug.getId());
            if (nah && s == null) {
                s = new Satz();
                starten(s, zug);
                SAETZE.put(zug.getId(), s);
            } else if (!nah && s != null) {
                stoppen(s);
                SAETZE.remove(zug.getId());
                continue;
            }
            if (s != null)
                stoesse(s, zug, mc);
        }
        Iterator<Map.Entry<Integer, Satz>> it = SAETZE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Satz> eintrag = it.next();
            Entity e = mc.level.getEntity(eintrag.getKey());
            if (!(e instanceof Zug) || !e.isAlive()) {
                stoppen(eintrag.getValue());
                it.remove();
            }
        }
    }

    private static void starten(Satz s, Zug zug) {
        ZugTyp typ = zug.typ();
        String motor = switch (typ.antrieb) {
            case DIESEL -> "motor_diesel";
            case ICE -> "motor_ice";
            case LOK -> "motor_lok";
            case TRAM -> "motor_tram";
            default -> "motor_elektro";
        };
        double vmax = typ.vmaxKmh / 3.6;
        boolean diesel = typ.antrieb == ZugTyp.Antrieb.DIESEL;
        s.motor = new Schleife(motor, zug, z -> {
            double v = z.geschwindigkeit() / vmax;
            double zug2 = Math.max(0, z.hebelStellung());
            if (diesel)
                return (z.aktivesEnde() >= 0 || v > 0.01 ? 0.35 : 0.15) + zug2 * 0.55;
            return Math.min(1, v * 1.6) * (0.25 + zug2 * 0.6) + (zug2 > 0.02 ? 0.15 : 0);
        }, z -> {
            double v = z.geschwindigkeit() / vmax;
            if (diesel)
                return 0.75 + Math.max(0, z.hebelStellung()) * 0.35 + (v % 0.33) * 0.9;
            return 0.6 + v * 1.25;
        }, false);
        s.rollen = new Schleife("rollen", zug, z -> Math.min(1, z.geschwindigkeit() / 22.0) * 0.85,
            z -> 0.7 + Math.min(1.0, z.geschwindigkeit() / 50.0) * 0.6, false);
        s.bremse = new Schleife("bremse", zug, z -> {
            double v = z.geschwindigkeit();
            return z.hat(Zug.B_BREMST) && v < 9 && v > 0.2 ? (1 - v / 9) * 0.55 : 0;
        }, z -> 0.9 + z.geschwindigkeit() / 30.0, false);
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(s.motor);
        mc.getSoundManager().play(s.rollen);
        mc.getSoundManager().play(s.bremse);
    }

    private static void stoppen(Satz s) {
        if (s.motor != null) s.motor.abbrechen();
        if (s.rollen != null) s.rollen.abbrechen();
        if (s.bremse != null) s.bremse.abbrechen();
    }

    private static void stoesse(Satz s, Zug zug, Minecraft mc) {
        double v = zug.geschwindigkeit();
        if (v < 2 || zug.typ() == ZugTyp.ICE4)
            return;
        if (zug.fahrweg >= s.naechsterStoss) {
            s.naechsterStoss = zug.fahrweg + 18 + Math.random() * 8;
            Vec3 p = naechsterPunkt(zug);
            float laut = (float) Math.min(0.9, 0.25 + v / 40);
            mc.getSoundManager().play(new SimpleSoundInstance(Klaenge.hole("schienenstoss"), SoundSource.NEUTRAL,
                laut, (float) (0.85 + Math.min(0.4, v / 80)), SoundInstance.createUnseededRandom(), p.x, p.y, p.z));
        }
    }

    static void horn(int id, boolean hoch, boolean an) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null)
            return;
        String schluessel = id + (hoch ? "h" : "t");
        Schleife alt = HOERNER.remove(schluessel);
        if (alt != null)
            alt.beenden();
        if (!an)
            return;
        if (!(mc.level.getEntity(id) instanceof Zug zug))
            return;
        String name = "horn_" + zug.typ().horn + (hoch ? "_hoch" : "_tief");
        int[] alter = {0};
        Schleife neu = new Schleife(name, zug, z -> ++alter[0] > 240 ? 0 : 1.2, z -> 1, true);
        HOERNER.put(schluessel, neu);
        mc.getSoundManager().play(neu);
    }

    static void allesAus() {
        for (Satz s : SAETZE.values())
            stoppen(s);
        SAETZE.clear();
        for (Schleife h : HOERNER.values())
            h.abbrechen();
        HOERNER.clear();
    }

    /** Mitte des Wagens, der dem Spieler am naechsten ist. */
    static Vec3 naechsterPunkt(Zug zug) {
        double[] st = zug.standNeu;
        Minecraft mc = Minecraft.getInstance();
        if (st == null || mc.player == null)
            return zug.position();
        Vec3 ohr = mc.player.getEyePosition();
        List<WagenSpec> wagen = zug.wagen();
        Vec3 best = zug.position();
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < wagen.size() && (i + 1) * Wagenlage.PRO_WAGEN <= st.length; i++) {
            double[] l = Wagenlage.lage(st, i);
            // Punkt auf der Wagenachse, der dem Ohr am naechsten liegt
            Vec3 lok = Wagenlage.zuLokal(l, ohr.x, ohr.y, ohr.z);
            double zl = Math.max(-wagen.get(i).laenge() / 2, Math.min(wagen.get(i).laenge() / 2, lok.z));
            Vec3 p = Wagenlage.zuWelt(l, 0, 1.2, zl);
            double d = p.distanceToSqr(ohr);
            if (d < bestD) {
                bestD = d;
                best = p;
            }
        }
        return best;
    }

    /** Vorderes Ende des aktiven Fuehrerstands (fuer das Horn). */
    static Vec3 kabinenPunkt(Zug zug) {
        double[] st = zug.standNeu;
        List<WagenSpec> wagen = zug.wagen();
        if (st == null || st.length < wagen.size() * Wagenlage.PRO_WAGEN)
            return zug.position();
        boolean hinten = zug.aktivesEnde() == 1;
        int i = hinten ? wagen.size() - 1 : 0;
        double[] l = Wagenlage.lage(st, i);
        double z = wagen.get(i).laenge() / 2 * (hinten ? -1 : 1);
        return Wagenlage.zuWelt(l, 0, 3, z);
    }

    private ZugKlaenge() {}
}
