package de.pau.schienenwelt.zug;

/**
 * Ein Wagen im Zug. Laenge und Drehgestell-Abstand in Bloecken. Wagen-lokal zeigt +z nach vorne
 * (Richtung Wagen 0), +x nach links, +y nach oben.
 */
public record WagenSpec(Bauart art, double laenge, double abstand, boolean kabineVorn, boolean kabineHinten) {
    public enum Bauart { T612, ICE, TALENT2, RS1, LOK146, DOSTO, TRAM }

    /** Tuermitten entlang des Wagens (lokales z). */
    public double[] tueren() {
        double h = laenge / 2;
        return switch (art) {
            case T612 -> kabineVorn ? new double[] {-h + 3.2} : new double[] {h - 3.2};
            case ICE -> kabineVorn ? new double[] {h - 7.5, -h + 2.2}
                : kabineHinten ? new double[] {-h + 7.5, h - 2.2}
                : new double[] {h - 2.2, -h + 2.2};
            case TALENT2 -> kabineVorn ? new double[] {h - 5.5, -h + 3.0}
                : kabineHinten ? new double[] {-h + 5.5, h - 3.0}
                : new double[] {h - 3.5, -h + 3.5};
            case RS1 -> new double[] {2.0, -2.0};
            case LOK146 -> new double[0];
            case DOSTO -> kabineHinten ? new double[] {h - 2.3, -h + 6.5} : new double[] {h - 2.3, -h + 2.3};
            case TRAM -> kabineVorn ? new double[] {h - 3.0, -h + 1.6}
                : kabineHinten ? new double[] {-h + 3.0, h - 1.6}
                : new double[] {0};
        };
    }

    public double tuerBreite() {
        return art == Bauart.TRAM ? 1.3 : art == Bauart.ICE ? 1.0 : 1.3;
    }

    public boolean pantograph() {
        return switch (art) {
            case ICE -> !kabineVorn && !kabineHinten;
            case TALENT2 -> kabineVorn;
            case LOK146 -> true;
            case TRAM -> !kabineVorn && !kabineHinten;
            default -> false;
        };
    }

    /** Laenge des Fuehrerstands-Bugs. */
    public double nase() {
        return switch (art) {
            case ICE -> 5.5;
            case TALENT2 -> 2.6;
            case T612 -> 2.4;
            case RS1 -> 1.4;
            case LOK146 -> 1.6;
            case DOSTO -> 2.2;
            case TRAM -> 1.4;
        };
    }
}
