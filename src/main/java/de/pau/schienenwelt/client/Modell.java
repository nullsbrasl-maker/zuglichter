package de.pau.schienenwelt.client;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import de.pau.schienenwelt.client.Pinsel.Haut;
import de.pau.schienenwelt.client.Pinsel.Sektion;
import de.pau.schienenwelt.zug.Lack;
import de.pau.schienenwelt.zug.Sitzplan;
import de.pau.schienenwelt.zug.WagenSpec;
import de.pau.schienenwelt.zug.WagenSpec.Bauart;
import de.pau.schienenwelt.zug.ZugTyp;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;

/** Baut die Wagen aus Flaechen und Quadern zusammen. Wagen-lokal: +z vorne, +x links, y ab Schiene. */
public final class Modell {
    private static final int DUNKEL = 0x2A2D31;
    private static final int RAHMEN = 0x1F2226;
    private static final int INNEN = 0xD9DCDF;
    private static final int DECKE = 0xEDEEEF;
    private static final int BODEN = 0x4E535A;
    private static final int RAD = 0x3B3D40;
    private static final int GITTER = 0x30343A;
    private static final int LED = 0xFFA21E;

    /** Was sich beim Zeichnen aendert. */
    public record Lage(float tuer, boolean tuerL, boolean tuerR, boolean weissVorn, boolean rotVorn,
                       boolean weissHinten, boolean rotHinten, boolean innenlicht, boolean buegelOben,
                       String linie, String ziel, boolean bremst) {}

    private record Tuer(double z0, double z1, double y0, double y1) {}

    private record Band(double yu, double yo, double z0, double z1) {}

    public static void wagen(Pinsel p, PoseStack ps, MultiBufferSource puffer, Font font, ZugTyp typ, Lack lack,
                             WagenSpec w, Lage l) {
        ZugTyp.Profil pr = typ.profil(w.art());
        Kasten k = new Kasten(p, typ, lack, w, pr, l);
        k.wagenkasten();
        k.drehgestelle();
        k.unterflur();
        k.sitze();
        if (w.pantograph())
            k.stromabnehmer();
        if (w.art() == Bauart.LOK146) {
            k.stromabnehmerBei(4.2, l.buegelOben());
            k.stromabnehmerBei(-4.2, false);
        }
        k.dachaufbauten();
        if (w.kabineVorn())
            k.kabine(1, ps, puffer, font);
        if (w.kabineHinten())
            k.kabine(-1, ps, puffer, font);
        k.seitenanzeigen(ps, puffer, font);
    }

    private static final class Kasten {
        final Pinsel p;
        final ZugTyp typ;
        final Lack lack;
        final WagenSpec w;
        final ZugTyp.Profil pr;
        final Lage l;
        final double h, hw, zv, zr;
        final boolean dosto, lok, tram;
        final int haupt;
        final List<Tuer> tueren = new ArrayList<>();
        final List<Band> baender = new ArrayList<>();

        Kasten(Pinsel p, ZugTyp typ, Lack lack, WagenSpec w, ZugTyp.Profil pr, Lage l) {
            this.p = p;
            this.typ = typ;
            this.lack = lack;
            this.w = w;
            this.pr = pr;
            this.l = l;
            h = w.laenge() / 2;
            hw = pr.breite() / 2;
            zv = h - (w.kabineVorn() ? w.nase() : 0);
            zr = -h + (w.kabineHinten() ? w.nase() : 0);
            dosto = w.art() == Bauart.DOSTO;
            lok = w.art() == Bauart.LOK146;
            tram = w.art() == Bauart.TRAM;
            haupt = lok ? lack.front() : lack.haupt();
            for (double t : w.tueren()) {
                double y0 = boden(t);
                double y1 = Math.min(y0 + 2.05, pr.dachkante() - 0.12);
                tueren.add(new Tuer(t - w.tuerBreite() / 2, t + w.tuerBreite() / 2, y0, y1));
            }
            if (lok) {
                baender.add(new Band(pr.fensterUnten(), pr.fensterOben(), zv - 1.5, zv - 0.25));
                baender.add(new Band(pr.fensterUnten(), pr.fensterOben(), zr + 0.25, zr + 1.5));
            } else if (dosto) {
                baender.add(new Band(1.0, 1.85, -h + 4.5, h - 4.5));
                baender.add(new Band(2.85, 3.7, zr + 0.6, zv - 0.6));
            } else {
                baender.add(new Band(pr.fensterUnten(), pr.fensterOben(), zr + 0.35, zv - 0.35));
            }
        }

        double yUnten(double z) {
            return dosto && Math.abs(z) > h - 4.2 ? 1.0 : pr.unterkante();
        }

