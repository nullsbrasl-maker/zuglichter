package de.pau.schienenwelt.client;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * Zeichnet einfarbige Flaechen, Quader und Profile direkt in den Vertex-Puffer (weisse Textur,
 * Farbe ueber die Ecken). Mit zSeite = -1 wird alles an der Wagenmitte gespiegelt.
 */
public final class Pinsel {
    public static final int HELL = LightTexture.FULL_BRIGHT;

    public PoseStack.Pose pose;
    public final boolean fest = false;
    public final boolean glas = true;
    public int licht;
    public float zSeite = 1;
    private final MultiBufferSource puffer;
    private final RenderType festTyp;
    private final RenderType glasTyp;
    /** Durchsichtige Flaechen werden gesammelt und am Ende gezeichnet: je Ecke x,y,z,nx,ny,nz. */
    private final List<float[]> glasEcken = new ArrayList<>();
    private final List<int[]> glasFarben = new ArrayList<>();
    /** Schrift wird nach allen Flaechen gezeichnet. */
    public final List<Runnable> spaeter = new ArrayList<>();

    public Pinsel(MultiBufferSource puffer, RenderType festTyp, RenderType glasTyp) {
        this.puffer = puffer;
        this.festTyp = festTyp;
        this.glasTyp = glasTyp;
    }

    public MultiBufferSource puffer() {
        return puffer;
    }

    /** Zeichnet gesammeltes Glas und Schrift. */
    public void abschliessen() {
        if (!glasEcken.isEmpty()) {
            VertexConsumer vc = puffer.getBuffer(glasTyp);
            PoseStack.Pose eins = new PoseStack().last();
            for (int i = 0; i < glasEcken.size(); i++) {
                float[] e = glasEcken.get(i);
                int[] f = glasFarben.get(i);
                for (int k = 0; k < 4; k++) {
                    int o = k * 3;
                    vc.addVertex(eins, e[o], e[o + 1], e[o + 2])
                        .setColor((f[0] >> 16) & 255, (f[0] >> 8) & 255, f[0] & 255, (f[0] >>> 24) & 255)
                        .setUv(0.5f, 0.5f)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(f[1])
                        .setNormal(eins, e[12], e[13], e[14]);
                }
            }
            glasEcken.clear();
            glasFarben.clear();
        }
        for (Runnable r : spaeter)
            r.run();
        spaeter.clear();
    }

    public static int argb(int rgb) {
        return 0xFF000000 | rgb;
    }

    public static int dunkler(int rgb, float f) {
        int r = (int) (((rgb >> 16) & 255) * f);
        int g = (int) (((rgb >> 8) & 255) * f);
        int b = (int) ((rgb & 255) * f);
        return (r << 16) | (g << 8) | b;
    }

    // ------------------------------------------------------------------ Grundform

    private void ecke(VertexConsumer vc, float x, float y, float z, int argb, int hell, float nx, float ny, float nz) {
        vc.addVertex(pose, x, y, z)
            .setColor((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, (argb >>> 24) & 255)
            .setUv(0.5f, 0.5f)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(hell)
            .setNormal(pose, nx, ny, nz);
    }

    /** Viereck aus vier Punkten (je x, y, z). */
    public void viereck(boolean durchsichtig, double[] a, double[] b, double[] c, double[] d, int argb, int hell) {
        float s = zSeite;
        float ax = (float) a[0], ay = (float) a[1], az = (float) a[2] * s;
        float bx = (float) b[0], by = (float) b[1], bz = (float) b[2] * s;
        float cx = (float) c[0], cy = (float) c[1], cz = (float) c[2] * s;
        float dx = (float) d[0], dy = (float) d[1], dz = (float) d[2] * s;
        float ux = bx - ax, uy = by - ay, uz = bz - az;
        float vx = dx - ax, vy = dy - ay, vz = dz - az;
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-7f) {
            vx = cx - ax;
            vy = cy - ay;
            vz = cz - az;
            nx = uy * vz - uz * vy;
            ny = uz * vx - ux * vz;
            nz = ux * vy - uy * vx;
            l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (l < 1e-7f)
                l = 1;
        }
        nx /= l;
        ny /= l;
        nz /= l;
        if (durchsichtig) {
            Matrix4f m = pose.pose();
            Matrix3f nm = pose.normal();
            float[] e = new float[15];
            float[][] pk = {{ax, ay, az}, {bx, by, bz}, {cx, cy, cz}, {dx, dy, dz}};
            for (int k = 0; k < 4; k++) {
                Vector4f v = m.transform(new Vector4f(pk[k][0], pk[k][1], pk[k][2], 1));
                e[k * 3] = v.x;
                e[k * 3 + 1] = v.y;
                e[k * 3 + 2] = v.z;
            }
            Vector3f n = nm.transform(new Vector3f(nx, ny, nz));
            e[12] = n.x;
            e[13] = n.y;
            e[14] = n.z;
            glasEcken.add(e);
            glasFarben.add(new int[] {argb, hell});
            return;
        }
        VertexConsumer vc = puffer.getBuffer(festTyp);
        ecke(vc, ax, ay, az, argb, hell, nx, ny, nz);
        ecke(vc, bx, by, bz, argb, hell, nx, ny, nz);
        ecke(vc, cx, cy, cz, argb, hell, nx, ny, nz);
        ecke(vc, dx, dy, dz, argb, hell, nx, ny, nz);
    }

