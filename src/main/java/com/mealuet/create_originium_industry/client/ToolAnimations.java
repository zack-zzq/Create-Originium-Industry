package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.index.COISounds;
import com.mealuet.create_originium_industry.item.ToolDrive;
import com.mealuet.create_originium_industry.item.ToolMotion;
import com.mealuet.create_originium_industry.item.ToolMotion.Drive;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Keep inertia on the hand across durability/drive updates, without writing animation state into the item. */
final class ToolAnimations {
    private static final Map<AbstractClientPlayer, EnumMap<InteractionHand, ToolMotion>> HANDS = new WeakHashMap<>();
    private static final Map<ItemStack, ToolMotion> RENDERED = new WeakHashMap<>();

    private ToolAnimations() {}

    static Drive drive(ItemStack stack) {
        if (stack.is(COIItems.IMPACT_DRILL.get())) return Drive.DRILL;
        if (stack.is(COIItems.FLYWHEEL_SAW.get())) return Drive.SAW;
        if (stack.is(COIItems.ORIGINIUM_DEBUG_WAND.get())) return Drive.PROBE;
        return null;
    }

    static ToolMotion motion(ItemStack stack) {
        return RENDERED.computeIfAbsent(stack, item -> new ToolMotion(drive(item)));
    }

    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player)) return;
        update(player, InteractionHand.MAIN_HAND);
        update(player, InteractionHand.OFF_HAND);
    }

    private static void update(AbstractClientPlayer player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        var kind = drive(stack);
        var states = HANDS.get(player);
        if (kind == null) {
            if (states != null) states.remove(hand);
            return;
        }
        if (states == null) {
            states = new EnumMap<>(InteractionHand.class);
            HANDS.put(player, states);
        }
        var spindle = states.get(hand);
        if (spindle == null || spindle.drive() != kind) {
            spindle = new ToolMotion(kind);
            states.put(hand, spindle);
        }
        RENDERED.put(stack, spindle);
        var mc = Minecraft.getInstance();
        boolean mining = player == mc.player && hand == InteractionHand.MAIN_HAND
                && mc.gameMode != null && mc.gameMode.isDestroying();
        boolean toggling = kind != Drive.PROBE && player.isShiftKeyDown() && player.getCooldowns().isOnCooldown(stack.getItem());
        boolean swing = player.swinging && player.swingingArm == hand && !toggling;
        boolean hot = ToolDrive.engaged(stack);
        spindle.tick(mining || swing, hot);
        if ((mining || swing) && !player.isSpectator() && !player.isInvisible()) {
            feedback(player, hand, spindle, hot);
        }
    }

    private static void feedback(AbstractClientPlayer player, InteractionHand hand, ToolMotion spindle, boolean hot) {
        if (player.tickCount % COIClientOptions.particlePeriod() == 0 && hot
                && COIClientOptions.particleCount(1) > 0 && !COIClientOptions.simplifyParticles()) {
            var arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
            var at = player.getEyePosition().add(player.getLookAngle().scale(.76))
                    .add(player.getLookAngle().yRot(arm == HumanoidArm.RIGHT ? -1.57f : 1.57f)
                            .multiply(.29, 0, .29)).add(0, -.27, 0);
            player.level().addParticle(ParticleTypes.SMOKE, at.x, at.y, at.z, 0, .015, 0);
        }
        float volume = COIClientOptions.machineSoundVolume();
        if (volume <= 0 || player.isSilent()) return;
        int ticks = switch (spindle.drive()) {
            case DRILL -> hot ? 6 : 10;
            case SAW -> hot ? 6 : 8;
            case PROBE -> 8;
        };
        if (!spindle.workCue(COIClientOptions.soundPeriod(ticks))) return;
        var sound = switch (spindle.drive()) {
            case DRILL -> hot ? COISounds.DRILL_OVERDRIVE : COISounds.DRILL_WORK;
            case SAW -> hot ? COISounds.SAW_OVERDRIVE : COISounds.SAW_WORK;
            case PROBE -> COISounds.PROBE_TICK;
        };
        float gain = spindle.drive() == Drive.SAW ? .26f : .37f;
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), sound.get(),
                SoundSource.PLAYERS, volume * gain, 1, false);
    }
}