        double boden(double z) {
            return dosto && Math.abs(z) > h - 4.2 ? 1.25 : pr.boden();
        }

        // ---- Seitenwand als Raster aus Zellen
        static final int NICHTS = -1, TUER = -2, GLAS = -3;

        int material(double z, double y) {
            if (y < yUnten(z) || z < zr || z > zv)
                return NICHTS;
            for (Tuer t : tueren)
                if (z > t.z0 && z < t.z1 && y > t.y0 && y < t.y1)
                    return TUER;
            for (Band b : baender)
                if (z > b.z0 && z < b.z1 && y > b.yu && y < b.yo)
                    return GLAS;
            return farbe(z, y);
        }

        int farbe(double z, double y) {
            double yu = yUnten(z);
            if (lok) {
                if (y < yu + 0.35)
                    return 0x474C52;
                if (Math.abs(z) < zv - 1.8 && y > pr.fensterUnten() - 0.3 && y < pr.fensterOben())
                    return GITTER;
                if (y > yu + 0.35 && y < yu + 0.55)
                    return lack.streifen();
                return haupt;
            }
            if (dosto) {
                if (y < yu + 0.5)
                    return lack.unten();
                if (y > 2.55 && y < 2.85 && lack.streifen() != haupt)
                    return lack.streifen();
                return haupt;
            }
            if (y < yu + 0.32)
                return lack.unten();
            if (lack.streifen() != haupt && y > pr.fensterUnten() - 0.3 && y < pr.fensterUnten())
                return lack.streifen();
            return haupt;
        }

        void wagenkasten() {
            TreeSet<Double> zs = new TreeSet<>();
            TreeSet<Double> ys = new TreeSet<>();
            zs.add(zr);
            zs.add(zv);
            for (Tuer t : tueren) {
                zs.add(t.z0);
                zs.add(t.z1);
                ys.add(t.y0);
                ys.add(t.y1);
            }
            for (Band b : baender) {
                zs.add(Math.max(zr, b.z0));
                zs.add(Math.min(zv, b.z1));
                ys.add(b.yu);
                ys.add(b.yo);
                ys.add(b.yu - 0.3);
            }
            if (dosto) {
                zs.add(-h + 4.2);
                zs.add(h - 4.2);
                ys.add(1.0);
                ys.add(1.5);
                ys.add(0.85);
                ys.add(2.55);
            }
            if (lok) {
                zs.add(-(zv - 1.8));
                zs.add(zv - 1.8);
                ys.add(pr.unterkante() + 0.35);
                ys.add(pr.unterkante() + 0.55);
            }
            ys.add(pr.unterkante());
            ys.add(pr.unterkante() + 0.32);
            ys.add(pr.dachkante());
            Double[] za = zs.subSet(zr, true, zv, true).toArray(new Double[0]);
            Double[] ya = ys.subSet(pr.unterkante(), true, pr.dachkante(), true).toArray(new Double[0]);
            for (int seite = -1; seite <= 1; seite += 2) {
                double xa = seite * hw;
                double xi = seite * (hw - 0.07);
                double xg = seite * (hw - 0.035);
                for (int i = 0; i + 1 < za.length; i++) {
                    double z0 = za[i], z1 = za[i + 1];
                    if (z1 - z0 < 1e-4)
                        continue;
                    double zm = (z0 + z1) / 2;
                    for (int j = 0; j + 1 < ya.length; j++) {
                        double y0 = ya[j], y1 = ya[j + 1];
                        if (y1 - y0 < 1e-4)
                            continue;
                        int m = material(zm, (y0 + y1) / 2);
                        if (m == NICHTS || m == TUER)
                            continue;
                        if (m == GLAS) {
                            p.flaecheX(xg, y0, y1, z0, z1, Pinsel.GLAS, p.licht, true);
                            continue;
                        }
                        p.flaecheX(xa, y0, y1, z0, z1, m);
                        double ym = (y0 + y1) / 2;
                        p.flaecheX(xi, y0, y1, z0, z1, ym > boden(zm) && ym < pr.dachkante() ? INNEN : DUNKEL);
                    }
                }
                fensterRahmen(seite);
                for (Tuer t : tueren)
                    tuer(t, seite);
            }
            // Boden, Decke, Licht
            if (dosto) {
                p.quader(-hw + 0.07, 0.35, -h + 4.2, hw - 0.07, 0.45, h - 4.2, BODEN);
                p.quader(-hw + 0.07, 1.15, zr, hw - 0.07, 1.25, -h + 4.2, BODEN);
                p.quader(-hw + 0.07, 1.15, h - 4.2, hw - 0.07, 1.25, zv, BODEN);
                p.quader(-hw + 0.07, 2.35, -h + 4.2, hw - 0.07, 2.45, h - 4.2, BODEN);
                p.flaecheY(2.34, -hw + 0.07, hw - 0.07, -h + 4.2, h - 4.2, DECKE);
                // Treppen
                for (int s = -1; s <= 1; s += 2) {
                    double zt = s * (h - 4.6);
                    for (int st = 0; st < 4; st++)
                        p.quader(-0.5, 0.45 + st * 0.2, zt - 0.2 + s * st * 0.25, 0.5, 0.65 + st * 0.2, zt + 0.2 + s * st * 0.25, BODEN);
                }
            } else {
                p.quader(-hw + 0.07, pr.boden() - 0.08, zr, hw - 0.07, pr.boden(), zv, BODEN);
            }
            p.flaecheY(pr.dachkante() - 0.02, -hw + 0.07, hw - 0.07, zr, zv, DECKE);
            if (l.innenlicht()) {
                p.leuchte(-0.18, pr.dachkante() - 0.07, zr + 0.6, 0.18, pr.dachkante() - 0.03, zv - 0.6, 0xFFF4DC);
                if (dosto)
                    p.leuchte(-0.18, 2.28, -h + 4.6, 0.18, 2.33, h - 4.6, 0xFFF4DC);
            } else {
                p.quader(-0.18, pr.dachkante() - 0.07, zr + 0.6, 0.18, pr.dachkante() - 0.03, zv - 0.6, 0x9A9C9E);
            }
            dach();
            if (!w.kabineVorn())
                stirnwand(zv, 1);
            if (!w.kabineHinten())
                stirnwand(zr, -1);
        }

