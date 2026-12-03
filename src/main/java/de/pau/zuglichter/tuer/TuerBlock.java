package de.pau.zuglichter.tuer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Eine Tuer, die sich per Taste, Rechtsklick und am Bahnhof automatisch oeffnet, auch an fahrenden Zuegen. */
public class TuerBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OFFEN = BlockStateProperties.OPEN;

    private final TuerArt art;

    public TuerBlock(TuerArt art, Properties properties) {
        super(properties);
        this.art = art;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OFFEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OFFEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    /** Ein Rechteck in Blockrichtung NORD (x0, z0, x1, z1 in 1/16) auf die Blickrichtung drehen. */
    private static VoxelShape drehen(Direction d, double x0, double z0, double x1, double z1) {
        return switch (d) {
            case EAST -> Block.box(16 - z1, 0, x0, 16 - z0, 16, x1);
            case SOUTH -> Block.box(16 - x1, 0, 16 - z1, 16 - x0, 16, 16 - z0);
            case WEST -> Block.box(z0, 0, 16 - x1, z1, 16, 16 - x0);
            default -> Block.box(x0, 0, z0, x1, 16, z1);
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction d = state.getValue(FACING);
        if (!state.getValue(OFFEN))
            return drehen(d, 0, 6, 16, 10);
        return switch (art) {
            case SCHIEBEN_EINSEITIG -> drehen(d, 0, 6, 4, 10);
            case SCHIEBEN_BEIDSEITIG -> Shapes.or(drehen(d, 0, 6, 3, 10), drehen(d, 13, 6, 16, 10));
            case SCHWENKEN -> drehen(d, 0, 6, 4, 16);
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        boolean offen = !state.getValue(OFFEN);
        level.setBlock(pos, state.setValue(OFFEN, offen), Block.UPDATE_ALL);
        level.playSound(null, pos, offen ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
            SoundSource.BLOCKS, 0.8f, 1.1f);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }
}
