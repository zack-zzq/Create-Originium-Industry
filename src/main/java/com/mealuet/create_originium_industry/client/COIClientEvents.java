package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.compat.recipeviewer.ClientViewerData;
import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.config.DebugOverlayDetail;
import com.mealuet.create_originium_industry.config.UiDetailLevel;
import com.mealuet.create_originium_industry.core.a11y.AccessibilityCues;
import com.mealuet.create_originium_industry.core.audio.IndustrialSoundPolicy;
import com.mealuet.create_originium_industry.core.oridust.DustLevel;
import com.mealuet.create_originium_industry.core.oridust.SieveKind;
import com.mealuet.create_originium_industry.core.oridust.VisibleDust;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIEffects;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.index.COITags;
import com.mealuet.create_originium_industry.schematic.WorkshopBlueprint;
import com.simibubi.create.AllBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.io.IOException;

/**
 * Client presentation gated by {@link COIClientOptions}.
 * Dust numbers come from {@link VisibleDust} (nearby sync cache).
 */
public final class COIClientEvents {

    private COIClientEvents() {}

    @SubscribeEvent
    public static void onClientCommands(RegisterClientCommandsEvent event) {
        var blueprint = Commands.literal("blueprint").executes(context -> {
            context.getSource().sendSuccess(COIClientEvents::blueprintMenu, false);
            return 1;
        });
        for (var plan : WorkshopBlueprint.values()) {
            blueprint.then(Commands.literal(plan.command()).executes(context -> {
                try {
                    var copy = plan.install(FMLPaths.GAMEDIR.get().resolve("schematics"));
                    var key = copy.created() ? "saved" : "existing";
                    context.getSource().sendSuccess(() -> Component.translatable(
                            "commands.coi.blueprint." + key, copy.file().getFileName().toString()), false);
                    return 1;
                } catch (IOException | SecurityException e) {
                    CreateOriginiumIndustry.LOGGER.warn("Could not export {}", plan.id(), e);
                    context.getSource().sendFailure(Component.translatable("commands.coi.blueprint.failed"));
                    return 0;
                }
            }));
        }
        event.getDispatcher().register(Commands.literal("coi").then(blueprint));
    }

