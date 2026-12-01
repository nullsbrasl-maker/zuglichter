package de.pau.zuglichter;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/** Sound-Auswahl eines Zuges. */
public record Einstellungen(int hornTief, int hornHoch, int abfahrt, boolean autoAbfahrt, int lautstaerke) {
    public static final Einstellungen STANDARD = new Einstellungen(0, 0, 0, true, 1);
    /** Reichweite = 16 Bloecke mal dieser Wert. */
    private static final float[] PEGEL = {1.5f, 3f, 6f};

    public static final StreamCodec<ByteBuf, Einstellungen> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, Einstellungen::hornTief,
        ByteBufCodecs.VAR_INT, Einstellungen::hornHoch,
        ByteBufCodecs.VAR_INT, Einstellungen::abfahrt,
        ByteBufCodecs.BOOL, Einstellungen::autoAbfahrt,
        ByteBufCodecs.VAR_INT, Einstellungen::lautstaerke,
        Einstellungen::new);

    /** Werte vom Client oder aus der Welt auf gueltige Bereiche begrenzen. */
    public Einstellungen geprueft() {
        return new Einstellungen(
            Mth.clamp(hornTief, 0, ZugSounds.HOERNER.size() - 1),
            Mth.clamp(hornHoch, 0, ZugSounds.HOERNER.size() - 1),
            Mth.clamp(abfahrt, 0, ZugSounds.ABFAHRTEN.size() - 1),
            autoAbfahrt,
            Mth.clamp(lautstaerke, 0, PEGEL.length - 1));
    }

    public float pegel() {
        return PEGEL[Mth.clamp(lautstaerke, 0, PEGEL.length - 1)];
    }

    public CompoundTag speichern() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("HornTief", hornTief);
        tag.putInt("HornHoch", hornHoch);
        tag.putInt("Abfahrt", abfahrt);
        tag.putBoolean("AutoAbfahrt", autoAbfahrt);
        tag.putInt("Lautstaerke", lautstaerke);
        return tag;
    }

    public static Einstellungen laden(CompoundTag tag) {
        return new Einstellungen(tag.getInt("HornTief"), tag.getInt("HornHoch"), tag.getInt("Abfahrt"),
            tag.getBoolean("AutoAbfahrt"), tag.getInt("Lautstaerke")).geprueft();
    }
}
