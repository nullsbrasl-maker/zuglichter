package de.pau.zuglichter;

import java.util.List;

/** Die vier Sound-Sorten. Jede hat eingebaute Sounds und einen Ordner fuer eigene. */
public enum KlangArt {
    HORN_TIEF("horn_tief", List.of("lok", "ezug", "diesel", "tram")),
    HORN_HOCH("horn_hoch", List.of("lok", "ezug", "diesel", "tram")),
    ABFAHRT("abfahrt", List.of("tuerpiepen", "gong", "pfiff", "doppelton")),
    KLINGEL("klingel", List.of("glocke"));

    /** Vorsilbe, an der man eigene Sounds erkennt. */
    public static final String EIGEN = "eigen:";
    /** Namensraum der Sounds aus dem Ordner. */
    public static final String RAUM = "zuglichter_eigen";

    private final String ordner;
    private final List<String> eingebaut;

    KlangArt(String ordner, List<String> eingebaut) {
        this.ordner = ordner;
        this.eingebaut = eingebaut;
    }

    public String ordner() {
        return ordner;
    }

    public List<String> eingebaut() {
        return eingebaut;
    }

    public String standard() {
        return eingebaut.get(0);
    }

    public boolean istHorn() {
        return this == HORN_TIEF || this == HORN_HOCH;
    }

    /** Ungueltige Namen werden durch den Standard ersetzt. */
    public String geprueft(String id) {
        if (eingebaut.contains(id) || id.matches(EIGEN + "[a-z0-9_]{1,48}"))
            return id;
        return standard();
    }
}