        void fensterRahmen(int seite) {
            double x0 = seite * (hw - 0.08), x1 = seite * (hw + 0.006);
            double xa = Math.min(x0, x1), xb = Math.max(x0, x1);
            for (Band b : baender) {
                // Abschnitte zwischen Tueren
                List<double[]> stuecke = new ArrayList<>();
                stuecke.add(new double[] {Math.max(zr, b.z0), Math.min(zv, b.z1)});
                for (Tuer t : tueren) {
                    if (t.y1 <= b.yu || t.y0 >= b.yo)
                        continue;
                    List<double[]> neu = new ArrayList<>();
                    for (double[] s : stuecke) {
                        if (t.z1 <= s[0] || t.z0 >= s[1]) {
                            neu.add(s);
                            continue;
                        }
                        if (t.z0 > s[0])
                            neu.add(new double[] {s[0], t.z0});
                        if (t.z1 < s[1])
                            neu.add(new double[] {t.z1, s[1]});
                    }
                    stuecke = neu;
                }
                for (double[] s : stuecke) {
                    double len = s[1] - s[0];
                    if (len < 0.2)
                        continue;
                    int n = Math.max(1, (int) Math.round(len / 2.1));
                    double teil = len / n;
                    for (int k = 0; k <= n; k++) {
                        double zc = s[0] + k * teil;
                        double breite = (k == 0 || k == n) ? 0.12 : 0.09;
                        p.quader(xa, b.yu, zc - breite, xb, b.yo, zc + breite, RAHMEN);
                    }
                    p.quader(xa, b.yu - 0.05, s[0], xb, b.yu, s[1], RAHMEN);
                    p.quader(xa, b.yo, s[0], xb, b.yo + 0.05, s[1], RAHMEN);
                }
            }
        }

