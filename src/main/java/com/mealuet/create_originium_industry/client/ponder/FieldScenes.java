package com.mealuet.create_originium_industry.client.ponder;

import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIDataComponents;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class FieldScenes {
    private FieldScenes() {}

    public static void geode(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.ORIGINIUM_GEODE);
        var floor = util.grid().at(3, 1, 2);
        var tip = floor.above();
        var wall = util.grid().at(2, 3, 4);
        var bud = util.select().position(tip);
        var rock = util.select().fromTo(0, 1, 0, 6, 4, 6).substract(bud);
        scene.world().showSection(rock, Direction.DOWN);
        scene.idle(18);
        scene.caption(util.vector().topOf(floor.north()));
        scene.idle(98);

        scene.caption(util.vector().topOf(floor)).colored(PonderPalette.INPUT);
        scene.overlay().showOutline(PonderPalette.INPUT, "roots", util.select().position(floor), 64);
        scene.overlay().showOutline(PonderPalette.INPUT, "wall", util.select().position(wall), 64);
        scene.idle(46);
        scene.world().showSection(bud, Direction.UP);
        scene.idle(52);

        scene.caption(util.vector().centerOf(tip));
        scene.idle(15);
        growCrystal(scene, tip);

        scene.caption(util.vector().centerOf(tip)).colored(PonderPalette.GREEN);
        harvest(scene, tip, new ItemStack(Items.IRON_PICKAXE), COIItems.ORIGINIUM_DUST.asStack());
        scene.world().modifyEntities(ItemEntity.class, Entity::discard);
        scene.caption(util.vector().topOf(floor)).colored(PonderPalette.OUTPUT);
        scene.idle(20);
        scene.world().setBlock(tip, COIBlocks.SMALL_ORIGINIUM_BUD.getDefaultState(), false);
        scene.effects().indicateSuccess(floor);
        scene.finish(20);
    }

    private static void growCrystal(IndustryScene scene, BlockPos tip) {
        for (var stage : List.of(COIBlocks.MEDIUM_ORIGINIUM_BUD,
                COIBlocks.LARGE_ORIGINIUM_BUD, COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER)) {
            scene.world().setBlock(tip, stage.getDefaultState(), false);
            scene.idle(28);
        }
    }

    public static void clusters(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.CRYSTAL_CLUSTERS);
        var meter = util.grid().at(4, 1, 1);
        var stone = util.grid().at(3, 1, 2);
        var deposit = stone.above();
        var second = deposit.west();
        var rock = util.select().fromTo(1, 1, 2, 4, 1, 2);
        var site = util.select().fromTo(1, 1, 1, 4, 2, 2);
        scene.world().showSection(rock, Direction.DOWN);
        scene.world().showSection(util.select().position(meter), Direction.DOWN);
        scene.idle(18);

        scene.caption(util.vector().blockSurface(meter, Direction.NORTH));
        scene.effects().emitParticles(util.vector().topOf(deposit),
                scene.effects().simpleParticleEmitter(ParticleTypes.WHITE_ASH, new Vec3(0, -0.05, 0)), 0.4f, 38);
        scene.idle(26);
        scene.world().showSection(util.select().position(deposit), Direction.UP);
        scene.idle(72);

        var turf = second.below();
        scene.caption(util.vector().topOf(turf)).colored(PonderPalette.INPUT);
        scene.effects().emitParticles(util.vector().centerOf(second),
                scene.effects().simpleParticleEmitter(ParticleTypes.WHITE_ASH, new Vec3(0, -0.03, 0)), 0.3f, 24);
        scene.idle(24);
        scene.world().setBlock(turf, COIBlocks.CONTAMINATED_GRASS.getDefaultState(), false);
        scene.idle(52);
        scene.world().showSection(util.select().position(second), Direction.UP);
        scene.idle(22);

        scene.caption(util.vector().centerOf(second));
        scene.idle(14);
        growCrystal(scene, second);

        scene.caption(util.vector().centerOf(deposit)).colored(PonderPalette.RED);
        scene.overlay().showOutline(PonderPalette.RED, "contact", util.select().fromTo(deposit, second), 66);
        scene.overlay().showControls(util.vector().topOf(deposit.east()), Pointing.DOWN, 66)
                .withItem(COIItems.ORIGINIUM_RESPIRATOR.asStack());
        scene.overlay().showControls(util.vector().topOf(second.west()), Pointing.DOWN, 66)
                .withItem(COIItems.ORIGINIUM_SEALED_CANISTER.asStack());
        scene.idle(98);

        scene.caption(util.vector().topOf(stone)).colored(PonderPalette.GREEN);
        harvest(scene, deposit, new ItemStack(Items.IRON_PICKAXE), COIItems.ORIGINIUM_DUST.asStack());

        scene.caption(util.vector().topOf(second.below())).colored(PonderPalette.INPUT);
        var silk = new ItemStack(Items.IRON_PICKAXE);
        if (scene.getScene().getWorld() != null) {
            scene.world().getHolderLookupProvider().lookupOrThrow(Registries.ENCHANTMENT)
                    .get(Enchantments.SILK_TOUCH).ifPresent(enchantment -> silk.enchant(enchantment, 1));
        }
        harvest(scene, second, silk, COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.asStack());

        scene.world().modifyEntities(ItemEntity.class, Entity::discard);
        scene.world().hideSection(site, Direction.UP);
        scene.idle(16);
        scene.world().setBlocks(site, Blocks.AIR.defaultBlockState(), false);

        var station = new MixingStation(scene, util.grid().at(3, 2, 3));
        station.show(util);
        scene.caption(util.vector().topOf(station.basin())).colored(PonderPalette.OUTPUT);
        ItemStack dust = COIItems.ORIGINIUM_DUST.asStack(4);
        station.showItem(dust);
        station.mix(dust);
        station.product(COIItems.ORIGINIUM_SHARD.asStack());
        scene.finish(MixingStation.MIX_TICKS);
    }

    private static void harvest(IndustryScene scene, BlockPos pos, ItemStack pick, ItemStack drop) {
        var top = Vec3.atBottomCenterOf(pos.above());
        scene.overlay().showControls(top, Pointing.DOWN, 34).leftClick().withItem(pick);
        scene.idle(30);
        scene.world().destroyBlock(pos);
        scene.world().createItemEntity(Vec3.atCenterOf(pos), Vec3.ZERO, drop);
        scene.idle(10);
        scene.overlay().showControls(top, Pointing.DOWN, 49).withItem(drop);
        scene.idle(58);
    }

    public static void farming(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.CRYSTAL_FARMING);
        var bed = util.grid().at(3, 1, 3);
        var tip = bed.above();
        var row = util.select().fromTo(bed.west(), bed.east());
        var meter = util.grid().at(5, 1, 2);
        var rail = util.select().fromTo(0, 2, 5, 5, 2, 5);
        var blade = util.grid().at(1, 2, 3);

        scene.world().showSection(row, Direction.DOWN);
        scene.idle(14);
        scene.caption(util.vector().topOf(bed));
        scene.overlay().showControls(util.vector().topOf(bed), Pointing.DOWN, 38)
                .rightClick().withItem(COIBlocks.ORIGINIUM_MATRIX.asStack());
        scene.idle(36);
        for (int x = 2; x <= 4; x++) {
            scene.world().setBlock(util.grid().at(x, 1, 3), COIBlocks.CRYSTAL_BED.getDefaultState(), true);
            scene.idle(8);
        }
        scene.world().showSection(util.select().position(meter), Direction.DOWN);
        scene.idle(38);

        scene.caption(util.vector().blockSurface(meter, Direction.NORTH)).colored(PonderPalette.INPUT);
        scene.effects().emitParticles(util.vector().topOf(tip),
                scene.effects().simpleParticleEmitter(ParticleTypes.WHITE_ASH, new Vec3(0, -.05, 0)), .3f, 40);
        scene.idle(28);
        scene.world().showSection(util.select().fromTo(tip.west(), tip.east()), Direction.UP);
        scene.world().showSection(util.select().position(bed.north()), Direction.DOWN);
        scene.idle(70);

        scene.caption(util.vector().topOf(bed.north()));
        growCrystal(scene, tip);
        scene.effects().indicateSuccess(bed.north());
        scene.idle(14);

        scene.world().showSection(rail, Direction.DOWN);
        var cart = scene.world().showIndependentSection(util.select().fromTo(0, 2, 3, 1, 2, 4), Direction.DOWN);
        scene.idle(20);
        scene.caption(util.vector().centerOf(blade));
        scene.idle(28);
        scene.world().setKineticSpeed(rail, -32);
        scene.world().modifyBlockEntity(blade, HarvesterBlockEntity.class, be -> be.setAnimatedSpeed(-160));
        scene.world().moveSection(cart, new Vec3(5, 0, 0), 80);
        scene.idle(10);
        scene.world().destroyBlock(tip.west());
        scene.idle(16);
        scene.world().destroyBlock(tip);
        scene.world().modifyBlock(bed.north(), state -> state.setValue(
                net.minecraft.world.level.block.ComparatorBlock.POWERED, false), false);
        scene.idle(54);
        scene.world().modifyBlockEntity(blade, HarvesterBlockEntity.class, be -> be.setAnimatedSpeed(0));
        scene.world().setKineticSpeed(rail, 0);
        scene.idle(8);

        var barrel = tip.east(2);
        scene.caption(util.vector().blockSurface(barrel, Direction.NORTH)).colored(PonderPalette.GREEN);
        scene.overlay().showControls(util.vector().topOf(barrel), Pointing.DOWN, 58)
                .withItem(COIItems.ORIGINIUM_DUST.asStack(2));
        scene.idle(36);
        scene.world().setBlock(tip.west(), COIBlocks.SMALL_ORIGINIUM_BUD.getDefaultState(), false);
        scene.effects().indicateSuccess(bed.west());
        scene.finish(36);
    }

    public static void tools(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.POWERED_TOOLS);
        var anvil = util.grid().at(3, 1, 2);
        var drill = anvil.east();
        var saw = anvil.west();
        var ore = drill.south(2);
        var rocks = util.select().fromTo(ore, ore.west(2));
        var drillStack = COIItems.IMPACT_DRILL.asStack();
        var sawStack = COIItems.FLYWHEEL_SAW.asStack();
        var poweredDrill = engaged(drillStack);
        var poweredSaw = engaged(sawStack);

        scene.world().showSection(util.select().position(drill), Direction.DOWN);
        scene.world().showSection(util.select().position(saw), Direction.DOWN);
        scene.idle(16);
        scene.world().createItemOnBeltLike(drill, Direction.DOWN, drillStack.copy());
        scene.world().createItemOnBeltLike(saw, Direction.DOWN, sawStack.copy());
        scene.idle(10);
        scene.caption(util.vector().topOf(drill));
        toggle(scene, drill, drillStack, poweredDrill);
        toggle(scene, saw, sawStack, poweredSaw);

        scene.world().showSection(rocks, Direction.DOWN);
        scene.idle(16);
        scene.caption(util.vector().centerOf(ore)).colored(PonderPalette.INPUT);
        scene.overlay().showControls(util.vector().topOf(ore), Pointing.DOWN, 56)
                .leftClick().withItem(poweredDrill);
        scene.idle(27);
        scene.world().destroyBlock(ore);
        scene.effects().emitParticles(util.vector().centerOf(ore),
                scene.effects().simpleParticleEmitter(ParticleTypes.WHITE_ASH, new Vec3(0, 0.07, 0)), 0.5f, 28);
        var raw = scene.world().createItemEntity(util.vector().centerOf(ore), Vec3.ZERO, COIItems.RAW_ORIGINIUM.asStack());
        scene.idle(71);
        scene.world().modifyEntity(raw, Entity::discard);
        scene.world().hideSection(rocks, Direction.UP);
        scene.idle(16);
        scene.world().setBlocks(rocks, Blocks.AIR.defaultBlockState(), false);

        var target = util.vector().centerOf(saw.south(2)).add(0, -0.5, 0);
        var stand = scene.world().createEntity(level -> new ArmorStand(level, target.x, target.y, target.z));
        scene.caption(target.add(0, 1.2, 0)).colored(PonderPalette.OUTPUT);
        scene.overlay().showControls(target.add(0, 2, 0), Pointing.DOWN, 56).leftClick().withItem(poweredSaw);
        scene.idle(29);
        scene.effects().emitParticles(target.add(0, 1, 0),
                scene.effects().simpleParticleEmitter(ParticleTypes.CRIT, new Vec3(-0.04, 0.03, 0)), 1, 10);
        scene.idle(69);
        scene.world().modifyEntity(stand, Entity::discard);

        scene.caption(util.vector().topOf(saw));
        toggle(scene, saw, poweredSaw, sawStack);
        toggle(scene, drill, poweredDrill, drillStack);

        scene.world().showSection(util.select().position(anvil), Direction.DOWN);
        scene.idle(16);
        scene.caption(util.vector().topOf(anvil)).colored(PonderPalette.GREEN);
        scene.overlay().showControls(util.vector().topOf(anvil), Pointing.DOWN, 64)
                .withItem(COIItems.ORIGINIUM_ALLOY_INGOT.asStack());
        scene.idle(36);
        scene.effects().indicateSuccess(anvil);
        scene.finish(36);
    }

    private static void toggle(IndustryScene scene, BlockPos depot, ItemStack before, ItemStack after) {
        var above = Vec3.atBottomCenterOf(depot.above());
        scene.overlay().showControls(above, Pointing.DOWN, 24).whileSneaking().rightClick().withItem(before);
        scene.idle(25);
        scene.world().modifyBlockEntity(depot, DepotBlockEntity.class, be -> be.setHeldItem(after.copy()));
        scene.overlay().showControls(above, Pointing.DOWN, 22).withItem(after);
        scene.idle(24);
    }

    private static ItemStack engaged(ItemStack stack) {
        var copy = stack.copy();
        copy.set(COIDataComponents.OVERDRIVE.get(), Unit.INSTANCE);
        return copy;
    }
}
