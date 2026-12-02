package de.pau.zuglichter.anzeige;

import java.util.UUID;

import de.pau.zuglichter.Zuglichter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Speichert nur eine feste ID. Der Inhalt liegt in {@link AnzeigeSpeicher}. Dadurch kann er auch
 * geaendert werden, waehrend die Anzeige Teil eines fahrenden Zuges ist.
 */
public class AnzeigeBlockEntity extends BlockEntity {
    private UUID id;

    public AnzeigeBlockEntity(BlockPos pos, BlockState state) {
        this(Zuglichter.ANZEIGE_TYP.get(), pos, state);
    }

    protected AnzeigeBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> typ, BlockPos pos, BlockState state) {
        super(typ, pos, state);
    }

    public UUID id() {
        return id;
    }

    /** Nur auf dem Server aufrufen. */
    public UUID sicherId() {
        if (id == null) {
            id = UUID.randomUUID();
            setChanged();
            if (level != null)
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        return id;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide)
            sicherId();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (id != null)
            tag.putUUID("Id", id);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasUUID("Id"))
            id = tag.getUUID("Id");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
