package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.Oridust;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.oridust.internal.CrystalClusterGrowth;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The four seeded growth columns may fall anywhere in the test chunk. */
final class CrystalPlot implements AutoCloseable {
    final ServerLevel level;
    final Player player;
    final ChunkPos chunk;
    final BlockPos[] sites = new BlockPos[4];
    final BlockPos site;
    private BlockPos supply;
    private final Map<ChunkPos, Integer> original = new HashMap<>();

    CrystalPlot(GameTestHelper helper) {
        level = helper.getLevel();
        // A 35-block-tall factory fixture can leave barrier walls at Y + 24.
        // Keep the entire ±8-block growth search above the grid, with space for a roof.
        BlockPos center = helper.absolutePos(new BlockPos(1, 1, 1)).atY(level.getMaxBuildHeight() - 16);
        player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(center));
        chunk = new ChunkPos(center);
        for (int i = 0; i < sites.length; i++) {
            BlockPos pos = CrystalClusterGrowth.growthColumn(level.getSeed(), chunk, center.getY(), i);
            helper.assertTrue(level.isEmptyBlock(pos) && level.isEmptyBlock(pos.below())
                    && level.isEmptyBlock(pos.below(2)), "empty plot, support and tank space at " + pos);
            sites[i] = pos;
        }
        site = sites[0];
        ChunkPos.rangeClosed(chunk, 1).forEach(pos -> {
            original.put(pos, OriginiumDustManager.getDust(level, pos));
            OriginiumDustManager.applySimulated(level, pos, 0);
        });
        for (BlockPos pos : sites) {
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        }
    }

    FluidTank addTank() {
        supply = site.below(2);
        level.setBlockAndUpdate(supply, AllBlocks.FLUID_TANK.getDefaultState());
        return ((FluidTankBlockEntity) level.getBlockEntity(supply)).getTankInventory();
    }

    void dust(int value) {
        OriginiumDustManager.applySimulated(level, chunk, value);
    }

    int dust() {
        return OriginiumDustManager.getDust(level, chunk);
    }

    BlockState state() {
        return level.getBlockState(site);
    }

    boolean growOnBed() {
        return CrystalClusterGrowth.growOnBed(level, site.below(), new FixedRoll(0));
    }

    int grow() {
        return CrystalClusterGrowth.growNearPlayers(level, List.of(player),
                COIConfig.CLUSTER_GROWTH_INTERVAL.get(), new FixedRoll(0));
    }

    @Override
    public void close() {
        for (BlockPos pos : sites) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.below(), Blocks.AIR.defaultBlockState());
        }
        if (supply != null) level.setBlockAndUpdate(supply, Blocks.AIR.defaultBlockState());
        original.forEach((pos, dust) -> OriginiumDustManager.applySimulated(level, pos, dust));
        Oridust.unmarkWritten(chunk);
    }

    static final class FixedRoll extends LegacyRandomSource {
        private final double roll;
        int rolls;
        private int nextSite;

        FixedRoll(double roll) {
            super(0);
            this.roll = roll;
        }

        @Override
        public double nextDouble() {
            rolls++;
            return roll;
        }

        @Override
        public int nextInt(int bound) {
            // Start at site 0 and cycle all sites on successive hits.
            return nextSite++ % bound;
        }
    }
}
