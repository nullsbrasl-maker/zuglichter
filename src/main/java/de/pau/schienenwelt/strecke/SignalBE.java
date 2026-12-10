package de.pau.schienenwelt.strecke;

import de.pau.schienenwelt.Schienenwelt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class SignalBE extends StreckenBE {
    public SignalBE(BlockPos pos, BlockState state) {
        super(Schienenwelt.SIGNAL_BE.get(), pos, state);
    }
}
