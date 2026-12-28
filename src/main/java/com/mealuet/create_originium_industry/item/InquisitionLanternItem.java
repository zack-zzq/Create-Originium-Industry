package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.index.COIAttachments;
import com.mealuet.create_originium_industry.index.COITags;
import com.mealuet.create_originium_industry.index.COISounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/** A passive light leaves the attack and use controls free for the other hand. */
public final class InquisitionLanternItem extends Item {
    public static final int RADIUS = 10;
    public static final int INTERVAL = 40;
    public static final int DURATION = 60;
    private static final DustParticleOptions SPARK = new DustParticleOptions(new Vector3f(1, .32f, .48f), .78f);

    public InquisitionLanternItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (!(level instanceof ServerLevel server) || !(holder instanceof Player player)
                || player.isSpectator() || !player.isAlive() || player.tickCount % INTERVAL != 0) return;
        var main = player.getMainHandItem();
        if (stack != main && (stack != player.getOffhandItem() || main.is(this)
                || main.getItem() instanceof TidesplitterItem)) return;
        int revealed = 0;
        for (var monster : level.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(RADIUS))) {
            if (!monster.isAlive() || player.distanceToSqr(monster) > RADIUS * RADIUS || player.isAlliedTo(monster))
                continue;
            if (!monster.getType().is(COITags.EntityTypes.INFECTED)
                    && !monster.getType().is(COITags.EntityTypes.RUIN_SENTINELS)
                    && !monster.hasData(COIAttachments.CRYSTAL_GROWTH))
                continue;
            var effect = monster.getEffect(MobEffects.GLOWING);
            if (effect != null && (effect.isInfiniteDuration() || effect.getAmplifier() > 0
                    || effect.getDuration() > INTERVAL)) continue;
            if (!monster.addEffect(new MobEffectInstance(MobEffects.GLOWING, DURATION, 0, true, false, false), player)
                    || effect != null) continue;
            server.sendParticles(SPARK, monster.getX(), monster.getEyeY(), monster.getZ(), 5, .26, .23, .26, .01);
            revealed++;
        }
        if (revealed > 0)
            level.playSound(null, player.blockPosition(), COISounds.LANTERN_REVEAL.get(), SoundSource.PLAYERS, .42f, 1);
    }
}
