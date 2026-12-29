package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.item.WatchlightItem;
import com.mealuet.create_originium_industry.item.OrdnanceItem;
import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.network.WatchlightInputPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

final class WatchlightControls {
    private static final KeyMapping RELOAD = new KeyMapping("key.create_originium_industry.reload",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.gameplay");
    private static WatchlightInputPayload pending;

    private WatchlightControls() {}

    static void register(RegisterKeyMappingsEvent event) {
        event.register(RELOAD);
    }

    private static boolean playing(Minecraft mc) {
        return mc.player != null && mc.player.isAlive() && !mc.player.isSpectator() && !mc.player.isSleeping()
                && mc.gameMode != null && mc.screen == null && mc.getOverlay() == null && !mc.isPaused()
                && mc.getCameraEntity() == mc.player;
    }

    @SubscribeEvent
    public static void interaction(InputEvent.InteractionKeyMappingTriggered event) {
        var mc = Minecraft.getInstance();
        if (!playing(mc) || event.isPickBlock()) return;
        var hand = WatchlightItem.activeHand(mc.player);
        if (hand == null) return;
        // This also covers the continuous block-breaking path while the attack key is held.
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.isUseItem()) mc.gameMode.useItem(mc.player, hand);
    }

    @SubscribeEvent
    public static void read(ClientTickEvent.Pre event) {
        pending = null;
        boolean reload = drain(RELOAD);
        var mc = Minecraft.getInstance();
        if (!playing(mc)) return;
        var hand = WatchlightItem.activeHand(mc.player);
        if (hand == null) return;
        // Vanilla drains attack clicks without firing an interaction event while a use key is down.
        // Read the actual binding before that happens. A held trigger never produces a second shot.
        boolean fire = drain(mc.options.keyAttack);
        if (reload || fire) pending = new WatchlightInputPayload(mc.player.getInventory().selected,
                hand == InteractionHand.OFF_HAND, reload);
    }

    private static boolean drain(KeyMapping key) {
        boolean pressed = false;
        while (key.consumeClick()) pressed = true;
        return pressed;
    }

    @SubscribeEvent
    public static void send(ClientTickEvent.Post event) {
        if (pending == null) return;
        var action = pending;
        pending = null;
        var mc = Minecraft.getInstance();
        // Send after the player's view rotation and hotbar updates. Discard stale clicks on swap.
        if (playing(mc) && mc.player.getInventory().selected == action.slot()
                && WatchlightItem.activeHand(mc.player) == (action.offhand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND)) {
            PacketDistributor.sendToServer(action);
        }
    }

    @SubscribeEvent
    public static void aim(ComputeFovModifierEvent event) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || player != event.getPlayer() || !mc.options.getCameraType().isFirstPerson()
                || !(player.getUseItem().getItem() instanceof WatchlightItem)) return;
        var actor = WeaponActor.of(player);
        if (actor == null) return;
        var motion = actor.motion(player, player.getUsedItemHand(), 1);
        if (motion == null || motion.gun() == null) return;
        float focus = motion.gun().sample(player, motion, 1).focus();
        float zoom = motion.stack().getItem() instanceof OrdnanceItem gun && gun.arm == Armament.INKFALL ? .38f : .18f;
        event.setNewFovModifier(event.getNewFovModifier() * (1 - zoom * focus));
    }
}
