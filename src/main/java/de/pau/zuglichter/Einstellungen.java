package de.pau.zuglichter;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/** Sound-Auswahl eines Zuges. */
public record Einstellungen(String hornTief, String hornHoch, String abfahrt, String klingel,
                            boolean autoAbfahrt, int lautstaerke) {
    public static final Einstellungen STANDARD =
        new Einstellungen("lok", "lok", "tuerpiepen", "glocke", true, 1);
    /** Reichweite = 16 Bloecke mal dieser Wert. */
    private static final float[] PEGEL = {1.5f, 3f, 6f};

    public static final StreamCodec<ByteBuf, Einstellungen> CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8, Einstellungen::hornTief,
        ByteBufCodecs.STRING_UTF8, Einstellungen::hornHoch,
        ByteBufCodecs.STRING_UTF8, Einstellungen::abfahrt,
        ByteBufCodecs.STRING_UTF8, Einstellungen::klingel,
        ByteBufCodecs.BOOL, Einstellungen::autoAbfahrt,
        ByteBufCodecs.VAR_INT, Einstellungen::lautstaerke,
        Einstellungen::new);

    public String wahl(KlangArt art) {
        return switch (art) {
            case HORN_TIEF -> hornTief;
            case HORN_HOCH -> hornHoch;
            case ABFAHRT -> abfahrt;
            case KLINGEL -> klingel;
        };
    }

    /** Werte vom Client oder aus der Welt auf gueltige Bereiche begrenzen. */
    public Einstellungen geprueft() {
        return new Einstellungen(
            KlangArt.HORN_TIEF.geprueft(hornTief),
            KlangArt.HORN_HOCH.geprueft(hornHoch),
            KlangArt.ABFAHRT.geprueft(abfahrt),
            KlangArt.KLINGEL.geprueft(klingel),
            autoAbfahrt,
            Mth.clamp(lautstaerke, 0, PEGEL.length - 1));
    }

    public float pegel() {
        return PEGEL[Mth.clamp(lautstaerke, 0, PEGEL.length - 1)];
    }

    public CompoundTag speichern() {
        CompoundTag tag = new CompoundTag();
        tag.putString("HornTief", hornTief);
        tag.putString("HornHoch", hornHoch);
        tag.putString("Abfahrt", abfahrt);
        tag.putString("Klingel", klingel);
        tag.putBoolean("AutoAbfahrt", autoAbfahrt);
        tag.putInt("Lautstaerke", lautstaerke);
        return tag;
    }

    public static Einstellungen laden(CompoundTag tag) {
        return new Einstellungen(
            lesen(tag, "HornTief", KlangArt.HORN_TIEF),
            lesen(tag, "HornHoch", KlangArt.HORN_HOCH),
            lesen(tag, "Abfahrt", KlangArt.ABFAHRT),
            tag.getString("Klingel"),
            tag.getBoolean("AutoAbfahrt"), tag.getInt("Lautstaerke")).geprueft();
    }

    /** Version 1.3.0 hat Nummern gespeichert, ab 1.3.5 sind es Namen. */
    private static String lesen(CompoundTag tag, String feld, KlangArt art) {
        if (tag.contains(feld, Tag.TAG_STRING))
            return tag.getString(feld);
        return art.eingebaut().get(Math.floorMod(tag.getInt(feld), art.eingebaut().size()));
    }
}
