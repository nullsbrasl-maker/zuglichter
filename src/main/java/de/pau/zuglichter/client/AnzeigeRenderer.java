package de.pau.zuglichter.client;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import de.pau.zuglichter.anzeige.Anzeige;
import de.pau.zuglichter.anzeige.AnkunftLayout;
import de.pau.zuglichter.anzeige.AnzeigeBlock;
import de.pau.zuglichter.anzeige.AnzeigeBlockEntity;
import de.pau.zuglichter.anzeige.AnzeigeLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

/** Zeichnet die leuchtende Tafel. Create ruft das auch fuer Anzeigen auf Zuegen auf. */
public class AnzeigeRenderer implements BlockEntityRenderer<AnzeigeBlockEntity> {
    /** Eine Layout-Einheit in Bloecken: 12 Einheiten sind ein halber Block. */
    private static final float EINHEIT = 0.5f / AnzeigeLayout.HOEHE;
    private final Font schrift;

    private final boolean tafel;

    public AnzeigeRenderer(BlockEntityRendererProvider.Context kontext, boolean tafel) {
        this.schrift = kontext.getFont();
        this.tafel = tafel;
    }

    @Override
    public void render(AnzeigeBlockEntity tafel, float anteil, PoseStack pose, MultiBufferSource puffer,
                       int licht, int overlay) {
        Anzeige anzeige = AnzeigeCache.hole(tafel.id(), tafel.getBlockState().getBlock() instanceof AnzeigeBlock b ? b.standard() : Anzeige.STANDARD);
        Minecraft mc = Minecraft.getInstance();
        long zeit = mc.level == null ? 0 : mc.level.getGameTime();

        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(-tafel.getBlockState().getValue(AnzeigeBlock.FACING).toYRot()));
        // Knapp vor die Vorderseite des flachen Gehaeuses
        pose.translate(-anzeige.breite() / 2f, this.tafel ? 0.5f : 0.25f, -0.5f + 3 / 16f + 0.004f);
        pose.scale(EINHEIT, -EINHEIT, EINHEIT);

        AnzeigeLayout.Maler maler = new AnzeigeLayout.Maler() {
                @Override
                public void flaeche(float x0, float y0, float x1, float y1, int argb, int ebene) {
                    VertexConsumer ecken = puffer.getBuffer(RenderType.textBackground());
                    Matrix4f matrix = pose.last().pose();
                    float z = ebene * 0.08f;
                    ecke(ecken, matrix, x0, y0, z, argb);
                    ecke(ecken, matrix, x0, y1, z, argb);
                    ecke(ecken, matrix, x1, y1, z, argb);
                    ecke(ecken, matrix, x1, y0, z, argb);
                }

                @Override
                public void text(String text, float x, float y, float breiteSkala, float hoeheSkala, int argb) {
                    pose.pushPose();
                    pose.translate(x, y, 0.18f);
                    pose.scale(breiteSkala, hoeheSkala, 1);
                    schrift.drawInBatch(text, 0, 0, argb, false, pose.last().pose(), puffer,
                        Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
                    pose.popPose();
                }
            };
        if (this.tafel)
            AnkunftLayout.zeichnen(anzeige, AnkunftCache.liste(), AnkunftCache.sekundenSeitStand(), zeit,
                tafel.getBlockState().getBlock() instanceof de.pau.zuglichter.anzeige.TafelBlock t && t.istAbfahrt(), uhrzeit(mc),
                schrift::width, schrift::plainSubstrByWidth, maler);
        else
            AnzeigeLayout.zeichnen(anzeige, zeit, schrift::width, schrift::plainSubstrByWidth, maler);
        pose.popPose();
    }

    /** Minecraft-Tageszeit als Uhrzeit: Tick 0 ist 6:00 Uhr. */
    private static String uhrzeit(Minecraft mc) {
        long tag = mc.level == null ? 0 : mc.level.getDayTime() % 24000;
        int minuten = (int) ((tag + 6000) % 24000 * 60 / 1000);
        return String.format("%02d:%02d", minuten / 60 % 24, minuten % 60);
    }

    private static void ecke(VertexConsumer ecken, Matrix4f matrix, float x, float y, float z, int argb) {
        ecken.addVertex(matrix, x, y, z).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
    }

    @Override
    public AABB getRenderBoundingBox(AnzeigeBlockEntity tafel) {
        return new AABB(tafel.getBlockPos()).inflate(Anzeige.MAX_BREITE / 2.0);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
