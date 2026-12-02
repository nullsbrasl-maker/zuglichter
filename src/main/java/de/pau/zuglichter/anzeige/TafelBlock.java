package de.pau.zuglichter.anzeige;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.Block;

/** Ankunftstafel: zeigt, welche Bahn als naechstes einfaehrt. Inhalt wird wie bei der Zielanzeige bearbeitet. */
public class TafelBlock extends AnzeigeBlock {
    public static final Anzeige STANDARD_INHALT =
        new Anzeige("Ankunft", "", "", 0x1230C8, 0xFFFFFF, 0xFFA838, 4, Anzeige.NORMAL);

    public static final Anzeige ABFAHRT_INHALT =
        new Anzeige("Abfahrt", "", "", 0x1230C8, 0xFFFFFF, 0xFFA838, 4, Anzeige.NORMAL);

    private final boolean abfahrt;

    public TafelBlock(Properties properties, boolean abfahrt) {
        super(properties);
        this.abfahrt = abfahrt;
    }

    public boolean istAbfahrt() {
        return abfahrt;
    }

    @Override
    public Anzeige standard() {
        return abfahrt ? ABFAHRT_INHALT : STANDARD_INHALT;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TafelBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> Block.box(0, 0, 0, 16, 16, 3);
            case WEST -> Block.box(13, 0, 0, 16, 16, 16);
            case EAST -> Block.box(0, 0, 0, 3, 16, 16);
            default -> Block.box(0, 0, 13, 16, 16, 16);
        };
    }
}
