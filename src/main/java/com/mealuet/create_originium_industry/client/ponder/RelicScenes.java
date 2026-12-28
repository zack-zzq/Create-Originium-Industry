package com.mealuet.create_originium_industry.client.ponder;

import com.mealuet.create_originium_industry.entity.RuinSentinel;
import com.mealuet.create_originium_industry.index.COIEntityTypes;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Follow each recovered part from its sentry into the same wall a player can build. */
final class RelicScenes {
    private record Drop(EntityType<? extends RuinSentinel> type, Item item) {}

    private RelicScenes() {}

    static void whalefall(SceneBuilder builder, SceneBuildingUtil util) {
        forge(new IndustryScene(builder, COIPonderKeys.WHALEFALL_FORGE), util, COIItems.WHALEFALL.get(),
                new Drop(COIEntityTypes.BELL_MEDUSA.get(), COIItems.AEGIR_RESONANT_MARROW.get()),
                new Drop(COIEntityTypes.RIVET_PINCER.get(), COIItems.AEGIR_PRESSURE_SCUTE.get()));
    }

    static void daybreak(SceneBuilder builder, SceneBuildingUtil util) {
        forge(new IndustryScene(builder, COIPonderKeys.DAYBREAK_FORGE), util, COIItems.DAYBREAK.get(),
                new Drop(COIEntityTypes.FOG_LANTERN.get(), COIItems.IBERIAN_EVERBURNING_WICK.get()),
                new Drop(COIEntityTypes.WINCH_HOUND.get(), COIItems.IBERIAN_WINCH_SPRING.get()));
    }

    private static void forge(IndustryScene scene, SceneBuildingUtil util, Item output, Drop first, Drop second) {
        // Reserve the title and playback strip even at the minimum 320 x 240 GUI.
        // The projected height of the wall and base is about ten blocks at 30 px/block.
        float scale = .86f * scene.getScene().getScaleFactor();
        if (scene.getScene().getWorld() != null) {
            int height = Minecraft.getInstance().getWindow().getGuiScaledHeight();
            scale = Math.min(scale, Math.max(134, height - 106) / 300f);
        }
        scene.scaleSceneView(scale);
        scene.setSceneOffsetY(-1.46f);
        var ruins = util.select().fromTo(0, 1, 1, 6, 3, 2);
        scene.world().showSection(ruins, Direction.DOWN);
        scene.idle(15);
        recover(scene, util, first, new BlockPos(4, 1, 2), 161);
        recover(scene, util, second, new BlockPos(2, 1, 2), 126);
        scene.world().hideSection(ruins, Direction.NORTH);
        scene.idle(12);

        var world = scene.getScene().getWorld();
        var cells = ingredients(world, output);
        // The language compiler runs without a world. In a live pack a removed or
        // reshaped recipe must never result in a demonstration of a free weapon.
        if (world != null && (cells.size() != 25 || !contains(cells, first.item) || !contains(cells, second.item))) {
            scene.markAsFinished();
            return;
        }

        var depot = new BlockPos(3, 1, 4);
        var gear = new BlockPos(0, 2, 4);
        scene.rotateCameraY(23);
        scene.world().showSection(util.select().fromTo(1, 1, 4, 5, 1, 4), Direction.DOWN);
        scene.idle(8);
        for (int y = 2; y <= 6; y++) {
            scene.world().showSection(util.select().fromTo(1, y, 4, 5, y, 4), Direction.DOWN);
            scene.idle(5);
        }
        scene.world().showSection(util.select().fromTo(gear, gear.south()), Direction.WEST);
        scene.idle(12);
        scene.caption(util.vector().centerOf(depot.above(3)));
        scene.overlay().showControls(util.vector().centerOf(depot.above(4).east(2)), Pointing.RIGHT, 42)
                .rightClick().withItem(AllItems.WRENCH.asStack());
        scene.idle(12);
        for (int col = 2; col >= 0; col--) {
            var columns = util.select().fromTo(depot.above().east(col), depot.above(5).east(col));
            if (col != 0) columns.add(util.select().fromTo(depot.above().west(col), depot.above(5).west(col)));
            scene.overlay().showOutline(col == 0 ? PonderPalette.OUTPUT : PonderPalette.INPUT,
                    "column" + col, columns, 30);
            scene.idle(17);
        }
        scene.world().setKineticSpeed(util.select().fromTo(gear, gear.south()), 96);
        for (int i = 0; i < 25; i++) {
            // All shafts point north. Adjacent small gears turn in opposite directions.
            scene.world().setKineticSpeed(util.select().position(cell(i)), i % 2 == 0 ? -96 : 96);
        }
        scene.effects().rotationDirectionIndicator(gear);
        scene.idle(34);

        scene.caption(util.vector().centerOf(cell(6))).colored(PonderPalette.INPUT);
        scene.overlay().showControls(util.vector().centerOf(cell(0)), Pointing.RIGHT, 52)
                .rightClick().withItem(AllItems.CRAFTER_SLOT_COVER.asStack());
        for (int i = 0; i < cells.size(); i++) {
            var part = cells.get(i);
            if (part.isEmpty()) {
                scene.world().modifyBlockEntityNBT(util.select().position(cell(i)), MechanicalCrafterBlockEntity.class,
                        tag -> tag.putBoolean("Cover", true));
            } else if (!part.test(first.item.getDefaultInstance()) && !part.test(second.item.getDefaultInstance())) {
                insert(scene, cell(i), part.getItems()[0]);
            }
            if (i % 5 == 4) scene.idle(8);
        }
        scene.idle(62);
        scene.caption(util.vector().centerOf(depot.above(3))).colored(PonderPalette.GREEN);
        // Virtual crafters require the expected result. Actual completion, movement
        // between cells and insertion into the depot are driven by the block entities.
        scene.world().setCraftingResult(depot.above(), output.getDefaultInstance());
        for (var drop : List.of(first, second)) {
            var stack = drop.item.getDefaultInstance();
            for (int i = 0; i < cells.size(); i++) {
                if (!cells.get(i).test(stack)) continue;
                var pos = cell(i);
                scene.overlay().showOutline(PonderPalette.INPUT, "drop", util.select().position(pos), 36);
                scene.overlay().showControls(util.vector().centerOf(pos.east(2)), Pointing.RIGHT, 36)
                        .rightClick().withItem(stack);
                scene.idle(18);
                insert(scene, pos, stack);
                scene.idle(24);
            }
        }
        scene.idle(106);
        scene.rotateCameraY(-23);
        scene.effects().indicateSuccess(depot);
        scene.caption(util.vector().topOf(depot)).colored(PonderPalette.OUTPUT);
        scene.overlay().showControls(util.vector().topOf(depot.east(2)), Pointing.RIGHT, 70)
                .withItem(output.getDefaultInstance());
        scene.finish();
    }

