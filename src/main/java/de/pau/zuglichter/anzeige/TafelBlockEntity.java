package de.pau.zuglichter.anzeige;

import de.pau.zuglichter.Zuglichter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class TafelBlockEntity extends AnzeigeBlockEntity {
    public TafelBlockEntity(BlockPos pos, BlockState state) {
        super(Zuglichter.TAFEL_TYP.get(), pos, state);
    }
}
