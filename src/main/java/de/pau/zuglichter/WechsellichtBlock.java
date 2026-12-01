package de.pau.zuglichter;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Weiss, wenn der Zug in Blickrichtung der Lampe faehrt, sonst rot. */
public class WechsellichtBlock extends LampenBlock {
    public static final BooleanProperty ROT = BooleanProperty.create("rot");

    public WechsellichtBlock(Properties properties) {
        super(LampenArt.WECHSEL, properties);
        registerDefaultState(defaultBlockState().setValue(ROT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ROT);
    }
}
