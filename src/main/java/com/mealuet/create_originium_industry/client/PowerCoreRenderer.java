package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.block.ReactorShaftBlock;
import com.mealuet.create_originium_industry.core.reactor.SliderCrank;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;

/** Render the linkage from the cross-shaft's real rotation, including network phase and stalls. */
public final class PowerCoreRenderer extends SafeBlockEntityRenderer<PowerCoreBlockEntity> {
    private static final ModelResourceLocation PISTON = WorkshopModels.part("reactor/plunger");
    private static final ModelResourceLocation ROD = WorkshopModels.part("reactor/rod");
    private static final ModelResourceLocation CRANK = WorkshopModels.part("reactor/crank");

    private final WorkshopModels parts;

    public PowerCoreRenderer(BlockEntityRendererProvider.Context context) {
        parts = new WorkshopModels(context);
    }

    static void registerModels(ModelEvent.RegisterAdditional event) {
        ReactorGauge.registerModels(event);
        event.register(PISTON);
        event.register(ROD);
        event.register(CRANK);
    }

    @Override
    protected void renderSafe(PowerCoreBlockEntity core, float partialTicks, PoseStack pose,
                              MultiBufferSource buffers, int light, int overlay) {
        var world = core.getLevel();
        if (world == null) return;
        if (core.shell() != null) ReactorGauge.draw(parts, core, core.shell(), pose, buffers, overlay);
        var pos = core.shaftPos();
        if (!world.hasChunkAt(pos)) return;
        var state = world.getBlockState(pos);
        var out = core.outward();
        if (!ReactorShaftBlock.belongsTo(state, out) && !(core.isVirtual() && AllBlocks.SHAFT.has(state))) return;
        var axis = state.getValue(ShaftBlock.AXIS);
        if (axis == out.getAxis() || !(world.getBlockEntity(pos) instanceof KineticBlockEntity shaft)) return;
        float angle = KineticBlockEntityRenderer.getAngleForBe(shaft, pos, axis);
        var motion = SliderCrank.at(angle);
        int shaftLight = LevelRenderer.getLightColor(world, pos);

        pose.pushPose();
        pose.translate(.5, .5, .5);
        pose.mulPose(SliderCrank.orientation(out, axis));
        part(core, pose, buffers, light, overlay, PISTON, motion.travel(), 0);
        part(core, pose, buffers, light, overlay, ROD, motion.travel(), motion.inclination());
        part(core, pose, buffers, shaftLight, overlay, CRANK, 2, angle);
        pose.popPose();
    }

    private void part(PowerCoreBlockEntity core, PoseStack pose, MultiBufferSource buffers, int light,
                      int overlay, ModelResourceLocation part, float distance, float angle) {
        pose.pushPose();
        pose.translate(0, 0, distance);
        pose.mulPose(Axis.XP.rotation(angle));
        pose.translate(-.5, -.5, -.5);
        parts.draw(part, core.getBlockState(), pose, buffers, light, overlay);
        pose.popPose();
    }
}
