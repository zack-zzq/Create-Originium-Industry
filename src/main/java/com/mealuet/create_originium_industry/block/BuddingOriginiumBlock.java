package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AmethystBlock;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.BuddingAmethystBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nullable;

/** A geode wall grows crystals independently of airborne factory dust. */
public final class BuddingOriginiumBlock extends AmethystBlock {
    public static final MapCodec<BuddingOriginiumBlock> CODEC = simpleCodec(BuddingOriginiumBlock::new);

    public BuddingOriginiumBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<BuddingOriginiumBlock> codec() {
        return CODEC;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(BuddingAmethystBlock.GROWTH_CHANCE) != 0) return;
        Direction face = Direction.getRandom(random);
        BlockPos target = pos.relative(face);
        if (!level.hasChunkAt(target) || level.isOutsideBuildHeight(target)
                || !level.getWorldBorder().isWithinBounds(target)) return;
        BlockState bud = nextStage(level.getBlockState(target), face);
        if (bud != null && bud.canSurvive(level, target)) level.setBlockAndUpdate(target, bud);
    }

    /** One stage per attempt. Only a bud rooted on this face belongs to this source. */
    @Nullable
    public static BlockState nextStage(BlockState current, Direction face) {
        AmethystClusterBlock next;
        if (BuddingAmethystBlock.canClusterGrowAtState(current)) {
            next = COIBlocks.SMALL_ORIGINIUM_BUD.get();
        } else if (current.getBlock() instanceof AmethystClusterBlock
                && current.getValue(AmethystClusterBlock.FACING) == face) {
            if (COIBlocks.SMALL_ORIGINIUM_BUD.has(current)) next = COIBlocks.MEDIUM_ORIGINIUM_BUD.get();
            else if (COIBlocks.MEDIUM_ORIGINIUM_BUD.has(current)) next = COIBlocks.LARGE_ORIGINIUM_BUD.get();
            else if (COIBlocks.LARGE_ORIGINIUM_BUD.has(current)) next = COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.get();
            else return null;
        } else {
            return null;
        }
        return next.defaultBlockState().setValue(AmethystClusterBlock.FACING, face)
                .setValue(AmethystClusterBlock.WATERLOGGED, current.getFluidState().is(Fluids.WATER));
    }
}
