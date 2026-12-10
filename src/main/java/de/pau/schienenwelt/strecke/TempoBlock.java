package de.pau.schienenwelt.strecke;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Geschwindigkeitstafel: Rechtsklick +10 km/h, Schleichen + Rechtsklick -10 km/h. */
public class TempoBlock extends Streckenblock implements EntityBlock {
    private static final VoxelShape FORM = Block.box(4, 0, 4, 12, 16, 12);

    public TempoBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TempoBE tafel) {
            int neu = tafel.kmh() + (player.isShiftKeyDown() ? -10 : 10);
            if (neu > 300)
                neu = 10;
            if (neu < 10)
                neu = 300;
            tafel.setzeKmh(neu);
            level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.3f, 1.2f);
            player.displayClientMessage(Component.translatable("schienenwelt.tempo.gesetzt", neu), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FORM;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TempoBE(pos, state);
    }
}
