package de.pau.schienenwelt.client;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import de.pau.schienenwelt.Schienenwelt;
import de.pau.schienenwelt.zug.Lack;
import de.pau.schienenwelt.zug.WagenSpec;
import de.pau.schienenwelt.zug.Wagenlage;
import de.pau.schienenwelt.zug.Zug;
import de.pau.schienenwelt.zug.ZugTyp;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Zeichnet alle Wagen eines Zuges an ihren Drehgestellen. */
public class ZugRenderer extends EntityRenderer<Zug> {
    public static final ResourceLocation WEISS =
        ResourceLocation.fromNamespaceAndPath(Schienenwelt.MODID, "textures/entity/weiss.png");
    private final Font font;

    public ZugRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.font = ctx.getFont();
        this.shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(Zug zug) {
        return WEISS;
    }

    @Override
    public void render(Zug zug, float gier, float anteil, PoseStack ps, MultiBufferSource puffer, int licht) {
        double[] st = zug.standInterpoliert(anteil);
        List<WagenSpec> wagen = zug.wagen();
        if (st == null || st.length < wagen.size() * Wagenlage.PRO_WAGEN || zug.level() == null)
            return;
        double ex = Mth.lerp(anteil, zug.xo, zug.getX());
        double ey = Mth.lerp(anteil, zug.yo, zug.getY());
        double ez = Mth.lerp(anteil, zug.zo, zug.getZ());
        ZugTyp typ = zug.typ();
        Lack lack = zug.lack();
        int ende = zug.aktivesEnde();
        boolean lichtAn = zug.hat(Zug.B_LICHT);
        boolean vorneFuehrt = ende != 1;
        boolean innen = lichtAn || !zug.getPassengers().isEmpty();
        boolean buegel = typ.elektrisch() && (ende >= 0 || zug.geschwindigkeit() > 0.1f);
        float tuer = Mth.lerp(anteil, zug.tuerAnimAlt, zug.tuerAnim);
        boolean tuerL = zug.hat(Zug.B_TUER_L);
        boolean tuerR = zug.hat(Zug.B_TUER_R);
        Pinsel p = new Pinsel(puffer, RenderType.entityCutoutNoCull(WEISS), RenderType.entityTranslucent(WEISS));
        for (int i = 0; i < wagen.size(); i++) {
            WagenSpec w = wagen.get(i);
            double[] l = Wagenlage.lage(st, i);
            boolean erster = i == 0, letzter = i == wagen.size() - 1;
            Modell.Lage lage = new Modell.Lage(tuer, tuerL, tuerR,
                lichtAn && erster && vorneFuehrt, lichtAn && erster && !vorneFuehrt,
                lichtAn && letzter && !vorneFuehrt, lichtAn && letzter && vorneFuehrt,
                innen, buegel, zug.linie(), zug.ziel(), zug.hat(Zug.B_BREMST));
            BlockPos hell = BlockPos.containing(l[0], l[1] + 2.2, l[2]);
            p.licht = LevelRenderer.getLightColor(zug.level(), hell);
            ps.pushPose();
            ps.translate(l[0] - ex, l[1] - ey, l[2] - ez);
            ps.mulPose(Axis.YP.rotation((float) l[3]));
            ps.mulPose(Axis.XP.rotation((float) -l[4]));
            p.pose = ps.last();
            p.zSeite = 1;
            Modell.wagen(p, ps, puffer, font, typ, lack, w, lage);
            ps.popPose();
        }
        p.abschliessen();
        super.render(zug, gier, anteil, ps, puffer, licht);
    }

    @Override
    protected boolean shouldShowName(Zug zug) {
        return false;
    }
}
