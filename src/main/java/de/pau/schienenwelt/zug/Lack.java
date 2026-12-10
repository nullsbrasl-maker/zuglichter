package de.pau.schienenwelt.zug;

/** Lackierung eines Zuges (alle Farben als 0xRRGGBB). */
public record Lack(String name, int haupt, int streifen, int unten, int tuer, int front, int dach, int sitz) {}
