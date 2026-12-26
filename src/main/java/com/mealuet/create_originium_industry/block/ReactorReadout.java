package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.config.UiDetailLevel;
import com.mealuet.create_originium_industry.core.a11y.AccessibilityCues;
import com.mealuet.create_originium_industry.core.reactor.StabilityMath;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Locale;

/** Same assembly hint and heat state for manual inspection and Engineer's Goggles. */
record ReactorReadout(PowerCoreBlockEntity core, String status, int tankSize, int tankAmount) {
    private static final String KEY = "block.create_originium_industry.originium_power_core.";

    private Component hint() {
        if (core.shutdown()) return text("assembly.shutdown");
        // Immediately after insertion, the next simulation step has yet to update the assembly status.
        if (core.fuelCount() > 0 && ("fuel".equals(status) || "shutdown".equals(status))) {
            return text("assembly.loaded", core.fuelCount());
        }
        return text("assembly." + status, tankSize, tankAmount, (int) core.outputSpeed());
    }

    void sendTo(ServerPlayer player) {
        player.sendSystemMessage(hint());
        if (core.isRunning()) {
            if (!core.isGenerating()) player.sendSystemMessage(text("residual"));
            var values = core.snapshot();
            player.sendSystemMessage(text("status", format(values.stability()), format(values.heat()),
                    format(values.capacity()), format(values.cooling())));
            player.sendSystemMessage(text("status.detail", core.fuelCount(), format(core.instability()),
                    Component.translatable(signKey(values))));
        } else if (!core.shutdown()) {
            player.sendSystemMessage(text("status.idle", core.fuelCount(), format(core.instability())));
        }
    }

    void appendGoggles(List<Component> lines, boolean vessel) {
        boolean minimal = COIClientOptions.uiDetailLevel() == UiDetailLevel.MINIMAL;
        if (minimal && !AccessibilityCues.showMinimalCriticalCues()) return;
        if (vessel && !minimal) {
            var heading = core.isGenerating() ? Component.translatable(KEY + "goggle.vessel_rpm", (int) core.outputSpeed())
                    : Component.translatable(KEY + "goggle.vessel");
            line(lines, heading.withStyle(ChatFormatting.GOLD));
            // Create already shows the actual fluid amount above this section.
            if (core.shutdown() || !"running".equals(status)) line(lines, hint());
        } else if (!minimal || core.shutdown()) {
            line(lines, hint());
        }
        if (core.shutdown()) return;

        // S describes the balance during a burn. It can be zero or even positive on a cold machine.
        if (!core.isRunning()) {
            if (!minimal) line(lines, text("status.idle", core.fuelCount(), format(core.instability())));
        } else {
            appendHeat(lines, minimal);
        }
        if (core.instability() >= COIConfig.reactorInstabilityWarning()) {
            line(lines, AccessibilityCues.reactorWarnLabel());
        }
    }

    private void appendHeat(List<Component> lines, boolean minimal) {
        if (!core.isGenerating()) line(lines, text("residual"));
        var values = core.snapshot();
        if (!minimal) {
            line(lines, text("goggle.s", format(values.stability())));
            int seconds = core.burnSeconds();
            if (seconds > 0) line(lines, text("goggle.charge", seconds, Math.max(0, core.fuelCount() - 1)));
            if (COIClientOptions.verboseUi()) {
                line(lines, text("goggle.hcm", format(values.heat()), format(values.capacity()), format(values.cooling())));
                line(lines, text("goggle.fuel", core.fuelCount(), format(core.instability())));
            }
        }
        line(lines, AccessibilityCues.reactorSignLabel(values.sign(), signKey(values)));
    }

    private static String signKey(StabilityMath.Snapshot values) {
        return KEY + "sign." + values.sign().name().toLowerCase(Locale.ROOT);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }

    private static void line(List<Component> lines, Component text) {
        lines.add(Component.literal("    ").append(text));
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
