package com.mealuet.create_originium_industry.entity;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.index.COIEntityTypes;
import com.mealuet.create_originium_industry.index.COISounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3f;

public final class WatchlightBolt extends ThrowableProjectile {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "watchlight"));
    private static final DustParticleOptions TRACE = new DustParticleOptions(new Vector3f(1, .73f, .28f), .62f);

    public WatchlightBolt(EntityType<? extends WatchlightBolt> type, Level level) {
        super(type, level);
    }

    public WatchlightBolt(Level level, LivingEntity shooter) {
        super(COIEntityTypes.WATCHLIGHT_BOLT.get(), shooter, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected double getDefaultGravity() {
        return .012;
    }

    @Override
    public void tick() {
        var from = position();
        super.tick();
        if (isRemoved()) return;
        if (tickCount >= 60) {
            discard();
        } else if (level().isClientSide()) {
            var owner = getOwner();
            var muzzle = owner != null && tickCount <= 2 ? owner.getEyePosition() : null;
            int count = COIClientOptions.particleCount(8);
            for (int i = 0; i < count; ++i) {
                var at = from.lerp(position(), (i + 1.0) / count);
                if (muzzle != null && at.distanceToSqr(muzzle) < 1.9) continue;
                level().addParticle(TRACE, at.x, at.y, at.z, 0, 0, 0);
            }
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity shooter = getOwner();
        if (target == shooter || shooter != null && shooter.isAlliedTo(target)) return false;
        if (shooter instanceof Player player && target instanceof Player other && !player.canHarmPlayer(other)) return false;
        return super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!(level() instanceof ServerLevel)) return;
        var target = hit.getEntity();
        var source = damageSources().source(DAMAGE, this, getOwner());
        if (target.hurt(source, 8) && target instanceof LivingEntity living && living instanceof Enemy && living.isAlive()) {
            living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false), getOwner());
            living.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 10, 0, false, false), getOwner());
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel server) {
            var at = result.getLocation();
            server.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 4, .13, .15, .13, .032);
            server.sendParticles(ParticleTypes.WAX_ON, at.x, at.y, at.z, 7, .19, .23, .19, .052);
            server.playSound(null, at.x, at.y, at.z, COISounds.WATCHLIGHT_IMPACT.get(),
                    SoundSource.PLAYERS, .56f, 1);
        }
        discard();
    }
}
