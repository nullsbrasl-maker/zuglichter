package de.pau.schienenwelt.zug;

import net.minecraft.world.phys.Vec3;

/** Rechnet aus den Drehgestellpunkten die Lage eines Wagens und wandelt Koordinaten um. */
public final class Wagenlage {
    /** Werte pro Wagen im Stand-Feld: vorderes und hinteres Drehgestell (je x, y, z). */
    public static final int PRO_WAGEN = 6;

    /** {x, y, z, gier, neigung} der Wagenmitte. */
    public static double[] lage(double[] stand, int wagen) {
        int i = wagen * PRO_WAGEN;
        double fx = stand[i], fy = stand[i + 1], fz = stand[i + 2];
        double rx = stand[i + 3], ry = stand[i + 4], rz = stand[i + 5];
        double dx = fx - rx, dy = fy - ry, dz = fz - rz;
        double waag = Math.sqrt(dx * dx + dz * dz);
        double gier = waag < 1e-6 ? 0 : Math.atan2(dx, dz);
        double neigung = Math.atan2(dy, Math.max(waag, 1e-6));
        return new double[] {(fx + rx) / 2, (fy + ry) / 2, (fz + rz) / 2, gier, neigung};
    }

    public static Vec3 zuWelt(double[] lage, double lx, double ly, double lz) {
        double a = -lage[4];
        double y1 = ly * Math.cos(a) - lz * Math.sin(a);
        double z1 = ly * Math.sin(a) + lz * Math.cos(a);
        double th = lage[3];
        double x2 = lx * Math.cos(th) + z1 * Math.sin(th);
        double z2 = -lx * Math.sin(th) + z1 * Math.cos(th);
        return new Vec3(lage[0] + x2, lage[1] + y1, lage[2] + z2);
    }

    /** Richtung (ohne Verschiebung) von lokal nach Welt. */
    public static Vec3 richtungZuWelt(double[] lage, double lx, double ly, double lz) {
        Vec3 p = zuWelt(lage, lx, ly, lz);
        return new Vec3(p.x - lage[0], p.y - lage[1], p.z - lage[2]);
    }

    public static Vec3 zuLokal(double[] lage, double wx, double wy, double wz) {
        double dx = wx - lage[0], dy = wy - lage[1], dz = wz - lage[2];
        double th = lage[3];
        double x1 = dx * Math.cos(th) - dz * Math.sin(th);
        double z1 = dx * Math.sin(th) + dz * Math.cos(th);
        double a = -lage[4];
        double ly = dy * Math.cos(a) + z1 * Math.sin(a);
        double lz = -dy * Math.sin(a) + z1 * Math.cos(a);
        return new Vec3(x1, ly, lz);
    }

    public static Vec3 richtungZuLokal(double[] lage, double wx, double wy, double wz) {
        Vec3 p = zuLokal(lage, lage[0] + wx, lage[1] + wy, lage[2] + wz);
        return p;
    }

    /** Minecraft-Gierwinkel (Grad) fuer einen Blick entlang +z des Wagens. */
    public static float mcGier(double[] lage) {
        return (float) -Math.toDegrees(lage[3]);
    }

    public static double[] mischen(double[] alt, double[] neu, float anteil) {
        if (alt == null || alt.length != neu.length)
            return neu;
        double[] r = new double[neu.length];
        for (int i = 0; i < neu.length; i++)
            r[i] = alt[i] + (neu[i] - alt[i]) * anteil;
        return r;
    }

    private Wagenlage() {}
}
