package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.block.ReactorJackets;
import com.mealuet.create_originium_industry.core.reactor.ReactorShell;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.CreateClient;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.model.BakedQuadHelper;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Wrap Create's connected tank model. Only the exterior of a claimed bank gets replacement panels. */
final class ReactorTankModel extends BakedModelWrapper<BakedModel> {
    private static final ModelResourceLocation VESSEL = WorkshopModels.part("reactor/vessel");
    private static final ModelProperty<List<BakedQuad>> PANELS = new ModelProperty<>();
    private static volatile BakedQuad[][] tiles;

    private ReactorTankModel(BakedModel original) {
        super(original);
    }

    static void register() {
        CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(AllBlocks.FLUID_TANK.getId(), ReactorTankModel::new);
    }

    static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(VESSEL);
    }

    /** Build once per resource reload. The same 96 quads are shared by all sizes and orientations. */
    static void bake(ModelEvent.BakingCompleted event) {
        BakedModel model = event.getModels().get(VESSEL);
        if (model == null) {
            tiles = null;
            return;
        }
        var sheet = new BakedQuad[6][16];
        var random = RandomSource.create(0);
        for (Direction side : Direction.values()) {
            var quads = model.getQuads(null, side, random, ModelData.EMPTY, null);
            if (quads.isEmpty()) {
                tiles = null;
                return;
            }
            var face = quads.getFirst();
            var sprite = face.getSprite();
            for (int i = 0; i < 16; i++) {
                var copy = BakedQuadHelper.clone(face);
                var data = copy.getVertices();
                for (int v = 0; v < 4; v++) {
                    float u = sprite.getUOffset(BakedQuadHelper.getU(data, v));
                    float t = sprite.getVOffset(BakedQuadHelper.getV(data, v));
                    BakedQuadHelper.setU(data, v, sprite.getU(((i & 3) + u) * .25f));
                    BakedQuadHelper.setV(data, v, sprite.getV(((i >> 2) + t) * .25f));
                }
                sheet[side.ordinal()][i] = copy;
            }
        }
        tiles = sheet;
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter world, BlockPos pos, BlockState state, ModelData data) {
        var sheet = tiles;
        if (sheet != null && world.getBlockEntity(pos) instanceof FluidTankBlockEntity tank) {
            var shell = ReactorJackets.lookup(tank);
            if (shell != null) {
                var panels = new ArrayList<BakedQuad>(6);
                for (Direction side : Direction.values()) {
                    int tile = shell.tile(pos, side);
                    if (tile != ReactorShell.HIDDEN) panels.add(sheet[side.ordinal()][tile]);
                }
                return data.derive().with(PANELS, List.copyOf(panels)).build();
            }
        }
        return super.getModelData(world, pos, state, data);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                                    ModelData data, @Nullable RenderType layer) {
        var panels = data.get(PANELS);
        if (panels == null) return super.getQuads(state, side, random, data, layer);
        return side == null ? panels : List.of();
    }
}
