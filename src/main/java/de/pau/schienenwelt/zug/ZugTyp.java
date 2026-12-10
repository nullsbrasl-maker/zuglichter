package de.pau.schienenwelt.zug;

import java.util.ArrayList;
import java.util.List;

/** Alle fahrbaren Zuege mit Fahrdynamik, Wagenreihung und Lackierungen. */
public enum ZugTyp {
    BR612("br612", "BR 612 RegioSwinger", Antrieb.DIESEL, 160, 0.85, 1.0, 1.5, "diesel", 2, 4, 2, 0.8,
        List.of(
            new Lack("DB Regio", 0xEC0016, 0xEC0016, 0xC9CED4, 0xE6E9EC, 0xEC0016, 0x7F858C, 0x2B4A8C),
            new Lack("Vogtland Grün", 0x2E8B3A, 0x2E8B3A, 0xEDEFF0, 0xEDEFF0, 0x2E8B3A, 0x7F858C, 0x3A5F3F),
            new Lack("Weiß-Blau", 0xF2F3F4, 0x1455C0, 0xF2F3F4, 0x1455C0, 0xF2F3F4, 0x8A9096, 0x1F3E7A))),
    ICE4("ice4", "ICE 4 (BR 412)", Antrieb.ICE, 250, 0.55, 1.0, 1.4, "ezug", 4, 13, 7, 0.8,
        List.of(
            new Lack("Fernverkehr", 0xF4F5F6, 0xEC0016, 0xF4F5F6, 0xF4F5F6, 0xF4F5F6, 0xC4C9CE, 0x6E7680),
            new Lack("Grüner Streifen", 0xF4F5F6, 0x3AAA35, 0xF4F5F6, 0xF4F5F6, 0xF4F5F6, 0xC4C9CE, 0x6E7680),
            new Lack("Nachtblau", 0xF4F5F6, 0x1A2D6B, 0xF4F5F6, 0xF4F5F6, 0xF4F5F6, 0xC4C9CE, 0x3A4D8B))),
    TALENT2("talent2", "Talent 2 (BR 1442)", Antrieb.ELEKTRO, 160, 1.0, 1.1, 1.6, "ezug", 3, 6, 3, 0.5,
        List.of(
            new Lack("S-Bahn Rot", 0xEC0016, 0xEC0016, 0xC9CED4, 0xD7DCE1, 0xEC0016, 0x80868D, 0x2B4A8C),
            new Lack("Weiß-Grün", 0xF2F3F4, 0x2E9A48, 0x2E9A48, 0x2E9A48, 0xF2F3F4, 0x8A9096, 0x2F6B3C),
            new Lack("Weiß-Gelb", 0xF2F3F4, 0xF2B800, 0xF2B800, 0xF2B800, 0xF2F3F4, 0x8A9096, 0x555B66))),
    RS1("rs1", "Regio-Shuttle RS1 (BR 650)", Antrieb.DIESEL, 120, 1.0, 1.1, 1.6, "diesel", 1, 3, 1, 0.8,
        List.of(
            new Lack("DB Regio", 0xEC0016, 0xEC0016, 0xC9CED4, 0xE6E9EC, 0xEC0016, 0x7F858C, 0x2B4A8C),
            new Lack("Erzgebirge", 0xF0F1F2, 0x2D7D3A, 0x2D7D3A, 0x2D7D3A, 0xF0F1F2, 0x8A9096, 0x3A5F3F),
            new Lack("Gelb", 0xF2C200, 0x30343A, 0x30343A, 0x30343A, 0xF2C200, 0x7F858C, 0x6B3A2A))),
    BR146("br146", "BR 146 + Doppelstockwagen", Antrieb.LOK, 160, 0.5, 0.9, 1.3, "lok", 2, 7, 4, 0.9,
        List.of(
            new Lack("DB Regio", 0xE8EBEE, 0xEC0016, 0xEC0016, 0xEC0016, 0xEC0016, 0x8A9096, 0x2B4A8C),
            new Lack("Ganz Rot", 0xEC0016, 0xC9CED4, 0xC9CED4, 0xE6E9EC, 0xEC0016, 0x7F858C, 0x2B4A8C),
            new Lack("Mitteldeutschland", 0xF2F3F4, 0x3C8DDC, 0x3C8DDC, 0x3C8DDC, 0x1D5FA8, 0x8A9096, 0x1F3E7A))),
    TRAM("tram", "Straßenbahn NGT", Antrieb.TRAM, 70, 1.2, 1.3, 2.6, "tram", 3, 5, 3, 0.25,
        List.of(
            new Lack("Gelb", 0xF5C518, 0xF5C518, 0xF2F3F4, 0x30343A, 0xF5C518, 0x8A9096, 0x30343A),
            new Lack("Weiß-Blau", 0xF2F3F4, 0x1E4FA0, 0x1E4FA0, 0x1E4FA0, 0xF2F3F4, 0x8A9096, 0x1E4FA0),
            new Lack("Rot-Weiß", 0xD8232A, 0xD8232A, 0xF2F3F4, 0xF2F3F4, 0xD8232A, 0x8A9096, 0x30343A)));

    public enum Antrieb { DIESEL, ELEKTRO, ICE, LOK, TRAM }

    /** Wagenkasten-Querschnitt. Alle Hoehen ab Schienenoberkante. */
    public record Profil(double breite, double unterkante, double boden, double fensterUnten, double fensterOben,
                         double dachkante, double dachOben) {}

