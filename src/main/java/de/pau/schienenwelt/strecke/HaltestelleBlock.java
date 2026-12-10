package de.pau.schienenwelt.strecke;

import de.pau.schienenwelt.Netz;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.PacketDistributor;

/** Bahnhofsschild: Rechtsklick oeffnet die Namenseingabe. Zuege sagen den Namen an. */
public class HaltestelleBlock extends Streckenblock implements EntityBlock {
    private static final VoxelShape FORM = Block.box(6, 0, 6, 10, 16, 10);

    public HaltestelleBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer spieler && level.getBlockEntity(pos) instanceof HaltestelleBE halt)
            PacketDistributor.sendToPlayer(spieler, new Netz.HaltEditor(pos, halt.name()));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FORM;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HaltestelleBE(pos, state);
    }
}