    private static Component blueprintMenu() {
        var menu = Component.empty().append(Component.translatable("commands.coi.blueprint.menu")
                .withStyle(ChatFormatting.GOLD));
        for (var plan : WorkshopBlueprint.values()) {
            var key = "commands.coi.blueprint.plan." + plan.command();
            var command = "/coi blueprint " + plan.command();
            var hover = Component.empty()
                    .append(Component.translatable(key + ".help"))
                    .append("\n\n")
                    .append(Component.translatable("commands.coi.blueprint.cost", plan.parts(), plan.gunpowder())
                            .withStyle(ChatFormatting.GOLD))
                    .append("\n").append(Component.literal(command).withStyle(ChatFormatting.AQUA));
            var entry = Component.empty()
                    .append(Component.translatable(key).withStyle(ChatFormatting.AQUA))
                    .append(Component.literal("  " + plan.size()).withStyle(ChatFormatting.GRAY))
                    .withStyle(style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover)));
            menu.append("\n").append(entry);
        }
        return menu.append("\n").append(Component.translatable("commands.coi.blueprint.choose")
                .withStyle(ChatFormatting.YELLOW));
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) {
            return;
        }
        MobEffectInstance sickness = player.getEffect(COIEffects.ORI_DUST_SICKNESS_EFFECT);
        GuiGraphics graphics = event.getGuiGraphics();
        int line = 0;
        if (sickness != null && (COIClientOptions.showSicknessHud()
                || COIClientOptions.debugOverlayDetail() != DebugOverlayDetail.OFF)) {
            line = drawSicknessHud(graphics, mc, player, sickness);
        } else if (COIClientOptions.debugOverlayDetail() == DebugOverlayDetail.FULL) {
            drawDebugLines(graphics, mc, player, 0);
            line = 3;
        }
        if (COIClientOptions.nonColorAlerts()) {
            DustLevel dust = visibleDustLevel(player);
            if (sickness == null && AccessibilityCues.isHighDust(dust)) {
                drawCueLine(
                        graphics,
                        mc,
                        AccessibilityCues.highDustHudText(dust, true),
                        dust.getArgb(COIClientOptions.highContrastIndicators()),
                        line++
                );
            }
            if (COIIndustrialSounds.peekReactorCue(mc, player) == IndustrialSoundPolicy.ReactorCue.ALARM) {
                boolean contrast = COIClientOptions.highContrastIndicators();
                drawCueLine(
                        graphics,
                        mc,
                        AccessibilityCues.reactorHudText(true),
                        contrast ? 0xFFFF00FF : 0xFFFF5555,
                        line
                );
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        MobEffectInstance sickness = player.getEffect(COIEffects.ORI_DUST_SICKNESS_EFFECT);
        int sickBase = sickness == null ? 0 : 1 + sickness.getAmplifier();
        int dustBase = dustParticleBase(player);
        COIIndustrialSounds.tick(mc, player);

        int count = COIClientOptions.particleCount(Math.max(sickBase, dustBase));
        if (count <= 0) {
            return;
        }
        if (player.tickCount % COIClientOptions.particlePeriod() != 0) {
            return;
        }
        var random = player.getRandom();
        for (int i = 0; i < count; i++) {
            double dx = (random.nextDouble() - 0.5) * 1.2;
            double dz = (random.nextDouble() - 0.5) * 1.2;
            mc.level.addParticle(
                    ParticleTypes.WHITE_ASH,
                    player.getX() + dx,
                    player.getY() + 0.2 + random.nextDouble() * 1.4,
                    player.getZ() + dz,
                    0.0, 0.02, 0.0
            );
        }
    }

    private static void addBlueprintHints(ItemTooltipEvent event, ItemStack stack) {
        if (AllBlocks.SCHEMATIC_TABLE.isIn(stack) || AllBlocks.SCHEMATICANNON.isIn(stack))
            event.getToolTip().add(Component.translatable("commands.coi.blueprint.catalog", "/coi blueprint")
                    .withStyle(ChatFormatting.GOLD));
        boolean core = stack.is(COIBlocks.POWER_CORE.asItem());
        boolean bed = stack.is(COIBlocks.CRYSTAL_BED.asItem());
        boolean fuel = stack.is(COIItems.PUREST_ORIGINIUM.get());
        boolean condenser = stack.is(COIBlocks.CONDENSER.asItem());
        if (core || fuel || bed)
            hint(event, WorkshopBlueprint.FUEL_LINE, ChatFormatting.GOLD);
        if (core || condenser || stack.is(COIBlocks.COOLING_CHAMBER.asItem()))
            hint(event, WorkshopBlueprint.FACTORY, ChatFormatting.AQUA);
        if (fuel || condenser) hint(event, WorkshopBlueprint.DISPATCH, ChatFormatting.GREEN);
        if (core) hint(event, WorkshopBlueprint.STATION, ChatFormatting.GREEN);
        if (bed) hint(event, WorkshopBlueprint.TWIN, ChatFormatting.AQUA);
    }

    private static void hint(ItemTooltipEvent event, WorkshopBlueprint plan, ChatFormatting color) {
        String key = plan == WorkshopBlueprint.FUEL_LINE ? "hint" : plan.command();
        event.getToolTip().add(Component.translatable("commands.coi.blueprint." + key,
                "/coi blueprint " + plan.command()).withStyle(color));
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (Screen.hasShiftDown()) addBlueprintHints(event, stack);
        var kind = SieveKind.fromStack(stack);
        if (kind != null) {
            int remaining = kind.remaining(stack);
            if (remaining < kind.durability()) {
                event.getToolTip().add(Component.translatable(
                        "block.create_originium_industry.originium_dust_filter.goggle.sieve_detail",
                        remaining, kind.durability()).withStyle(ChatFormatting.GRAY));
            }
        }
        if (stack.isEmpty() || !COIConfig.debugTooltipsEnabled()) {
            return;
        }
        if (stack.is(COITags.Items.ORIGINIUM_MATERIALS) || stack.is(COITags.Items.DUST_PRODUCING)) {
            event.getToolTip().add(Component.translatable(
                    "item.create_originium_industry.debug.dust_item"));
        }
        if (stack.is(COITags.Items.ORIGINIUM_PROTECTION)) {
            event.getToolTip().add(Component.translatable(
                    "item.create_originium_industry.debug.protection_item"));
        }
        Player player = event.getEntity();
        if (player != null) {
            event.getToolTip().add(Component.translatable(
                    "item.create_originium_industry.debug.client_readout",
                    VisibleDust.chunkDustAt(player),
                    VisibleDust.exposure(player),
                    VisibleDust.infection(player)
            ));
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientViewerData.clear();
        RelicEffects.clear();
        VisibleDust.clearClientCaches();
        COIIndustrialSounds.stopAll();
    }

    private static int drawSicknessHud(GuiGraphics graphics, Minecraft mc, LocalPlayer player, MobEffectInstance sickness) {
        int amplifier = sickness.getAmplifier();
        DustLevel visual = dustVisual(player, amplifier);
        boolean contrast = COIClientOptions.highContrastIndicators();
        boolean verbose = COIClientOptions.uiDetailLevel() == UiDetailLevel.VERBOSE
                || COIClientOptions.debugOverlayDetail() == DebugOverlayDetail.FULL;
        Component text = AccessibilityCues.exposureHudText(
                visual,
                amplifier,
                verbose,
                COIClientOptions.nonColorAlerts()
        );
        drawCueLine(graphics, mc, text, visual.getArgb(contrast), 0);

        if (COIClientOptions.debugOverlayDetail() == DebugOverlayDetail.FULL) {
            drawDebugLines(graphics, mc, player, 1);
            return 3;
        }
        return 1;
    }

    private static void drawCueLine(GuiGraphics graphics, Minecraft mc, Component text, int color, int line) {
        boolean contrast = COIClientOptions.highContrastIndicators();
        int x = 8;
        int y = mc.getWindow().getGuiScaledHeight() - 48 + line * 12;
        String rendered = text.getString();
        int width = mc.font.width(rendered) + 8;
        int alpha = AccessibilityCues.indicatorBackgroundAlpha(
                contrast,
                COIClientOptions.reduceFlicker(),
                pulseAlpha(mc)
        );
        graphics.fill(x - 2, y - 2, x + width, y + 12, alpha << 24);
        graphics.drawString(mc.font, rendered, x, y, color, !contrast);
    }

    private static void drawDebugLines(GuiGraphics graphics, Minecraft mc, LocalPlayer player, int startIndex) {
        int x = 8;
        int y = mc.getWindow().getGuiScaledHeight() - 48;
        boolean contrast = COIClientOptions.highContrastIndicators();
        int color = contrast ? 0xFFFFFF00 : 0xFFAAAAAA;
        int index = startIndex;
        if (!VisibleDust.dustSyncEnabled()) {
            graphics.drawString(
                    mc.font,
                    Component.translatable("hud.create_originium_industry.debug.dust_unsynced").getString(),
                    x,
                    y + index * 12,
                    color,
                    false
            );
            index++;
        } else {
            int dust = VisibleDust.chunkDustAt(player);
            DustLevel risk = DustLevel.fromDust(dust);
            graphics.drawString(
                    mc.font,
                    Component.translatable(
                            "hud.create_originium_industry.debug.dust",
                            dust,
                            Component.translatable(risk.getLangKey())
                    ).getString(),
                    x,
                    y + index * 12,
                    color,
                    false
            );
            index++;
        }
        graphics.drawString(
                mc.font,
                Component.translatable(
                        "hud.create_originium_industry.debug.exposure",
                        VisibleDust.exposure(player),
                        VisibleDust.infection(player)
                ).getString(),
                x,
                y + index * 12,
                color,
                false
        );
    }

    private static int dustParticleBase(LocalPlayer player) {
        if (!VisibleDust.dustSyncEnabled()) {
            return 0;
        }
        int dust = VisibleDust.chunkDustAt(player);
        return switch (DustLevel.fromDust(dust)) {
            case SAFE -> 0;
            case LOW -> 1;
            case MEDIUM -> 2;
            case HIGH -> 4;
            case CRITICAL -> 6;
        };
    }

    private static DustLevel visibleDustLevel(LocalPlayer player) {
        if (!VisibleDust.dustSyncEnabled()) {
            return DustLevel.SAFE;
        }
        return DustLevel.fromDust(VisibleDust.chunkDustAt(player));
    }

    private static DustLevel dustVisual(LocalPlayer player, int amplifier) {
        DustLevel fromDust = visibleDustLevel(player);
        if (fromDust != DustLevel.SAFE) {
            return fromDust;
        }
        return amplifierToVisual(amplifier);
    }

    private static DustLevel amplifierToVisual(int amplifier) {
        if (amplifier <= 0) return DustLevel.LOW;
        if (amplifier == 1) return DustLevel.MEDIUM;
        if (amplifier == 2) return DustLevel.HIGH;
        return DustLevel.CRITICAL;
    }

    private static int pulseAlpha(Minecraft mc) {
        float t = (mc.player != null ? mc.player.tickCount : 0) / 8.0f;
        return 0x44 + (int) (0x22 * (0.5f + 0.5f * Mth.sin(t)));
    }
}
