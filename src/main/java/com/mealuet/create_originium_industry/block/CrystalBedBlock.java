package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.oridust.internal.CrystalClusterGrowth;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import javax.annotation.Nullable;

/** The crystal above the bed is the entire growth state. Moving the bed carries no progress. */
public final class CrystalBedBlock extends Block {
    public static final MapCodec<CrystalBedBlock> CODEC = simpleCodec(CrystalBedBlock::new);

    public CrystalBedBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CrystalBedBlock> codec() {
        return CODEC;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel && !old.is(this)) {
            // Spread large rows across server ticks without rewarding repeated placement.
            int interval = COIConfig.CLUSTER_GROWTH_INTERVAL.get();
            level.scheduleTick(pos, this, interval + level.random.nextInt(interval));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, COIConfig.CLUSTER_GROWTH_INTERVAL.get());
        CrystalClusterGrowth.growOnBed(level, pos, random);
    }

    /** Beds share the tank's existing inventory. Pipes and other attachments are never tapped. */
    @Nullable
    public static FluidTank catalystTank(ServerLevel world, BlockPos pos) {
        if (COIConfig.CRYSTAL_BED_CATALYST_MB.get() == 0) return null;
        var group = TankGroup.controllerAt(world, pos.below());
        if (group == null || group.boiler.isActive() || ReactorMount.attachedCore(group) != null) return null;
        FluidTank tank = group.getTankInventory();
        return tank.getFluid().getFluid() == COIFluids.ORIGINIUM_CATALYST.getSource() ? tank : null;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        BlockState top = level.getBlockState(pos.above());
        if (top.getOptionalValue(AmethystClusterBlock.FACING).orElse(null) != Direction.UP) return 0;
        if (COIBlocks.SMALL_ORIGINIUM_BUD.has(top)) return 3;
        if (COIBlocks.MEDIUM_ORIGINIUM_BUD.has(top)) return 7;
        if (COIBlocks.LARGE_ORIGINIUM_BUD.has(top)) return 11;
        return COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.has(top) ? 15 : 0;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && from.equals(pos.above())) level.updateNeighbourForOutputSignal(pos, this);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                                BlockHitResult hit) {
        if (level instanceof ServerLevel world) {
            String key = getDescriptionId() + ".";
            BlockState top = level.getBlockState(pos.above());
            int signal = getAnalogOutputSignal(state, level, pos);
            Component status;
            if (signal == 15) status = Component.translatable(key + "ripe");
            else if (!CrystalClusterGrowth.enabledIn(world)) status = Component.translatable(key + "disabled");
            else if ((!top.isAir() && signal == 0) || !top.getFluidState().isEmpty()
                    || world.isOutsideBuildHeight(pos.above())) status = Component.translatable(key + "blocked");
            else {
                var tank = catalystTank(world, pos);
                int cost = COIConfig.CRYSTAL_BED_CATALYST_MB.get();
                int dust = OriginiumDustManager.getDustAt(world, pos);
                int min = CrystalClusterGrowth.minimumDust();
                if (tank != null && tank.getFluidAmount() >= cost)
                    status = Component.translatable(key + "irrigated", tank.getFluidAmount(), cost);
                else if (tank != null && dust < min)
                    status = Component.translatable(key + "refill", tank.getFluidAmount(), cost);
                else status = Component.translatable(key + (dust < min ? "paused" : "growing"), dust, min);
            }
            player.displayClientMessage(status, true);
        }
        return InteractionResult.SUCCESS;
    }
}
