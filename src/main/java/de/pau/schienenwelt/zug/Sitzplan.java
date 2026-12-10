package de.pau.schienenwelt.zug;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.phys.Vec3;

/** Sitzplaetze in einem Wagen (lokale Koordinaten, y = Sitzflaeche). */
public final class Sitzplan {
    public static final int KABINE_VORN = 1000;
    public static final int KABINE_HINTEN = 1001;

    /** Lokale Sitze: {x, y, z, blickt nach vorne (1) oder hinten (-1)}. */
    public static List<double[]> sitze(ZugTyp typ, WagenSpec w) {
        List<double[]> liste = new ArrayList<>();
        if (w.art() == WagenSpec.Bauart.LOK146)
            return liste;
        ZugTyp.Profil p = typ.profil(w.art());
        double h = w.laenge() / 2;
        double start = -h + (w.kabineHinten() ? w.nase() + 1.6 : 1.4);
        double ende = h - (w.kabineVorn() ? w.nase() + 1.6 : 1.4);
        if (w.art() == WagenSpec.Bauart.DOSTO) {
            start = Math.max(start, -h + 4.6);
            ende = Math.min(ende, h - 4.6);
        }
        double halb = p.breite() / 2;
        double[] xs = {halb - 0.55, halb - 1.05, -(halb - 1.05), -(halb - 0.55)};
        double sitzY = p.boden() + 0.5;
        int reihe = 0;
        for (double z = start + 0.6; z < ende - 0.4; z += 1.75) {
            boolean frei = true;
            for (double t : w.tueren())
                if (Math.abs(z - t) < w.tuerBreite() / 2 + 0.7)
                    frei = false;
            if (!frei)
                continue;
            double blick = reihe % 2 == 0 ? 1 : -1;
            for (double x : xs)
                liste.add(new double[] {x, sitzY, z, blick});
            reihe++;
        }
        // Doppelstock: obere Etage
        if (w.art() == WagenSpec.Bauart.DOSTO) {
            double obenY = 2.6;
            int r2 = 0;
            for (double z = -h + 4.5; z < h - 4.5; z += 1.75) {
                double blick = r2 % 2 == 0 ? 1 : -1;
                for (double x : xs)
                    liste.add(new double[] {x, obenY, z, blick});
                r2++;
            }
        }
        return liste;
    }

    /** Abstand des Fuehrersitzes vom Wagenende. */
    public static double fuehrerAbstand(WagenSpec w) {
        return switch (w.art()) {
            case ICE -> 4.4;
            case T612, TALENT2 -> 2.3;
            case RS1 -> 1.7;
            case LOK146 -> 1.6;
            case DOSTO -> 2.1;
            case TRAM -> 1.5;
        };
    }

    /** Lokale Position des Fuehrersitzes. ende 0 = vorne (+z), 1 = hinten (-z). */
    public static Vec3 fuehrersitz(ZugTyp typ, WagenSpec w, int ende) {
        ZugTyp.Profil p = typ.profil(w.art());
        double z = w.laenge() / 2 - fuehrerAbstand(w);
        double y = (w.art() == WagenSpec.Bauart.DOSTO ? 1.25 : p.boden()) + 0.55;
        return new Vec3(ende == 0 ? 0.35 : -0.35, y, ende == 0 ? z : -z);
    }

    private Sitzplan() {}
}
