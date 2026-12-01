package de.pau.zuglichter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Flache Lampe, die an einer Blockseite sitzt. Der Block ist nicht klebrig:
 * Create nimmt ihn nur dann mit in den Zug, wenn er mit Super Glue verklebt ist.
 */
public class LampenBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final EnumProperty<LichtModus> MODUS = EnumProperty.create("modus", LichtModus.class);

    private final LampenArt art;

    public LampenBlock(LampenArt art, Properties properties) {
        super(properties);
        this.art = art;
        registerDefaultState(stateDefinition.any()
            .setValue(FACING, Direction.NORTH)
            .setValue(MODUS, LichtModus.AUS));
    }

    public LampenArt art() {
        return art;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MODUS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case UP -> Block.box(4, 0, 4, 12, 3, 12);
            case DOWN -> Block.box(4, 13, 4, 12, 16, 12);
            case NORTH -> Block.box(4, 4, 13, 12, 12, 16);
            case SOUTH -> Block.box(4, 4, 0, 12, 12, 3);
            case WEST -> Block.box(13, 4, 4, 16, 12, 12);
            case EAST -> Block.box(0, 4, 4, 3, 12, 12);
        };
    }

    /** Rechtsklick mit leerer Hand schaltet eine einzelne, noch nicht montierte Lampe. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!level.isClientSide) {
            LichtModus neu = state.getValue(MODUS) == LichtModus.AUS ? LichtModus.AN : LichtModus.AUS;
            level.setBlock(pos, state.setValue(MODUS, neu), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.4f,
                neu == LichtModus.AN ? 1.4f : 1.0f);
        }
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
