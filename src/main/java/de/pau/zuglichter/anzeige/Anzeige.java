package de.pau.zuglichter.anzeige;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/** Inhalt einer Zielanzeige. Farben sind RGB-Werte. */
public record Anzeige(String linie, String ziel, String zusatz, int linienFarbe, int nummerFarbe,
                      int zielFarbe, int breite, int effekt) {
    public static final int MAX_BREITE = 6;
    public static final int NORMAL = 0;
    public static final int BLINKEN = 1;
    public static final int WECHSEL = 2;

    public static final Anzeige STANDARD =
        new Anzeige("12", "Gohlis-Nord", "", 0x1230C8, 0xFFFFFF, 0xFFA838, 3, NORMAL);

    public static final StreamCodec<ByteBuf, Anzeige> CODEC = StreamCodec.of(
        (puffer, a) -> {
            ByteBufCodecs.STRING_UTF8.encode(puffer, a.linie);
            ByteBufCodecs.STRING_UTF8.encode(puffer, a.ziel);
            ByteBufCodecs.STRING_UTF8.encode(puffer, a.zusatz);
            puffer.writeInt(a.linienFarbe);
            puffer.writeInt(a.nummerFarbe);
            puffer.writeInt(a.zielFarbe);
            puffer.writeByte(a.breite);
            puffer.writeByte(a.effekt);
        },
        puffer -> new Anzeige(
            ByteBufCodecs.STRING_UTF8.decode(puffer),
            ByteBufCodecs.STRING_UTF8.decode(puffer),
            ByteBufCodecs.STRING_UTF8.decode(puffer),
            puffer.readInt(), puffer.readInt(), puffer.readInt(),
            puffer.readByte(), puffer.readByte()));

    public Anzeige geprueft() {
        return new Anzeige(kurz(linie, 12), kurz(ziel, 48), kurz(zusatz, 48),
            linienFarbe & 0xFFFFFF, nummerFarbe & 0xFFFFFF, zielFarbe & 0xFFFFFF,
            Mth.clamp(breite, 1, MAX_BREITE), Mth.clamp(effekt, NORMAL, WECHSEL));
    }

    private static String kurz(String text, int laenge) {
        if (text == null)
            return "";
        // Keine Formatierungszeichen zulassen
        String sauber = text.replace("§", "");
        return sauber.length() > laenge ? sauber.substring(0, laenge) : sauber;
    }

    public CompoundTag speichern() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Linie", linie);
        tag.putString("Ziel", ziel);
        tag.putString("Zusatz", zusatz);
        tag.putInt("LinienFarbe", linienFarbe);
        tag.putInt("NummerFarbe", nummerFarbe);
        tag.putInt("ZielFarbe", zielFarbe);
        tag.putInt("Breite", breite);
        tag.putInt("Effekt", effekt);
        return tag;
    }

    public static Anzeige laden(CompoundTag tag) {
        return new Anzeige(tag.getString("Linie"), tag.getString("Ziel"), tag.getString("Zusatz"),
            tag.getInt("LinienFarbe"), tag.getInt("NummerFarbe"), tag.getInt("ZielFarbe"),
            tag.getInt("Breite"), tag.getInt("Effekt")).geprueft();
    }
}
