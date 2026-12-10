package de.pau.schienenwelt.client;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import de.pau.schienenwelt.strecke.HaltestelleBE;
import de.pau.schienenwelt.strecke.SignalBE;
import de.pau.schienenwelt.strecke.SignalBlock;
import de.pau.schienenwelt.strecke.Streckenblock;
import de.pau.schienenwelt.strecke.TempoBE;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Leuchtende Signallampe, Zahl auf der Geschwindigkeitstafel und Bahnhofsschild. */
public final class StreckenRenderer {

    static void drehen(PoseStack ps, BlockState state) {
        Direction f = state.hasProperty(Streckenblock.FACING) ? state.getValue(Streckenblock.FACING) : Direction.NORTH;
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-f.toYRot()));
    }

    static void rechteck(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, float z, int argb, int licht) {
        vc.addVertex(m, x0, y0, z).setColor(argb).setLight(licht);
        vc.addVertex(m, x1, y0, z).setColor(argb).setLight(licht);
        vc.addVertex(m, x1, y1, z).setColor(argb).setLight(licht);
        vc.addVertex(m, x0, y1, z).setColor(argb).setLight(licht);
    }

    /** Lampe des Ks-Signals: Rot fuer Halt, Gruen fuer Fahrt. */
    public static class Signal implements BlockEntityRenderer<SignalBE> {
        public Signal(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(SignalBE be, float pt, PoseStack ps, MultiBufferSource puffer, int licht, int overlay) {
            BlockState s = be.getBlockState();
            if (!(s.getBlock() instanceof SignalBlock))
                return;
            boolean fahrt = s.getValue(SignalBlock.FAHRT);
            ps.pushPose();
            drehen(ps, s);
            VertexConsumer vc = puffer.getBuffer(RenderType.textBackground());
            Matrix4f m = ps.last().pose();
            float z = 0.5f - 5.5f / 16f + 0.004f;
            float yc = fahrt ? 10.5f / 16f : 13f / 16f;
            int farbe = fahrt ? 0xFF2BFF6A : 0xFFFF2A1A;
            rechteck(vc, m, -1.6f / 16f, yc - 1.6f / 16f, 1.6f / 16f, yc + 1.6f / 16f, z, farbe, LightTexture.FULL_BRIGHT);
            rechteck(vc, m, -2.4f / 16f, yc - 2.4f / 16f, 2.4f / 16f, yc + 2.4f / 16f, z - 0.001f,
                (farbe & 0x00FFFFFF) | 0x50000000, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }
    }

    /** Lf-7-Tafel: zeigt die Geschwindigkeit geteilt durch 10, wie beim Vorbild. */
    public static class Tempo implements BlockEntityRenderer<TempoBE> {
        private final Font font;

        public Tempo(BlockEntityRendererProvider.Context ctx) {
            this.font = ctx.getFont();
        }

        @Override
        public void render(TempoBE be, float pt, PoseStack ps, MultiBufferSource puffer, int licht, int overlay) {
            int kmh = be.kmh();
            String text = kmh % 10 == 0 ? String.valueOf(kmh / 10) : String.valueOf(kmh);
            ps.pushPose();
            drehen(ps, be.getBlockState());
            float z = 0.5f - 6f / 16f + 0.005f;
            ps.translate(0, 11.2f / 16f, z);
            int b = font.width(text);
            float skala = Math.min(0.045f, 0.62f / Math.max(1, b));
            ps.scale(skala, -skala, skala);
            font.drawInBatch(text, -b / 2f, -3.5f, 0xFF111111, false, ps.last().pose(), puffer,
                Font.DisplayMode.POLYGON_OFFSET, 0, licht);
            ps.popPose();
        }
    }

    /** Blaues Stationsschild mit weisser Schrift, beidseitig, breiter als der Block. */
    public static class Halt implements BlockEntityRenderer<HaltestelleBE> {
        private final Font font;

        public Halt(BlockEntityRendererProvider.Context ctx) {
            this.font = ctx.getFont();
        }

        @Override
        public void render(HaltestelleBE be, float pt, PoseStack ps, MultiBufferSource puffer, int licht, int overlay) {
            String name = be.name();
            int b = font.width(name);
            float skala = 0.032f;
            float breite = Math.max(1.2f, Math.min(6f, b * skala + 0.5f));
            if (b * skala > breite - 0.3f)
                skala = (breite - 0.3f) / b;
            float y0 = 1.0f, y1 = 1.55f;
            ps.pushPose();
            drehen(ps, be.getBlockState());
            for (int seite = 0; seite < 2; seite++) {
                ps.pushPose();
                if (seite == 1)
                    ps.mulPose(Axis.YP.rotationDegrees(180));
                Matrix4f m = ps.last().pose();
                VertexConsumer vc = puffer.getBuffer(RenderType.textBackground());
                rechteck(vc, m, -breite / 2 - 0.04f, y0 - 0.04f, breite / 2 + 0.04f, y1 + 0.04f, 0.045f, 0xFFE5E7EB, licht);
                rechteck(vc, m, -breite / 2, y0, breite / 2, y1, 0.05f, 0xFF1C3F94, LightTexture.FULL_BRIGHT);
                ps.translate(0, (y0 + y1) / 2, 0.056f);
                ps.scale(skala, -skala, skala);
                font.drawInBatch(name, -b / 2f, -4f, 0xFFFFFFFF, false, ps.last().pose(), puffer,
                    Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
                ps.popPose();
            }
            // Stangen zum Schild
            ps.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(HaltestelleBE be) {
            return new AABB(be.getBlockPos()).inflate(3.5, 1.5, 3.5);
        }

        @Override
        public int getViewDistance() {
            return 128;
        }
    }

    private StreckenRenderer() {}
}
