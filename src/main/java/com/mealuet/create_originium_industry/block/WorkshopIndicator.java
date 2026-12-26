package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.core.audio.IndustrialSoundPolicy;
import com.mealuet.create_originium_industry.core.reactor.StabilityMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/** Static lamps and sparse matching particles. The alarm also has a distinct shape. */
public enum WorkshopIndicator implements StringRepresentable {
    INDUSTRIAL("industrial", 0xFFAE36),
    STABLE("stable", 0x55E7DF),
    ALARM("alarm", 0xF05036);

    private final String id;
    private final DustParticleOptions mote;

    WorkshopIndicator(String id, int rgb) {
        this.id = id;
        this.mote = new DustParticleOptions(new Vector3f(rgb >> 16, (rgb >> 8) & 255, rgb & 255).div(255), 0.65f);
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    static WorkshopIndicator forCore(boolean shutdown, boolean generating, double stability, double instability) {
        if (shutdown || IndustrialSoundPolicy.reactorCue(generating, stability, instability)
                == IndustrialSoundPolicy.ReactorCue.ALARM) {
            return ALARM;
        }
        return generating && StabilityMath.sign(stability) == StabilityMath.Sign.POSITIVE ? STABLE : INDUSTRIAL;
    }

    /** Called only by vanilla's client-side random display ticks, never by the server simulation. */
    void emit(Level level, BlockPos pos, Direction face, RandomSource random) {
        double chance = COIClientOptions.particleDensity() * (COIClientOptions.reduceFlicker() ? 0.5 : 1.0);
        if (random.nextDouble() >= chance || level.getBlockState(pos.relative(face)).canOcclude()) {
            return;
        }
        double offset = (random.nextDouble() - 0.5) * 0.56;
        level.addParticle(mote,
                pos.getX() + 0.5 + face.getStepX() * 0.56 + face.getStepZ() * offset,
                pos.getY() + 0.4 + random.nextDouble() * 0.3,
                pos.getZ() + 0.5 + face.getStepZ() * 0.56 + face.getStepX() * offset,
                0, 0.015, 0);
    }
}
