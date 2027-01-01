package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIAttachments;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.joml.Vector3f;

import java.util.List;

/** Sleep owns its movement lock. Other casts' Slowness effects keep ticking independently. */
public final class Lullaby {
    private static final AttributeModifier STILL = new AttributeModifier(
            ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "lullaby"), -1,
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    private static final DustParticleOptions DREAM = new DustParticleOptions(new Vector3f(.66f, .61f, 1), .83f);
    private static final DustParticleOptions WAKE = new DustParticleOptions(new Vector3f(.89f, .87f, 1), .66f);

    private Lullaby() {}

    static void sleep(LivingEntity foe, int ticks) {
        if (foe instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setTarget(null);
        }
        foe.setDeltaMovement(foe.getDeltaMovement().multiply(.22, 1, .22));
        foe.setData(COIAttachments.SLEEP_UNTIL, foe.level().getGameTime() + ticks);
        for (var key : List.of(Attributes.MOVEMENT_SPEED, Attributes.FLYING_SPEED)) {
            var speed = foe.getAttribute(key);
            if (speed != null) speed.addOrUpdateTransientModifier(STILL);
        }
    }

    static boolean asleep(LivingEntity foe) {
        if (!foe.hasData(COIAttachments.SLEEP_UNTIL)) return false;
        if (foe.level().getGameTime() < foe.getData(COIAttachments.SLEEP_UNTIL)) return true;
        wake(foe);
        return false;
    }

    private static void wake(LivingEntity foe) {
        foe.removeData(COIAttachments.SLEEP_UNTIL);
        for (var key : List.of(Attributes.MOVEMENT_SPEED, Attributes.FLYING_SPEED)) {
            var speed = foe.getAttribute(key);
            if (speed != null) speed.removeModifier(STILL.id());
        }
        if (foe.level() instanceof ServerLevel level && foe.isAlive() && !foe.isInvisible())
            level.sendParticles(WAKE, foe.getX(), foe.getY(1) + .2, foe.getZ(), 5, .21, .095, .21, .03);
    }

    @SubscribeEvent
    public static void doze(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && asleep(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getEntity().hasData(COIAttachments.SLEEP_UNTIL))
            wake(event.getEntity());
    }

    @SubscribeEvent
    public static void tick(EntityTickEvent.Pre event) {
        // Even a mob with no possible targets must recover when its timer expires.
        if (!(event.getEntity() instanceof LivingEntity foe) || foe.level().isClientSide || !asleep(foe)) return;
        if (foe.tickCount % 8 == 0 && !foe.isInvisible() && foe.level() instanceof ServerLevel level) {
            double a = foe.tickCount * .14;
            level.sendParticles(DREAM, foe.getX() + .17 * Math.cos(a), foe.getY(1) + .19,
                    foe.getZ() + .17 * Math.sin(a), 2, .06, .04, .06, .01);
        }
    }
}