    private static double[] p(double x, double y, double z) {
        return new double[] {x, y, z};
    }

    /** Flaeche senkrecht zur x-Achse. */
    public void flaecheX(double x, double y0, double y1, double z0, double z1, int rgb) {
        viereck(fest, p(x, y0, z0), p(x, y0, z1), p(x, y1, z1), p(x, y1, z0), argb(rgb), licht);
    }

    public void flaecheX(double x, double y0, double y1, double z0, double z1, int argb, int hell, boolean durchsichtig) {
        viereck(durchsichtig ? glas : fest, p(x, y0, z0), p(x, y0, z1), p(x, y1, z1), p(x, y1, z0), argb, hell);
    }

    public void flaecheZ(double z, double x0, double x1, double y0, double y1, int rgb) {
        viereck(fest, p(x0, y0, z), p(x1, y0, z), p(x1, y1, z), p(x0, y1, z), argb(rgb), licht);
    }

    public void flaecheZ(double z, double x0, double x1, double y0, double y1, int argb, int hell, boolean durchsichtig) {
        viereck(durchsichtig ? glas : fest, p(x0, y0, z), p(x1, y0, z), p(x1, y1, z), p(x0, y1, z), argb, hell);
    }

    public void flaecheY(double y, double x0, double x1, double z0, double z1, int rgb) {
        viereck(fest, p(x0, y, z0), p(x0, y, z1), p(x1, y, z1), p(x1, y, z0), argb(rgb), licht);
    }

    public void quader(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) {
        quader(x0, y0, z0, x1, y1, z1, argb(rgb), licht);
    }

    public void leuchte(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) {
        quader(x0, y0, z0, x1, y1, z1, argb(rgb), HELL);
    }

    public void quader(double x0, double y0, double z0, double x1, double y1, double z1, int argb, int hell) {
        boolean vc = fest;
        viereck(vc, p(x0, y0, z0), p(x1, y0, z0), p(x1, y0, z1), p(x0, y0, z1), argb, hell);
        viereck(vc, p(x0, y1, z0), p(x0, y1, z1), p(x1, y1, z1), p(x1, y1, z0), argb, hell);
        viereck(vc, p(x0, y0, z0), p(x0, y1, z0), p(x1, y1, z0), p(x1, y0, z0), argb, hell);
        viereck(vc, p(x0, y0, z1), p(x1, y0, z1), p(x1, y1, z1), p(x0, y1, z1), argb, hell);
        viereck(vc, p(x0, y0, z0), p(x0, y0, z1), p(x0, y1, z1), p(x0, y1, z0), argb, hell);
        viereck(vc, p(x1, y0, z0), p(x1, y1, z0), p(x1, y1, z1), p(x1, y0, z1), argb, hell);
    }

