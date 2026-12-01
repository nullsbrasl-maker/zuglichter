package de.pau.zuglichter;

public enum LampenArt {
    FRONT, SCHLUSS, WECHSEL;

    public int helligkeit(LichtModus modus) {
        if (modus == LichtModus.AUS)
            return 0;
        if (this == SCHLUSS)
            return 7;
        return modus == LichtModus.FERN ? 15 : 13;
    }
}
