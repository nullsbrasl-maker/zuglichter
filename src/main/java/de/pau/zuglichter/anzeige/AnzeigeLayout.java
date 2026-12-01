package de.pau.zuglichter.anzeige;

import java.util.function.ToIntFunction;
import java.util.function.BiFunction;

/**
 * Anordnung der Anzeige in einem Raster: 12 Einheiten hoch, 24 je Blockbreite.
 * Wird in der Welt und fuer die Vorschau im Editor benutzt.
 */
public final class AnzeigeLayout {
    public static final int HOEHE = 12;
    public static final int JE_BLOCK = 24;

    public interface Maler {
        /** Ebene 0 ist der Hintergrund, 1 liegt darueber. */
        void flaeche(float x0, float y0, float x1, float y1, int argb, int ebene);

        void text(String text, float x, float y, float breiteSkala, float hoeheSkala, int argb);
    }

    /**
     * @param textBreite misst einen Text in Schrift-Pixeln
     * @param kuerzen    schneidet einen Text auf eine Breite in Schrift-Pixeln ab
     * @param zeit       Spielzeit in Ticks fuer Blinken, Wechsel und Lauftext
     */
    public static void zeichnen(Anzeige a, long zeit, ToIntFunction<String> textBreite,
                                BiFunction<String, Integer, String> kuerzen, Maler maler) {
        float breite = a.breite() * JE_BLOCK;
        maler.flaeche(0, 0, breite, HOEHE, 0xFF050608, 0);

        float links = 1;
        if (!a.linie().isEmpty()) {
            int nummer = textBreite.applyAsInt(a.linie());
            float kasten = Math.min(Math.max(15, nummer + 5), breite - 2);
            maler.flaeche(1, 1, 1 + kasten, HOEHE - 1, 0xFF000000 | a.linienFarbe(), 1);
            float skala = Math.min(1f, (kasten - 2) / Math.max(1, nummer));
            maler.text(a.linie(), 1 + (kasten - nummer * skala) / 2f + 0.5f, 2.5f, skala, 1f,
                0xFF000000 | a.nummerFarbe());
            links = 1 + kasten + 2;
        }
        float platz = breite - links - 1;
        if (platz < 6)
            return;

        int farbe = 0xFF000000 | a.zielFarbe();
        if (a.effekt() == Anzeige.BLINKEN && zeit / 10 % 2 != 0)
            return;
        boolean hatZusatz = !a.zusatz().isEmpty();
        if (a.effekt() == Anzeige.WECHSEL && hatZusatz) {
            zeile(zeit / 60 % 2 == 0 ? a.ziel() : a.zusatz(), links, 2.5f, platz, 1f, farbe, zeit,
                textBreite, kuerzen, maler);
        } else if (hatZusatz) {
            zeile(a.ziel(), links, 1.2f, platz, 0.65f, farbe, zeit, textBreite, kuerzen, maler);
            zeile(a.zusatz(), links, 6.4f, platz, 0.55f, farbe, zeit, textBreite, kuerzen, maler);
        } else {
            zeile(a.ziel(), links, 2.5f, platz, 1f, farbe, zeit, textBreite, kuerzen, maler);
        }
    }

    /** Zu lange Texte werden erst schmaler und laufen dann als Lauftext durch. */
    private static void zeile(String text, float x, float y, float platz, float skala, int farbe, long zeit,
                              ToIntFunction<String> textBreite, BiFunction<String, Integer, String> kuerzen,
                              Maler maler) {
        if (text.isEmpty())
            return;
        int laenge = textBreite.applyAsInt(text);
        float schmal = Math.min(skala, platz / Math.max(1, laenge));
        if (schmal >= skala * 0.7f) {
            maler.text(text, x + (platz - laenge * schmal) / 2f, y, schmal, skala, farbe);
            return;
        }
        String band = text + "   ";
        int start = (int) (zeit / 4 % band.length());
        String sichtbar = kuerzen.apply((band + band + band).substring(start), (int) (platz / (skala * 0.8f)));
        maler.text(sichtbar, x, y, skala * 0.8f, skala, farbe);
    }

    private AnzeigeLayout() {}
}
