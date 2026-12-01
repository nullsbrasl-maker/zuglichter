package de.pau.zuglichter.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Weiche Kamerafahrt durch selbst gesetzte Punkte. */
final class Kamerafahrt {
    record Punkt(Vec3 ort, float yaw, float pitch, double zoom) {}

    static final int MAXIMUM = 30;
    private static final List<Punkt> PUNKTE = new ArrayList<>();

    private static boolean laeuft;
    /** Fortschritt: ganze Zahl = Punkt, Nachkommateil = Weg zum naechsten. */
    private static double stelle;

    static int anzahl() {
        return PUNKTE.size();
    }

    static boolean laeuft() {
        return laeuft;
    }

    static boolean hinzufuegen(Punkt punkt) {
        if (PUNKTE.size() >= MAXIMUM)
            return false;
        PUNKTE.add(punkt);
        return true;
    }

    static void leeren() {
        PUNKTE.clear();
        laeuft = false;
    }

    static Punkt starten() {
        if (PUNKTE.size() < 2)
            return null;
        laeuft = true;
        stelle = 0;
        return PUNKTE.get(0);
    }

    static void anhalten() {
        laeuft = false;
    }

    /** Ein Tick weiter. @param tempo Bloecke je Tick, mit dem Mausrad einstellbar */
    static Punkt weiter(double tempo) {
        int abschnitt = Math.min((int) stelle, PUNKTE.size() - 2);
        Punkt a = PUNKTE.get(abschnitt);
        Punkt b = PUNKTE.get(abschnitt + 1);
        // Mindestens zwei Sekunden bei Standardtempo, damit reine Schwenks nicht springen
        double dauer = Math.max(20 / Math.max(0.1, tempo * 2), a.ort().distanceTo(b.ort()) / (tempo * 0.5));
        stelle += 1.0 / Math.max(5, dauer);
        if (stelle >= PUNKTE.size() - 1) {
            laeuft = false;
            return PUNKTE.get(PUNKTE.size() - 1);
        }
        return bei(stelle);
    }

    private static Punkt bei(double wo) {
        int i = (int) wo;
        double t = wo - i;
        Punkt p0 = PUNKTE.get(Math.max(0, i - 1));
        Punkt p1 = PUNKTE.get(i);
        Punkt p2 = PUNKTE.get(i + 1);
        Punkt p3 = PUNKTE.get(Math.min(PUNKTE.size() - 1, i + 2));
        Vec3 ort = new Vec3(
            kurve(p0.ort().x, p1.ort().x, p2.ort().x, p3.ort().x, t),
            kurve(p0.ort().y, p1.ort().y, p2.ort().y, p3.ort().y, t),
            kurve(p0.ort().z, p1.ort().z, p2.ort().z, p3.ort().z, t));
        float s = (float) t;
        return new Punkt(ort, p1.yaw() + Mth.wrapDegrees(p2.yaw() - p1.yaw()) * s,
            Mth.lerp(s, p1.pitch(), p2.pitch()), Mth.lerp(t, p1.zoom(), p2.zoom()));
    }

    /** Catmull-Rom-Spline */
    private static double kurve(double a, double b, double c, double d, double t) {
        return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t
            + (3 * b - a - 3 * c + d) * t * t * t);
    }

    private Kamerafahrt() {}
}
