package de.pau.schienenwelt.strecke;

import de.pau.schienenwelt.Schienenwelt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** Geschwindigkeitstafel: gilt ab der Tafel in km/h. */
public class TempoBE extends StreckenBE {
    private int kmh = 80;

    public TempoBE(BlockPos pos, BlockState state) {
        super(Schienenwelt.TEMPO_BE.get(), pos, state);
    }

    public int kmh() {
        return kmh;
    }

    public void setzeKmh(int wert) {
        kmh = Math.max(10, Math.min(300, wert));
        geaendert();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Kmh", kmh);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Kmh"))
            kmh = tag.getInt("Kmh");
    }
}
