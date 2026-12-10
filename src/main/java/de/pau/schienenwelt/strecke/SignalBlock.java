package de.pau.schienenwelt.strecke;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Ks-Signal: Rechtsklick schaltet Halt/Fahrt, Redstone-Strom schaltet auf Fahrt. */
public class SignalBlock extends Streckenblock implements EntityBlock {
    public static final BooleanProperty FAHRT = BooleanProperty.create("fahrt");
    public static final BooleanProperty STROM = BooleanProperty.create("strom");
    private static final VoxelShape FORM = Block.box(5, 0, 5, 11, 16, 11);

    public SignalBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FAHRT, false).setValue(STROM, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FAHRT, STROM);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean strom = context.getLevel().hasNeighborSignal(context.getClickedPos());
        return super.getStateForPlacement(context).setValue(STROM, strom).setValue(FAHRT, strom);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!level.isClientSide) {
            boolean fahrt = !state.getValue(FAHRT);
            level.setBlock(pos, state.setValue(FAHRT, fahrt), 3);
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5f, fahrt ? 0.7f : 0.5f);
            player.displayClientMessage(Component.translatable(fahrt ? "schienenwelt.signal.fahrt"
                : "schienenwelt.signal.halt"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos von,
                                   boolean kolben) {
        if (level.isClientSide)
            return;
        boolean strom = level.hasNeighborSignal(pos);
        if (strom != state.getValue(STROM))
            level.setBlock(pos, state.setValue(STROM, strom).setValue(FAHRT, strom), 3);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FORM;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SignalBE(pos, state);
    }
}
