package de.pau.zuglichter.anzeige;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.ToIntFunction;

/** Raster der Ankunftstafel: 24 Einheiten hoch (ein Block), 24 je Blockbreite. */
public final class AnkunftLayout {
    public static final int HOEHE = 24;
    private static final int ZEILEN = 3;
    private static final float SKALA = 0.62f;

    public static void zeichnen(Anzeige a, List<AnkunftServer.Eintrag> alle, float sekundenSeitStand, long zeit, boolean abfahrt, String uhr,
                                ToIntFunction<String> textBreite, BiFunction<String, Integer, String> kuerzen,
                                AnzeigeLayout.Maler maler) {
        float w = a.breite() * AnzeigeLayout.JE_BLOCK;
        maler.flaeche(0, 0, w, HOEHE, 0xFF050608, 0);
        maler.flaeche(0, 0, w, 7, 0xFF000000 | a.linienFarbe(), 1);
        String titel = a.linie().isEmpty() ? (abfahrt ? "Abfahrt" : "Ankunft") : a.linie();
        if (!a.ziel().isEmpty())
            titel += "  " + a.ziel();
        float ub = textBreite.applyAsInt(uhr) * 0.75f;
        maler.text(kuerzen.apply(titel, (int) ((w - ub - 8) / 0.75f)), 2, 0.6f, 0.75f, 0.75f, 0xFF000000 | a.nummerFarbe());
        maler.text(uhr, w - ub - 2, 0.6f, 0.75f, 0.75f, 0xFF000000 | a.nummerFarbe());

        List<AnkunftServer.Eintrag> meine = new ArrayList<>();
        for (AnkunftServer.Eintrag e : alle)
            if (a.ziel().isEmpty() || e.station().equalsIgnoreCase(a.ziel()))
                meine.add(e);
        int farbe = 0xFF000000 | a.zielFarbe();
        if (meine.isEmpty()) {
            maler.text("Keine Bahn in Sicht", 2, 9.5f, SKALA, SKALA, 0xFF808890);
            return;
        }
        for (int i = 0; i < Math.min(ZEILEN, meine.size()); i++) {
            AnkunftServer.Eintrag e = meine.get(i);
            float y = 8.2f + i * 5.3f;
            float x = 2;
            if (!e.linie().isEmpty()) {
                float nb = Math.min(10, textBreite.applyAsInt(e.linie()) * SKALA + 2);
                maler.flaeche(1, y - 0.4f, 1 + nb + 1, y + 5.2f, 0xFF000000 | a.linienFarbe(), 1);
                maler.text(e.linie(), 2, y, Math.min(SKALA, (nb) / Math.max(1, textBreite.applyAsInt(e.linie()))), SKALA,
                    0xFF000000 | a.nummerFarbe());
                x = 1 + nb + 3;
            }
            int sek = Math.max(0, e.eta() - (int) sekundenSeitStand);
            String zeitText;
            int zeitFarbe = farbe;
            if (e.halt()) {
                zeitText = abfahrt ? "Einsteigen" : "hält";
                zeitFarbe = 0xFF60E070;
            } else if (e.eta() < 0) {
                zeitText = "wartet";
                zeitFarbe = 0xFF808890;
            } else if (sek <= 15) {
                zeitText = abfahrt ? "gleich" : "fährt ein";
                if (zeit / 10 % 2 == 0)
                    zeitFarbe = 0xFFFFFFFF;
            } else if (sek < 60) {
                zeitText = (abfahrt ? "in " : "") + sek + " Sek";
            } else {
                zeitText = (abfahrt ? "in " : "") + (sek + 30) / 60 + " Min";
            }
            float zb = textBreite.applyAsInt(zeitText) * SKALA;
            maler.text(zeitText, w - zb - 2, y, SKALA, SKALA, zeitFarbe);
            String ziel = e.ziel().isEmpty() ? e.station() : e.ziel();
            String sichtbar = kuerzen.apply(ziel, (int) ((w - x - zb - 5) / SKALA));
            maler.text(sichtbar, x, y, SKALA, SKALA, farbe);
        }
    }

    private AnkunftLayout() {}
}
