package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.core.reactor.ReactorShell;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ModelEvent;

/** One stability dial per unobstructed wall, including when the shaft is disconnected. */
final class ReactorGauge {
    private static final ModelResourceLocation DIAL = WorkshopModels.part("reactor/gauge");
    private static final ModelResourceLocation NEEDLE = WorkshopModels.part("reactor/needle");

    private ReactorGauge() {}

    static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(DIAL);
        event.register(NEEDLE);
    }

    static void draw(WorkshopModels parts, PowerCoreBlockEntity core, ReactorShell shell, PoseStack pose,
                     MultiBufferSource buffers, int overlay) {
        var level = core.getLevel();
        int w = shell.width();
        int h = shell.height();
        float scale = switch (Math.min(w, h)) {
            case 1 -> 1;
            case 2 -> 1.5f;
            default -> 1.875f;
        };
        var offset = shell.origin().subtract(core.getBlockPos());
        float angle = angle(core);
        var cursor = new BlockPos.MutableBlockPos();
        for (var side : Direction.Plane.HORIZONTAL) {
            if (!clear(level, shell, side, scale, cursor)) continue;
            int light = LevelRenderer.getLightColor(level, cursor);
            pose.pushPose();
            pose.translate(offset.getX() + w * .5, offset.getY() + h * .5, offset.getZ() + w * .5);
            pose.mulPose(Axis.YP.rotationDegrees(180 - side.toYRot()));
            pose.translate(0, 0, -w * .5);
            pose.scale(scale, scale, scale);
            pose.pushPose();
            pose.translate(-.5, -.5, -.5);
            parts.draw(DIAL, core.getBlockState(), pose, buffers, light, overlay);
            pose.popPose();
            pose.mulPose(Axis.ZP.rotationDegrees(angle));
            pose.translate(-.5, -.5, -.5);
            parts.draw(NEEDLE, core.getBlockState(), pose, buffers, light, overlay);
            pose.popPose();
        }
    }

    /** Left is unstable, right is stable. A stopped needle rests below the scale. */
    private static float angle(PowerCoreBlockEntity core) {
        if (core.isVirtual()) {
            return switch (core.getBlockState().getValue(PowerCoreBlock.INDICATOR)) {
                case INDUSTRIAL -> 180;
                case STABLE -> 60;
                case ALARM -> -60;
            };
        }
        if (core.shutdown()) return -70;
        return core.isRunning() ? (core.comparatorSignal() / 15f * 2 - 1) * 70 : 180;
    }

    // The rim spans 14 model pixels. Test the entire footprint (even across
    // chunk boundaries) so a pipe, second tank, core or other fitting wins.
    private static boolean clear(Level level, ReactorShell shell, Direction side, float scale,
                                 BlockPos.MutableBlockPos cursor) {
        int w = shell.width();
        int h = shell.height();
        int first = (int) (w * .5 - scale * 7 / 16);
        int bottom = (int) (h * .5 - scale * 7 / 16);
        int outside = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? w : -1;
        boolean alongX = side.getAxis() == Direction.Axis.Z;
        for (int i = first; i < w - first; i++) {
            for (int y = bottom; y < h - bottom; y++) {
                cursor.setWithOffset(shell.origin(), alongX ? i : outside, y, alongX ? outside : i);
                if (!level.hasChunkAt(cursor) || !level.isEmptyBlock(cursor)) return false;
            }
        }
        return true;
    }
}