        void tuer(Tuer t, int seite) {
            boolean frei = seite > 0 ? l.tuerL() : l.tuerR();
            double o = frei ? l.tuer() : 0;
            double breite = t.z1 - t.z0;
            double halb = breite / 2;
            double raus = 0.02 + 0.07 * Math.min(1, o * 4);
            double x0 = seite * (hw + raus - 0.025), x1 = seite * (hw + raus + 0.025);
            double xa = Math.min(x0, x1), xb = Math.max(x0, x1);
            double schub = Math.max(0, o - 0.15) / 0.85 * halb * 0.98;
            int farbe = lack.tuer();
            for (int fluegel = 0; fluegel < 2; fluegel++) {
                double za = fluegel == 0 ? t.z0 - schub : t.z0 + halb + schub;
                double zb = za + halb;
                double fu = t.y0 + 0.95, fo = t.y1 - 0.22;
                p.quader(xa, t.y0, za, xb, fu, zb, farbe);
                p.quader(xa, fo, za, xb, t.y1, zb, farbe);
                p.quader(xa, fu, za, xb, fo, za + 0.07, farbe);
                p.quader(xa, fu, zb - 0.07, xb, fo, zb, farbe);
                p.flaecheX(seite * (hw + raus), fu, fo, za + 0.07, zb - 0.07, Pinsel.GLAS, p.licht, true);
                // Gummi in der Mitte
                p.quader(xa - 0.002, t.y0, fluegel == 0 ? zb - 0.03 : za, xb + 0.002, t.y1, fluegel == 0 ? zb : za + 0.03, RAHMEN);
            }
            // Rahmen der Oeffnung
            double ra = seite * (hw - 0.02), rb = seite * (hw + 0.012);
            double rxa = Math.min(ra, rb), rxb = Math.max(ra, rb);
            p.quader(rxa, t.y0, t.z0 - 0.08, rxb, t.y1 + 0.06, t.z0, RAHMEN);
            p.quader(rxa, t.y0, t.z1, rxb, t.y1 + 0.06, t.z1 + 0.08, RAHMEN);
            p.quader(rxa, t.y1, t.z0, rxb, t.y1 + 0.06, t.z1, RAHMEN);
            // Innere Laibung und Trittstufe
            p.quader(-hw + 0.07, t.y0 - 0.06, t.z0, hw - 0.07, t.y0, t.z1, 0x6B7077);
            // Tuerleuchte
            double lz = (t.z0 + t.z1) / 2;
            double lx0 = seite * (hw + 0.005), lx1 = seite * (hw + 0.04);
            if (o > 0.05)
                p.leuchte(Math.min(lx0, lx1), t.y1 + 0.1, lz - 0.08, Math.max(lx0, lx1), t.y1 + 0.18, lz + 0.08, 0x30FF50);
            else
                p.quader(Math.min(lx0, lx1), t.y1 + 0.1, lz - 0.08, Math.max(lx0, lx1), t.y1 + 0.18, lz + 0.08, 0x23402A);
        }

        void dach() {
            double yd = pr.dachkante(), yo = pr.dachOben();
            double ho = hw - (dosto ? 0.55 : 0.4);
            int d = lack.dach();
            p.viereck(p.fest, new double[] {-ho, yo, zr}, new double[] {ho, yo, zr}, new double[] {ho, yo, zv},
                new double[] {-ho, yo, zv}, Pinsel.argb(d), p.licht);
            for (int s = -1; s <= 1; s += 2)
                p.viereck(p.fest, new double[] {s * hw, yd, zr}, new double[] {s * hw, yd, zv},
                    new double[] {s * ho, yo, zv}, new double[] {s * ho, yo, zr}, Pinsel.argb(s > 0 ? d : d), p.licht);
            for (double z : new double[] {zr, zv})
                p.viereck(p.fest, new double[] {-hw, yd, z}, new double[] {hw, yd, z}, new double[] {ho, yo, z},
                    new double[] {-ho, yo, z}, Pinsel.argb(Pinsel.dunkler(d, 0.9f)), p.licht);
            // Regenrinne
            for (int s = -1; s <= 1; s += 2) {
                double xa = s * hw, xb = s * (hw + 0.04);
                p.quader(Math.min(xa, xb), yd - 0.05, zr, Math.max(xa, xb), yd + 0.02, zv, Pinsel.dunkler(d, 0.8f));
            }
        }

        void stirnwand(double z, int richtung) {
            double yu = yUnten(z);
            double yd = pr.dachkante();
            double innen = z - richtung * 0.07;
            p.flaecheZ(z, -hw, hw, yu, yd, haupt);
            p.flaecheZ(innen, -hw + 0.07, hw - 0.07, boden(z), yd, INNEN);
            double b0 = boden(z);
            // Uebergang mit Faltenbalg
            double laenge = typ.luecke / 2 + 0.03;
            if (tram) {
                p.quader(-hw + 0.12, yu + 0.05, Math.min(z, z + richtung * laenge), hw - 0.12, yd - 0.08,
                    Math.max(z, z + richtung * laenge), 0x2B2D30);
            } else if (!lok) {
                p.quader(-0.62, b0 - 0.05, Math.min(z, z + richtung * laenge), 0.62, b0 + 2.15,
                    Math.max(z, z + richtung * laenge), 0x232527);
                p.flaecheZ(z + richtung * 0.01, -0.5, 0.5, b0, b0 + 2.0, 0x55595F);
            }
        }

