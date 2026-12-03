package de.pau.zuglichter.tuer;

/** Bauart einer Zugtuer. */
public enum TuerArt {
    /** Ein Fluegel gleitet zur Seite (ICE, Regionalzug). */
    SCHIEBEN_EINSEITIG,
    /** Zwei Fluegel gleiten auseinander (Strassenbahn, S-Bahn). */
    SCHIEBEN_BEIDSEITIG,
    /** Fluegel schwingt nach aussen (Pendeltuer). */
    SCHWENKEN
}
