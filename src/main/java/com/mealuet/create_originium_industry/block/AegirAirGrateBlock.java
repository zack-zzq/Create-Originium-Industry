package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** A short stream of breathable bubbles. No block entities or scheduled work in empty ruins. */
public final class AegirAirGrateBlock extends Block {
    public static final MapCodec<AegirAirGrateBlock> CODEC = simpleCodec(AegirAirGrateBlock::new);

    public AegirAirGrateBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<AegirAirGrateBlock> codec() {
        return CODEC;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!openWater(level, pos.above())) return;
        for (int i = 0; i < 4; i++) {
            double x = pos.getX() + .22 + random.nextDouble() * .56;
            double z = pos.getZ() + .22 + random.nextDouble() * .56;
            level.addParticle(ParticleTypes.BUBBLE, x, pos.getY() + 1.03, z, 0, .13, 0);
        }
        if (random.nextInt(8) == 0) {
            level.playLocalSound(pos, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT,
                    SoundSource.BLOCKS, .32f, .88f + random.nextFloat() * .18f, false);
        }
    }

    public static void breathe(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0
                || !player.isAlive() || player.isSpectator() || player.getAirSupply() >= player.getMaxAirSupply()
                || !player.isEyeInFluid(FluidTags.WATER)) return;
        if (aboveGrate(player.level(), BlockPos.containing(player.getEyePosition()))) {
            player.setAirSupply(Math.min(player.getMaxAirSupply(), player.getAirSupply() + 60));
        }
    }

    public static boolean aboveGrate(Level level, BlockPos eyes) {
        if (!openWater(level, eyes)) return false;
        BlockPos below = eyes.below();
        return level.getBlockState(below).is(COIBlocks.AEGIR_AIR_GRATE.get())
                || (openWater(level, below) && level.getBlockState(below.below()).is(COIBlocks.AEGIR_AIR_GRATE.get()));
    }

    private static boolean openWater(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().is(FluidTags.WATER) && state.getCollisionShape(level, pos).isEmpty();
    }
}