    public static final Profil P_REGIO = new Profil(2.9, 0.95, 1.25, 2.05, 3.15, 3.7, 4.15);
    public static final Profil P_ICE = new Profil(2.85, 0.9, 1.25, 2.0, 3.0, 3.6, 3.95);
    public static final Profil P_TALENT = new Profil(2.85, 0.65, 0.85, 1.75, 2.95, 3.55, 3.95);
    public static final Profil P_RS1 = new Profil(2.9, 0.55, 0.7, 1.6, 2.75, 3.3, 3.65);
    public static final Profil P_LOK = new Profil(3.0, 1.15, 1.3, 2.6, 3.35, 3.75, 4.2);
    public static final Profil P_DOSTO = new Profil(2.8, 0.35, 0.45, 1.25, 2.05, 4.1, 4.6);
    public static final Profil P_TRAM = new Profil(2.4, 0.3, 0.38, 1.1, 2.45, 2.85, 3.25);

    public final String id;
    public final String anzeigename;
    public final Antrieb antrieb;
    public final double vmaxKmh;
    /** Anfahrbeschleunigung, Betriebsbremse, Schnellbremse in m/s². */
    public final double beschleunigung;
    public final double bremse;
    public final double schnellbremse;
    public final String horn;
    public final int minWagen;
    public final int maxWagen;
    public final int standardWagen;
    /** Abstand zwischen zwei Wagenkaesten in Bloecken. */
    public final double luecke;
    public final List<Lack> lacke;

    ZugTyp(String id, String anzeigename, Antrieb antrieb, double vmaxKmh, double beschleunigung, double bremse,
           double schnellbremse, String horn, int minWagen, int maxWagen, int standardWagen, double luecke,
           List<Lack> lacke) {
        this.id = id;
        this.anzeigename = anzeigename;
        this.antrieb = antrieb;
        this.vmaxKmh = vmaxKmh;
        this.beschleunigung = beschleunigung;
        this.bremse = bremse;
        this.schnellbremse = schnellbremse;
        this.horn = horn;
        this.minWagen = minWagen;
        this.maxWagen = maxWagen;
        this.standardWagen = standardWagen;
        this.luecke = luecke;
        this.lacke = lacke;
    }

    public static ZugTyp vonId(String id) {
        for (ZugTyp t : values())
            if (t.id.equals(id))
                return t;
        return BR612;
    }

    public int wagenBegrenzt(int n) {
        int w = Math.max(minWagen, Math.min(maxWagen, n));
        if (this == BR612 && w % 2 == 1)
            w = w + 1 > maxWagen ? w - 1 : w + 1;
        return w;
    }

    /** Naechste waehlbare Wagenzahl (fuer das Durchschalten am Item). */
    public int naechsteWagenzahl(int n) {
        int schritt = this == BR612 ? 2 : 1;
        int w = wagenBegrenzt(n) + schritt;
        return w > maxWagen ? minWagen : w;
    }

    public Lack lack(int nr) {
        return lacke.get(Math.floorMod(nr, lacke.size()));
    }

    public boolean elektrisch() {
        return antrieb != Antrieb.DIESEL;
    }

    /** Wagenreihung von vorne (Wagen 0, Kopf bei +z) nach hinten. */
    public List<WagenSpec> wagen(int anzahl) {
        int n = wagenBegrenzt(anzahl);
        List<WagenSpec> liste = new ArrayList<>();
        switch (this) {
            case BR612 -> {
                // Zwei- oder mehr Teile: je ein Kopf vorne und hinten, dazwischen Mittelwagen (Doppeltraktion)
                for (int i = 0; i < n; i++) {
                    boolean vorn = i % 2 == 0;
                    liste.add(new WagenSpec(WagenSpec.Bauart.T612, 22, 15, vorn, !vorn));
                }
            }
            case ICE4 -> {
                liste.add(new WagenSpec(WagenSpec.Bauart.ICE, 26, 18, true, false));
                for (int i = 1; i < n - 1; i++)
                    liste.add(new WagenSpec(WagenSpec.Bauart.ICE, 24, 17, false, false));
                liste.add(new WagenSpec(WagenSpec.Bauart.ICE, 26, 18, false, true));
            }
            case TALENT2 -> {
                liste.add(new WagenSpec(WagenSpec.Bauart.TALENT2, 19, 12, true, false));
                for (int i = 1; i < n - 1; i++)
                    liste.add(new WagenSpec(WagenSpec.Bauart.TALENT2, 16, 10, false, false));
                liste.add(new WagenSpec(WagenSpec.Bauart.TALENT2, 19, 12, false, true));
            }
            case RS1 -> {
                for (int i = 0; i < n; i++)
                    liste.add(new WagenSpec(WagenSpec.Bauart.RS1, 21, 13, true, true));
            }
            case BR146 -> {
                liste.add(new WagenSpec(WagenSpec.Bauart.LOK146, 17, 10, true, true));
                for (int i = 1; i < n - 1; i++)
                    liste.add(new WagenSpec(WagenSpec.Bauart.DOSTO, 24, 17, false, false));
                liste.add(new WagenSpec(WagenSpec.Bauart.DOSTO, 24, 17, false, true));
            }
            case TRAM -> {
                liste.add(new WagenSpec(WagenSpec.Bauart.TRAM, 11, 6, true, false));
                for (int i = 1; i < n - 1; i++)
                    liste.add(new WagenSpec(WagenSpec.Bauart.TRAM, 8, 4, false, false));
                liste.add(new WagenSpec(WagenSpec.Bauart.TRAM, 11, 6, false, true));
            }
        }
        return liste;
    }

    public Profil profil(WagenSpec.Bauart art) {
        return switch (art) {
            case T612 -> P_REGIO;
            case ICE -> P_ICE;
            case TALENT2 -> P_TALENT;
            case RS1 -> P_RS1;
            case LOK146 -> P_LOK;
            case DOSTO -> P_DOSTO;
            case TRAM -> P_TRAM;
        };
    }
}
