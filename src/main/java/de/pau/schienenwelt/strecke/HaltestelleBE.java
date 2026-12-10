package de.pau.schienenwelt.strecke;

import de.pau.schienenwelt.Schienenwelt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** Bahnhofsschild mit Stationsname. */
public class HaltestelleBE extends StreckenBE {
    private String name = "Bahnhof";

    public HaltestelleBE(BlockPos pos, BlockState state) {
        super(Schienenwelt.HALT_BE.get(), pos, state);
    }

    public String name() {
        return name;
    }

    public void setzeName(String neu) {
        String n = neu == null ? "" : neu.strip();
        if (n.length() > 40)
            n = n.substring(0, 40);
        name = n.isEmpty() ? "Bahnhof" : n;
        geaendert();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Name", name);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Name"))
            name = tag.getString("Name");
    }
}