        // ---- Fahrwerk
        void drehgestelle() {
            for (int s = -1; s <= 1; s += 2) {
                double zc = s * w.abstand() / 2;
                double rad = tram ? 0.68 : 0.92;
                double achs = tram ? 0.9 : 1.25;
                p.quader(-1.05, 0.28, zc - achs - 0.45, 1.05, 0.62, zc + achs + 0.45, 0x2C2F33);
                p.quader(-0.9, 0.62, zc - 0.6, 0.9, Math.min(yUnten(zc), 0.95), zc + 0.6, 0x3A3D42);
                for (int a = -1; a <= 1; a += 2) {
                    double za = zc + a * achs;
                    for (int x = -1; x <= 1; x += 2) {
                        double xr = x * 0.72;
                        double x0 = Math.min(xr, xr + x * 0.12), x1 = Math.max(xr, xr + x * 0.12);
                        double r = rad / 2;
                        p.quader(x0, 0.02, za - r * 0.72, x1, rad - 0.02, za + r * 0.72, RAD);
                        p.quader(x0, r - r * 0.72, za - r, x1, r + r * 0.72, za + r, RAD);
                        p.quader(x0 + x * 0.03, r - 0.12, za - 0.12, x1 + x * 0.06, r + 0.12, za + 0.12, 0x8A8F96);
                    }
                    p.quader(-0.72, rad / 2 - 0.06, za - 0.06, 0.72, rad / 2 + 0.06, za + 0.06, 0x55585C);
                }
                // Federn
                for (int x = -1; x <= 1; x += 2)
                    p.quader(x * 0.95 - 0.12, 0.62, zc - 0.25, x * 0.95 + 0.12, 0.85, zc + 0.25, 0x6C2020);
            }
        }

        void unterflur() {
            double yu = pr.unterkante();
            if (yu < 0.5 || dosto)
                return;
            double frei = w.abstand() / 2 - 1.9;
            if (frei < 1)
                return;
            int c = 0x34373C;
            p.quader(-1.0, yu - 0.55, -frei, 1.0, yu, -frei * 0.3, c);
            p.quader(-0.8, yu - 0.45, -frei * 0.2, 0.9, yu, frei * 0.4, 0x3E4247);
            p.quader(-1.0, yu - 0.5, frei * 0.5, 0.6, yu, frei, c);
            if (typ.antrieb == ZugTyp.Antrieb.DIESEL)
                p.quader(0.2, yu - 0.6, -frei * 0.25, 1.1, yu - 0.05, frei * 0.35, 0x26292D);
            // Schuerze
            for (int s = -1; s <= 1; s += 2) {
                double x = s * (hw - 0.05);
                p.flaecheX(x, yu - 0.3, yu, -frei, frei, Pinsel.dunkler(lack.unten(), 0.55f));
            }
        }

        void sitze() {
            List<double[]> plan = Sitzplan.sitze(typ, w);
            int farbe = lack.sitz();
            for (double[] s : plan) {
                double x = s[0], y = s[1], z = s[2], blick = s[3];
                p.quader(x - 0.22, y - 0.12, z - 0.22, x + 0.22, y, z + 0.22, farbe);
                double zl = z - blick * 0.24;
                p.quader(x - 0.22, y, Math.min(zl, zl - blick * 0.08), x + 0.22, y + 0.62,
                    Math.max(zl, zl - blick * 0.08), Pinsel.dunkler(farbe, 0.85f));
                p.quader(x - 0.06, y - 0.5, z - 0.06, x + 0.06, y - 0.12, z + 0.06, 0x707479);
            }
            // Haltestangen an den Tueren
            for (Tuer t : tueren) {
                double zc = (t.z0 + t.z1) / 2;
                p.quader(-0.03, t.y0, zc - 0.03, 0.03, pr.dachkante(), zc + 0.03, 0xC8CCD0);
            }
        }

        void stromabnehmer() {
            stromabnehmerBei(tram ? 0 : (w.kabineVorn() ? zr + 3.5 : -1.5), l.buegelOben());
        }

        void stromabnehmerBei(double z, boolean oben) {
            double y = pr.dachOben();
            p.quader(-0.55, y, z - 0.9, 0.55, y + 0.12, z + 0.9, 0x5B6066);
            for (int s = -1; s <= 1; s += 2)
                p.quader(s * 0.45 - 0.07, y + 0.12, z - 0.07, s * 0.45 + 0.07, y + 0.3, z + 0.07, 0x9E2A2A);
            double hoehe = oben ? 1.55 : 0.32;
            double knieZ = z - 0.85 + (oben ? 0.35 : 0);
            double[] fuss = {0, y + 0.3, z + 0.6};
            double[] knie = {0, y + 0.3 + hoehe * 0.45, knieZ};
            double[] kopf = {0, y + 0.3 + hoehe, z + 0.05};
            for (int s = -1; s <= 1; s += 2) {
                double x = s * 0.35;
                p.stab(new double[] {x, fuss[1], fuss[2]}, new double[] {x * 0.6, knie[1], knie[2]}, 0.07, 0x6E737A);
                p.stab(new double[] {x * 0.6, knie[1], knie[2]}, new double[] {x * 0.2, kopf[1], kopf[2]}, 0.05, 0x6E737A);
            }
            p.quader(-0.95, kopf[1], kopf[2] - 0.06, 0.95, kopf[1] + 0.06, kopf[2] + 0.06, 0x2F3236);
            p.quader(-0.95, kopf[1] - 0.04, kopf[2] - 0.12, -0.8, kopf[1] + 0.02, kopf[2] + 0.12, 0x2F3236);
            p.quader(0.8, kopf[1] - 0.04, kopf[2] - 0.12, 0.95, kopf[1] + 0.02, kopf[2] + 0.12, 0x2F3236);
        }

