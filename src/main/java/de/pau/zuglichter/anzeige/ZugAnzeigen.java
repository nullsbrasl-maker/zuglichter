package de.pau.zuglichter.anzeige;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;

import de.pau.zuglichter.Zuglichter;
import de.pau.zuglichter.ZugLichtSteuerung;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/** Anzeigen auf Zuegen: finden und mit dem Werkzeug anklicken. */
public final class ZugAnzeigen {

    public static UUID id(StructureBlockInfo info) {
        if (info == null || !(info.state().getBlock() instanceof AnzeigeBlock)
            || info.nbt() == null || !info.nbt().hasUUID("Id"))
            return null;
        return info.nbt().getUUID("Id");
    }

    public static List<UUID> sammeln(List<AbstractContraptionEntity> waggons) {
        List<UUID> ids = new ArrayList<>();
        for (AbstractContraptionEntity waggon : waggons) {
            if (waggon.getContraption() == null)
                continue;
            for (StructureBlockInfo info : waggon.getContraption().getBlocks().values()) {
                UUID id = info.state().getBlock() instanceof TafelBlock ? null : id(info);
                if (id != null && !ids.contains(id))
                    ids.add(id);
            }
        }
        return ids;
    }

    public static void anmelden() {
        MovingInteractionBehaviour verhalten = new MovingInteractionBehaviour() {
            @Override
            public boolean handlePlayerInteraction(Player player, InteractionHand hand, BlockPos localPos,
                                                   AbstractContraptionEntity waggon) {
                if (!player.getItemInHand(hand).is(Zuglichter.WERKZEUG.get()))
                    return false;
                if (player instanceof ServerPlayer spieler && waggon.getContraption() != null) {
                    StructureBlockInfo info = waggon.getContraption().getBlocks().get(localPos);
                    UUID id = id(info);
                    if (id != null && info.state().getBlock() instanceof TafelBlock)
                        AnzeigeServer.oeffnen(spieler, id, List.of(), ((TafelBlock) info.state().getBlock()).standard());
                    else if (id != null)
                        AnzeigeServer.oeffnen(spieler, id, sammeln(ZugLichtSteuerung.alleWaggons(waggon)));
                }
                return true;
            }
        };
        MovingInteractionBehaviour.REGISTRY.register(Zuglichter.ZIELANZEIGE.get(), verhalten);
        MovingInteractionBehaviour.REGISTRY.register(Zuglichter.ANKUNFTSTAFEL.get(), verhalten);
        MovingInteractionBehaviour.REGISTRY.register(Zuglichter.ABFAHRTSTAFEL.get(), verhalten);
    }

    private ZugAnzeigen() {}
}
