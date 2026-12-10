package de.pau.schienenwelt.strecke;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Prellbock am Gleisende (Zuege halten ohnehin am Ende der Schienen). */
public class PrellbockBlock extends Streckenblock {
    private static final VoxelShape FORM = Block.box(1, 0, 1, 15, 14, 15);

    public PrellbockBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FORM;
    }
}
