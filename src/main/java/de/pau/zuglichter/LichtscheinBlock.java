package de.pau.zuglichter;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Unsichtbares Licht vor dem Zug. Verschwindet von selbst, sobald es nicht mehr
 * erneuert wird, auch nach einem Neustart (der geplante Tick wird mitgespeichert).
 */
public class LichtscheinBlock extends Block {
    private static final int DAUER = 6;
    private static final Map<GlobalPos, Long> ABLAUF = new HashMap<>();

    public LichtscheinBlock(Properties properties) {
        super(properties);
    }

    public static void setzen(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos))
            return;
        BlockState vorhanden = level.getBlockState(pos);
        boolean schonDa = vorhanden.is(Zuglichter.LICHTSCHEIN.get());
        if (!schonDa && !vorhanden.is(Blocks.AIR))
            return;
        ABLAUF.put(GlobalPos.of(level.dimension(), pos.immutable()), level.getGameTime() + DAUER);
        if (!schonDa) {
            level.setBlock(pos, Zuglichter.LICHTSCHEIN.get().defaultBlockState(), Block.UPDATE_ALL);
            level.scheduleTick(pos, Zuglichter.LICHTSCHEIN.get(), DAUER);
        }
    }

    public static void vergessen() {
        ABLAUF.clear();
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        GlobalPos schluessel = GlobalPos.of(level.dimension(), pos.immutable());
        Long ende = ABLAUF.get(schluessel);
        if (ende != null && ende > level.getGameTime()) {
            level.scheduleTick(pos, this, (int) (ende - level.getGameTime()));
            return;
        }
        ABLAUF.remove(schluessel);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }
}