        void dachaufbauten() {
            double y = pr.dachOben();
            int c = Pinsel.dunkler(lack.dach(), 0.85f);
            if (lok) {
                p.quader(-0.9, y - 0.05, -1.6, 0.9, y + 0.35, 1.6, c);
                return;
            }
            double laenge = Math.min(3.2, (zv - zr) * 0.18);
            if (!w.pantograph() || tram) {
                double z0 = tram ? (zv + zr) / 2 + 1.3 : zr + 2.5;
                p.quader(-0.85, y - 0.05, z0, 0.85, y + 0.4, z0 + laenge, c);
            }
            if (!tram) {
                double z1 = zv - 2.5 - laenge;
                p.quader(-0.85, y - 0.05, z1, 0.85, y + 0.4, z1 + laenge, c);
            }
            if (typ.antrieb == ZugTyp.Antrieb.DIESEL && (w.kabineVorn() || typ == ZugTyp.RS1)) {
                p.quader(0.3, y, -0.6, 0.7, y + 0.6, -0.2, 0x26292D);
            }
        }

        // ---- Fuehrerstand mit Bug, Lampen und Zielanzeige
        void kabine(int seite, PoseStack ps, MultiBufferSource puffer, Font font) {
            p.zSeite = seite;
            double zb = h - w.nase();
            double y0 = dosto ? 1.0 : pr.unterkante();
            double f1 = dosto ? 2.3 : pr.fensterUnten();
            double yd = pr.dachkante();
            int vorn = lok ? lack.front() : lack.front();
            int unten = lok ? 0x474C52 : lack.unten();
            Sektion[] s;
            Haut[] haut;
            int dachF = lack.dach();
            boolean frontAnzeige = !lok && w.art() != Bauart.ICE;
            double anzeigeYu, anzeigeYo;
            switch (w.art()) {
                case ICE -> {
                    s = new Sektion[] {
                        new Sektion(zb, hw, hw, y0, f1, yd),
                        new Sektion(zb + 1.2, hw * 0.98, hw * 0.88, y0 - 0.05, f1, yd - 0.15),
                        new Sektion(zb + 2.6, hw * 0.92, hw * 0.62, y0 - 0.1, f1 - 0.15, f1 + 0.3),
                        new Sektion(zb + 4.3, hw * 0.75, hw * 0.42, y0 - 0.15, f1 - 0.6, f1 - 0.3),
                        new Sektion(h, hw * 0.42, hw * 0.22, y0 - 0.1, f1 - 0.95, f1 - 0.8)};
                    haut = new Haut[] {
                        new Haut(vorn, vorn, true, dachF, false, DUNKEL),
                        new Haut(vorn, vorn, true, vorn, true, DUNKEL),
                        new Haut(vorn, vorn, false, vorn, false, DUNKEL),
                        new Haut(vorn, vorn, false, vorn, false, DUNKEL)};
                    anzeigeYu = anzeigeYo = 0;
                }
                case TALENT2 -> {
                    s = new Sektion[] {
                        new Sektion(zb, hw, hw, y0, f1, yd),
                        new Sektion(zb + 0.9, hw * 0.98, hw * 0.9, y0, f1, yd - 0.18),
                        new Sektion(h - 0.25, hw * 0.88, hw * 0.72, y0 + 0.1, f1 - 0.3, f1 + 0.45),
                        new Sektion(h, hw * 0.8, hw * 0.62, y0 + 0.2, f1 - 0.4, f1 + 0.2)};
                    haut = new Haut[] {
                        new Haut(vorn, vorn, true, dachF, false, DUNKEL),
                        new Haut(vorn, vorn, true, vorn, true, DUNKEL),
                        new Haut(vorn, vorn, true, vorn, true, DUNKEL)};
                    anzeigeYu = f1 - 0.15;
                    anzeigeYo = f1 + 0.12;
                }
                case T612 -> {
                    s = new Sektion[] {
                        new Sektion(zb, hw, hw, y0, f1, yd),
                        new Sektion(zb + 1.0, hw * 0.98, hw * 0.9, y0, f1, yd - 0.1),
                        new Sektion(h, hw * 0.86, hw * 0.7, y0 + 0.15, f1 - 0.15, f1 + 1.15)};
                    haut = new Haut[] {
                        new Haut(vorn, vorn, true, dachF, false, DUNKEL),
                        new Haut(vorn, vorn, true, vorn, true, DUNKEL)};
                    anzeigeYu = f1 + 0.45;
                    anzeigeYo = f1 + 0.72;
                }
                case RS1 -> {
                    s = new Sektion[] {
                        new Sektion(zb, hw, hw, y0, f1, yd),
                        new Sektion(h, hw * 0.97, hw * 0.93, y0 + 0.05, f1, yd - 0.15)};
                    haut = new Haut[] {new Haut(vorn, vorn, true, dachF, false, DUNKEL)};
                    anzeigeYu = yd - 0.55;
                    anzeigeYo = yd - 0.28;
                }
                case LOK146 -> {
                    s = new Sektion[] {
                        new Sektion(zb, hw, hw, y0, f1, yd),
                        new Sektion(h - 0.45, hw * 0.97, hw * 0.9, y0, f1, yd - 0.1),
                        new Sektion(h, hw * 0.95, hw * 0.8, y0 + 0.05, f1 - 0.05, f1 + 0.55)};
                    haut = new Haut[] {
                        new Haut(vorn, vorn, true, dachF, false, DUNKEL),
                        new Haut(vorn, vorn, true, vorn, true, DUNKEL)};
                    anzeigeYu = anzeigeYo = 0;
                }
                case DOSTO -> {
                    s = new Sektion[] {
                        new Sektion(zb, hw, hw, y0, f1, yd),
                        new Sektion(zb + 1.0, hw * 0.98, hw * 0.9, y0 + 0.02, f1, yd - 0.35),
                        new Sektion(h, hw * 0.9, hw * 0.78, y0 + 0.15, f1 - 0.25, f1 + 1.15)};
                    haut = new Haut[] {
                        new Haut(vorn, vorn, true, dachF, false, DUNKEL),
                        new Haut(vorn, vorn, true, vorn, true, DUNKEL)};
                    anzeigeYu = f1 + 0.35;
                    anzeigeYo = f1 + 0.6;
                }
                default -> {
                    s = new Sektion[] {
                        new Sektion(zb, hw, hw, y0, f1, yd),
                        new Sektion(h, hw * 0.95, hw * 0.9, y0 + 0.05, f1 - 0.1, yd - 0.15)};
                    haut = new Haut[] {new Haut(vorn, vorn, true, dachF, false, DUNKEL)};
                    anzeigeYu = yd - 0.6;
                    anzeigeYo = yd - 0.3;
                }
            }
            // Untere Bugkante in der Unterfarbe
            p.profil(s, haut, vorn, true, vorn);
            Sektion e = s[s.length - 1];
            p.quader(-e.hwU() - 0.01, e.yU(), h - 0.25, e.hwU() + 0.01, e.yU() + 0.5, h + 0.015, unten);
            // Kupplung und Schuerze
            p.quader(-0.25, 0.55, h - 0.1, 0.25, 0.85, h + 0.45, 0x26292D);
            p.quader(-e.hwU() * 0.9, y0 - 0.25, h - 0.6, e.hwU() * 0.9, y0 + 0.02, h - 0.05, 0x2F3236);
            // Lampen
            boolean weiss = seite > 0 ? l.weissVorn() : l.weissHinten();
            boolean rot = seite > 0 ? l.rotVorn() : l.rotHinten();
            double ly = e.yU() + 0.35;
            double lz0 = h - 0.02, lz1 = h + 0.03;
            for (int x = -1; x <= 1; x += 2) {
                double lx = x * e.hwU() * 0.62;
                if (weiss)
                    p.leuchte(lx - 0.16, ly - 0.08, lz0, lx + 0.16, ly + 0.08, lz1, 0xFFFBE8);
                else
                    p.quader(lx - 0.16, ly - 0.08, lz0, lx + 0.16, ly + 0.08, lz1, 0x6A6E73);
                double rx = x * e.hwU() * 0.38;
                if (rot)
                    p.leuchte(rx - 0.08, ly - 0.06, lz0, rx + 0.08, ly + 0.06, lz1, 0xFF1A10);
                else
                    p.quader(rx - 0.08, ly - 0.06, lz0, rx + 0.08, ly + 0.06, lz1, 0x4A1C1C);
            }
            double ty = e.yO() + (lok || w.art() == Bauart.ICE ? -0.02 : 0.05);
            if (w.art() == Bauart.ICE)
                ty = e.yG() + 0.25;
            if (weiss)
                p.leuchte(-0.12, ty - 0.07, lz0 - 0.02, 0.12, ty + 0.07, lz1, 0xFFFBE8);
            else
                p.quader(-0.12, ty - 0.07, lz0 - 0.02, 0.12, ty + 0.07, lz1, 0x6A6E73);
            // Fuehrerstand innen
            double fz = h - Sitzplan.fuehrerAbstand(w);
            double fb = dosto ? 1.25 : pr.boden();
            p.quader(-hw + 0.1, fb + 0.65, fz + 0.6, hw - 0.1, fb + 1.0, fz + 1.1, 0x2B2E33);
            p.leuchte(0.0, fb + 1.0, fz + 0.65, 0.6, fb + 1.02, fz + 0.95, 0x1E3A5A);
            p.quader(0.12, fb, fz - 0.3, 0.58, fb + 0.5, fz + 0.2, 0x3A3E44);
            p.quader(0.12, fb + 0.5, fz - 0.35, 0.58, fb + 1.2, fz - 0.25, 0x3A3E44);
            double wandZ = fz - 1.0;
            if (wandZ > zb - 2.5) {
                p.flaecheZ(wandZ, -hw + 0.07, hw - 0.07, fb, yd, INNEN);
                p.flaecheZ(wandZ + 0.005, -0.45, 0.45, fb, fb + 2.0, 0x8A8F96);
            }
            double bodenEnde = Math.min(h - 0.4, fz + 1.2);
            double bodenBreite = Math.min(hw - 0.1, s[1].hwU() - 0.1);
            p.flaecheY(fb, -bodenBreite, bodenBreite, zb, bodenEnde, BODEN);
            p.zSeite = 1;
            // Zielanzeige vorne
            if (frontAnzeige && anzeigeYo > anzeigeYu) {
                anzeigeYo = e.yO() - 0.06;
                anzeigeYu = anzeigeYo - 0.3;
                double breite = Math.min(e.hwO(), Pinsel.gurt(e)) * 1.5;
                double zAnz = seite * (h + 0.012);
                p.zSeite = 1;
                double za = Math.min(zAnz, zAnz + seite * 0.01), zz = Math.max(zAnz, zAnz + seite * 0.01);
                p.quader(-breite / 2, anzeigeYu, za, breite / 2, anzeigeYo, zz, 0x0A0B0C);
                text(p, ps, font, l.linie() + "  " + l.ziel(), 0, (anzeigeYu + anzeigeYo) / 2, zAnz + seite * 0.012,
                    seite > 0 ? 0 : 180, breite * 0.94, anzeigeYo - anzeigeYu, LED);
            }
        }