    /** Duenner Stab von a nach b (fuer Stromabnehmer). */
    public void stab(double[] a, double[] b, double dicke, int rgb) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1e-6)
            return;
        dx /= l;
        dy /= l;
        dz /= l;
        // u senkrecht zu d
        double ux, uy, uz;
        if (Math.abs(dy) < 0.9) {
            ux = dz;
            uy = 0;
            uz = -dx;
        } else {
            ux = 1;
            uy = 0;
            uz = 0;
        }
        double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux = ux / ul * dicke / 2;
        uy = uy / ul * dicke / 2;
        uz = uz / ul * dicke / 2;
        double wx = dy * uz - dz * uy, wy = dz * ux - dx * uz, wz = dx * uy - dy * ux;
        double[][] e = new double[8][];
        int i = 0;
        for (double[] basis : new double[][] {a, b})
            for (int su = -1; su <= 1; su += 2)
                for (int sw = -1; sw <= 1; sw += 2)
                    e[i++] = p(basis[0] + su * ux + sw * wx, basis[1] + su * uy + sw * wy, basis[2] + su * uz + sw * wz);
        int c = argb(rgb);
        viereck(fest, e[0], e[1], e[3], e[2], c, licht);
        viereck(fest, e[4], e[6], e[7], e[5], c, licht);
        viereck(fest, e[0], e[4], e[5], e[1], c, licht);
        viereck(fest, e[2], e[3], e[7], e[6], c, licht);
        viereck(fest, e[0], e[2], e[6], e[4], c, licht);
        viereck(fest, e[1], e[5], e[7], e[3], c, licht);
    }

    // ------------------------------------------------------------------ Profile (Bug, Dach)

    /**
     * Querschnitt an der Stelle z: halbe Breite unten/oben, Unterkante, Guertellinie, Oberkante.
     */
    public record Sektion(double z, double hwU, double hwO, double yU, double yG, double yO) {}

    /** Farben eines Abschnitts zwischen zwei Sektionen. */
    public record Haut(int seiteUnten, int seiteOben, boolean seiteObenGlas, int oben, boolean obenGlas, int unten) {}

    public static final int GLAS = 0x7A3E4C58;

    /** Verbindet die Sektionen; haut[i] gilt zwischen Sektion i und i+1. Vorne wird zugemacht. */
    public void profil(Sektion[] s, Haut[] haut, int kappeUnten, boolean kappeGlas, int kappeOben) {
        for (int i = 0; i + 1 < s.length; i++) {
            Sektion a = s[i], b = s[i + 1];
            Haut h = haut[Math.min(i, haut.length - 1)];
            for (int seite = -1; seite <= 1; seite += 2) {
                // unten bis Guertel
                viereck(fest, p(seite * a.hwU, a.yU, a.z), p(seite * b.hwU, b.yU, b.z),
                    p(seite * gurt(b), b.yG, b.z), p(seite * gurt(a), a.yG, a.z), argb(h.seiteUnten), licht);
                // Guertel bis oben
                viereck(h.seiteObenGlas ? glas : fest, p(seite * gurt(a), a.yG, a.z), p(seite * gurt(b), b.yG, b.z),
                    p(seite * b.hwO, b.yO, b.z), p(seite * a.hwO, a.yO, a.z),
                    h.seiteObenGlas ? GLAS : argb(h.seiteOben), licht);
            }
            viereck(h.obenGlas ? glas : fest, p(-a.hwO, a.yO, a.z), p(a.hwO, a.yO, a.z), p(b.hwO, b.yO, b.z),
                p(-b.hwO, b.yO, b.z), h.obenGlas ? GLAS : argb(h.oben), licht);
            viereck(fest, p(-a.hwU, a.yU, a.z), p(-b.hwU, b.yU, b.z), p(b.hwU, b.yU, b.z), p(a.hwU, a.yU, a.z),
                argb(h.unten), licht);
        }
        Sektion e = s[s.length - 1];
        viereck(fest, p(-e.hwU, e.yU, e.z), p(e.hwU, e.yU, e.z), p(gurt(e), e.yG, e.z), p(-gurt(e), e.yG, e.z),
            argb(kappeUnten), licht);
        viereck(kappeGlas ? glas : fest, p(-gurt(e), e.yG, e.z), p(gurt(e), e.yG, e.z), p(e.hwO, e.yO, e.z),
            p(-e.hwO, e.yO, e.z), kappeGlas ? GLAS : argb(kappeOben), licht);
    }

    /** Halbe Breite an der Guertellinie (zwischen unten und oben gemischt). */
    public static double gurt(Sektion s) {
        double t = (s.yG - s.yU) / Math.max(0.01, s.yO - s.yU);
        return s.hwU + (s.hwO - s.hwU) * Math.min(1, t * 0.6);
    }
}
