package de.pau.zuglichter;

public enum LampenArt {
    FRONT, SCHLUSS, WECHSEL, BLINKER, BREMS, INNEN;

    /** Wird mit der Zuglicht-Taste geschaltet. */
    public boolean istZuglicht() {
        return this == FRONT || this == SCHLUSS || this == WECHSEL;
    }

    public int helligkeit(LichtModus modus) {
        if (modus == LichtModus.AUS)
            return 0;
        if (this == BLINKER)
            return 5;
        if (this == SCHLUSS || this == BREMS)
            return 7;
        if (this == INNEN)
            return 15;
        return modus == LichtModus.FERN ? 15 : 13;
    }
}
