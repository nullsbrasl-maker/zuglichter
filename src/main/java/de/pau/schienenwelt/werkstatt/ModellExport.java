package de.pau.schienenwelt.werkstatt;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPOutputStream;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import de.pau.schienenwelt.client.Modell;
import de.pau.schienenwelt.client.Pinsel;
import de.pau.schienenwelt.zug.WagenSpec;
import de.pau.schienenwelt.zug.ZugTyp;

/** Nur fuer den Build: gibt die Wagenmodelle als Flaechenliste aus, damit man sie pruefen kann. */
public final class ModellExport {
    static final class Sammler implements VertexConsumer {
        final List<float[]> ecken = new ArrayList<>();
        float[] aktuell;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            aktuell = new float[] {x, y, z, 0};
            ecken.add(aktuell);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            aktuell[3] = Float.intBitsToFloat((a << 24) | (r << 16) | (g << 8) | b);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }

    public static void main(String[] args) throws Exception {
        for (ZugTyp typ : ZugTyp.values()) {
            List<WagenSpec> wagen = typ.wagen(typ.standardWagen);
            List<Integer> auswahl = new ArrayList<>(List.of(0));
            if (wagen.size() > 2)
                auswahl.add(1);
            if (wagen.size() > 1 && typ == ZugTyp.BR146)
                auswahl.add(wagen.size() - 1);
            for (int idx : auswahl) {
                for (int tuer = 0; tuer < 2; tuer++) {
                    if (tuer == 1 && idx != 0)
                        continue;
                    Sammler s = new Sammler();
                    PoseStack ps = new PoseStack();
                    Pinsel p = new Pinsel(rt -> s, null, null);
                    p.pose = ps.last();
                    p.licht = 0xF000F0;
                    Modell.Lage lage = new Modell.Lage(tuer, true, true, true, false, false, true, true, true,
                        "RE 6", "Leipzig Hbf", false);
                    Modell.wagen(p, ps, null, null, typ, typ.lack(0), wagen.get(idx), lage);
                    p.abschliessen();
                    StringBuilder sb = new StringBuilder();
                    sb.append('[');
                    for (int i = 0; i + 3 < s.ecken.size(); i += 4) {
                        if (i > 0)
                            sb.append(',');
                        sb.append('[');
                        for (int k = 0; k < 4; k++) {
                            float[] e = s.ecken.get(i + k);
                            float ez = idx == wagen.size() - 1 && idx > 0 ? -e[2] : e[2];
                            sb.append(String.format(Locale.ROOT, "%.2f,%.2f,%.2f,", e[0], e[1], ez));
                        }
                        sb.append(Float.floatToRawIntBits(s.ecken.get(i)[3]) & 0xFFFFFFFFL).append(']');
                    }
                    sb.append(']');
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    try (GZIPOutputStream gz = new GZIPOutputStream(bos)) {
                        gz.write(sb.toString().getBytes());
                    }
                    String b64 = Base64.getEncoder().encodeToString(bos.toByteArray());
                    String name = typ.id + "_" + idx + (tuer == 1 ? "_offen" : "");
                    System.out.println("MODELL " + name + " " + (s.ecken.size() / 4) + " Flaechen");
                    for (int i = 0; i < b64.length(); i += 4000)
                        System.out.println("MDAT " + name + " " + b64.substring(i, Math.min(b64.length(), i + 4000)));
                }
            }
        }
    }
}
