package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.index.COISounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

/** One physical stack, three server-authoritative techniques and a normal melee attack. */
public final class ArmamentItem extends RelicWeaponItem {
    public final Armament arm;

    public ArmamentItem(Properties properties, Armament arm) {
        super(properties, arm.damage, arm.speed, arm.windup, arm.twoHanded, arm.tap, arm.charged, arm.alternate);
        this.arm = arm;
    }

    @Override public SoundEvent drawSound() { return COISounds.arm(arm.sound("draw")); }
    @Override public SoundEvent swingSound() { return COISounds.arm(arm.sound("swing")); }
    @Override protected SoundEvent latchSound() { return COISounds.arm(arm.sound("latch")); }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player && player.level() instanceof ServerLevel level
                && player.getAttackStrengthScale(.5f) >= 1) {
            var pos = target.getBoundingBox().getCenter();
            int color = arm.highlight;
            var rgb = new Vector3f(color >> 16, color >> 8 & 255, color & 255).div(255);
            level.sendParticles(new DustParticleOptions(rgb, .88f), pos.x, pos.y, pos.z, 7, .25, .32, .25, .05);
            level.playSound(null, target.blockPosition(), COISounds.arm(arm.sound(arm.tap)),
                    SoundSource.PLAYERS, .38f, 1.25f);
        }
        super.postHurtEnemy(stack, target, attacker);
    }

    @Override
    protected void strike(ServerLevel level, Player player, RelicArt art) {
        var cast = new ArtStrike(level, player, art);
        level.playSound(null, player.blockPosition(), COISounds.arm(arm.sound(art)), SoundSource.PLAYERS,
                art == arm.tap ? .65f : .8f, .98f + level.random.nextFloat() * .04f);
        if (arm.family() == Armament.Family.ABYSSAL) AbyssalArts.strike(cast);
        else IberianArts.strike(cast);
    }
}