    private static void recover(IndustryScene scene, SceneBuildingUtil util, Drop drop, BlockPos plinth, float yaw) {
        var at = util.vector().topOf(plinth);
        var guard = scene.world().createEntity(level -> {
            var mob = drop.type.create(level);
            mob.moveTo(at.x, at.y, at.z, yaw, 0);
            mob.setYBodyRot(yaw);
            mob.setYHeadRot(yaw);
            mob.setNoAi(true);
            mob.setNoGravity(true);
            mob.setSilent(true);
            return mob;
        });
        scene.idle(14);
        scene.caption(at.add(0, .65, 0));
        scene.overlay().showControls(at.add(1, .9, 0), Pointing.RIGHT, 35)
                .leftClick().withItem(COIItems.TIDESPLITTER.asStack());
        scene.idle(32);
        scene.world().modifyEntity(guard, entity -> ((RuinSentinel) entity).hurtTime = 8);
        scene.idle(7);
        scene.world().modifyEntity(guard, Entity::discard);
        scene.effects().indicateSuccess(plinth);
        var stack = drop.item.getDefaultInstance();
        var item = scene.world().createItemEntity(at.add(0, .35, 0), new Vec3(0, .13, 0), stack);
        scene.overlay().showControls(at.add(1, .6, 0), Pointing.RIGHT, 48).withItem(stack);
        scene.idle(55);
        scene.world().modifyEntity(item, Entity::discard);
    }

    private static List<Ingredient> ingredients(Level level, Item output) {
        if (level == null) return List.of();
        var id = BuiltInRegistries.ITEM.getKey(output).withPrefix("mechanical_crafting/");
        var holder = level.getRecipeManager().byKey(id).orElse(null);
        if (holder == null || !(holder.value() instanceof MechanicalCraftingRecipe recipe)
                || recipe.getWidth() != 5 || recipe.getHeight() != 5
                || !recipe.getResultItem(level.registryAccess()).is(output)) return List.of();
        var parts = recipe.getIngredients();
        for (var part : parts) if (!part.isEmpty() && part.getItems().length == 0) return List.of();
        return parts;
    }

    private static boolean contains(List<Ingredient> parts, Item item) {
        return parts.stream().anyMatch(part -> part.test(item.getDefaultInstance()));
    }

    private static BlockPos cell(int i) {
        return new BlockPos(5 - i % 5, 6 - i / 5, 4);
    }

    private static void insert(IndustryScene scene, BlockPos pos, ItemStack stack) {
        scene.world().modifyBlockEntity(pos, MechanicalCrafterBlockEntity.class,
                crafter -> crafter.getInventory().insertItem(0, stack.copyWithCount(1), false));
    }
}