        void seitenanzeigen(PoseStack ps, MultiBufferSource puffer, Font font) {
            if (lok)
                return;
            String inhalt = l.linie() + "  " + l.ziel();
            double z;
            double y;
            if (tueren.isEmpty())
                return;
            Tuer t = tueren.get(0);
            z = t.z0 - 1.1;
            if (z < zr + 0.8)
                z = t.z1 + 1.1;
            if (dosto) {
                y = 3.85;
            } else {
                y = pr.fensterOben() - 0.18;
            }
            double breite = 1.5, hoehe = 0.26;
            for (int seite = -1; seite <= 1; seite += 2) {
                double x = seite * (hw + 0.008);
                double x2 = seite * (hw + 0.02);
                p.quader(Math.min(x, x2) - 0.0, y - hoehe / 2, z - breite / 2, Math.max(x, x2), y + hoehe / 2,
                    z + breite / 2, 0x0A0B0C);
                text(p, ps, font, inhalt, seite * (hw + 0.025), y, z, seite > 0 ? 90 : -90, breite * 0.94,
                    hoehe, w.art() == Bauart.ICE ? 0xFFFFFF : LED);
            }
        }
    }

    /** Leuchtschrift in Wagen-Koordinaten; Drehung um y so, dass die Schrift nach aussen lesbar ist. */
    static void text(Pinsel p, PoseStack ps, Font font, String text, double x, double y, double z,
                     float drehung, double maxBreite, double hoehe, int farbe) {
        if (text == null || text.isBlank() || font == null)
            return;
        int breite = Math.max(1, font.width(text));
        float skala = (float) Math.min(hoehe * 0.8 / 8.0, maxBreite / breite);
        ps.pushPose();
        ps.translate(x, y, z);
        ps.mulPose(Axis.YP.rotationDegrees(drehung));
        ps.scale(skala, -skala, skala);
        Matrix4f matrix = new Matrix4f(ps.last().pose());
        ps.popPose();
        MultiBufferSource puffer = p.puffer();
        p.spaeter.add(() -> font.drawInBatch(text, -breite / 2f, -4f, 0xFF000000 | farbe, false, matrix, puffer,
            Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT));
    }

    private Modell() {}
}
