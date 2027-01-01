package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.block.WorkshopIndicator;
import com.mealuet.create_originium_industry.client.ponder.COIPonderPlugin;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import com.mealuet.create_originium_industry.ponder.ForgePlan;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlock;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class PonderGameTests {
    private PonderGameTests() {}

    @GameTest(template = "empty", batch = "ponder")
    public static void scenesAndPlugin(GameTestHelper helper) {
        var ids = COIPonderKeys.SCENES.stream().map(COIPonderKeys::id).collect(Collectors.toSet());
        helper.assertValueEqual(ids.size(), COIPonderKeys.SCENES.size(), "unique scene ids");
        helper.assertTrue(ids.containsAll(Set.of("dust_generation", "dust_filter", "purest_supercooling", "power_core")),
                "preserve the four original scenes");
        helper.assertValueEqual(new COIPonderPlugin().getModId(), CreateOriginiumIndustry.MODID, "plugin modid");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "ponder")
    public static void inventoryShortcutsReachEveryLesson(GameTestHelper helper) {
        // Use the same immutable bindings as the plugin. PonderSceneRegistry loads ClientLevel.
        var bindings = new HashMap<ResourceLocation, Set<String>>();
        for (var lesson : COIPonderPlugin.LESSONS) {
            for (var item : lesson.items()) {
                helper.assertTrue(BuiltInRegistries.ITEM.containsKey(item), "known shortcut " + item);
                helper.assertTrue(bindings.computeIfAbsent(item, ignored -> new HashSet<>()).add(lesson.keys().id()),
                        "duplicate scene " + lesson.keys().id() + " for " + item);
            }
        }
        for (var item : Set.of(COIBlocks.ORIGINIUM_MATRIX.getId(), COIBlocks.BUDDING_ORIGINIUM.getId(),
                COIBlocks.SMALL_ORIGINIUM_BUD.getId(), COIBlocks.MEDIUM_ORIGINIUM_BUD.getId(),
                COIBlocks.LARGE_ORIGINIUM_BUD.getId(), COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.getId())) {
            helper.assertTrue(bindings.getOrDefault(item, Set.of()).contains("originium_geode"), "geode from " + item);
        }
        for (var item : Set.of(COIBlocks.CRYSTAL_BED.getId(), COIBlocks.ALLOY_CASING.getId(),
                COIBlocks.ORIGINIUM_MATRIX.getId(), AllBlocks.MECHANICAL_HARVESTER.getId())) {
            helper.assertTrue(bindings.getOrDefault(item, Set.of()).contains("crystal_farming"), "farm from " + item);
        }
        helper.assertTrue(bindings.get(COIBlocks.CRYSTAL_BED.getId()).contains("catalyst_supply"), "feed the beds");
        helper.assertTrue(bindings.get(COIBlocks.DUST_SIEVE.getId()).contains("sieve_feeding"), "resupply the filter");
        helper.assertTrue(bindings.get(COIItems.PUREST_ORIGINIUM.getId()).containsAll(Set.of("sieve_feeding", "fuel_supply")),
                "follow the fuel to the core");
        for (var item : Set.of(COIBlocks.CONDENSER.getId(), COIBlocks.POWER_CORE.getId(),
                COIBlocks.COOLING_CHAMBER.getId(), AllBlocks.MECHANICAL_PUMP.getId())) {
            helper.assertTrue(bindings.getOrDefault(item, Set.of()).contains("factory_recovery"), "recovery from " + item);
        }
        for (var item : Set.of(COIBlocks.CONDENSER.getId(), COIBlocks.POWER_CORE.getId(),
                COIItems.PUREST_ORIGINIUM.getId(), AllBlocks.THRESHOLD_SWITCH.getId(),
                AllBlocks.MECHANICAL_ARM.getId(), AllBlocks.ANDESITE_FUNNEL.getId())) {
            helper.assertTrue(bindings.getOrDefault(item, Set.of()).contains("surplus_fuel"), "dispatch from " + item);
        }
        for (var item : Set.of(COIBlocks.POWER_CORE.getId(), COIBlocks.COOLING_CHAMBER.getId(),
                COIBlocks.CONDENSER.getId(), AllBlocks.THRESHOLD_SWITCH.getId(), AllBlocks.MECHANICAL_PRESS.getId())) {
            helper.assertTrue(bindings.getOrDefault(item, Set.of()).contains("workshop_restart"), "station from " + item);
        }
        helper.assertValueEqual(bindings.get(COIItems.WHALEFALL.getId()),
                Set.of(COIPonderKeys.WHALEFALL_FORGE.id()), "anchor shortcut");
        helper.assertValueEqual(bindings.get(COIItems.DAYBREAK.getId()),
                Set.of(COIPonderKeys.DAYBREAK_FORGE.id()), "mirror shortcut");
        for (var arm : Armament.values()) {
            var item = COIItems.armament(arm).getId();
            var keys = COIPonderKeys.forge(arm);
            helper.assertValueEqual(bindings.get(item), Set.of(keys.id()), "personal forge from " + item);
            helper.assertValueEqual(keys.schematic(), arm.id.startsWith("aegir_") ? "whalefall_forge" : "daybreak_forge",
                    "regional backdrop " + arm);
        }
        var expectedScenes = COIPonderKeys.SCENES.stream().map(COIPonderKeys::id).collect(Collectors.toSet());
        var actualScenes = bindings.values().stream().flatMap(Set::stream).collect(Collectors.toSet());
        helper.assertValueEqual(actualScenes, expectedScenes, "all published schematics are reachable");
        for (var item : Set.of(COIItems.FLYWHEEL_SAW.getId(), COIItems.IMPACT_DRILL.getId(),
                COIItems.ORIGINIUM_ALLOY_INGOT.getId())) {
            helper.assertTrue(bindings.getOrDefault(item, Set.of()).contains("powered_tools"), "tools from " + item);
        }
        for (var item : Set.of(COIBlocks.CONTAMINATED_GRASS.getId(), COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.getId(),
                COIItems.ORIGINIUM_DUST.getId(),
                COIItems.ORIGINIUM_RESPIRATOR.getId(), COIItems.ORIGINIUM_FILTER_CANISTER.getId(),
                COIItems.ORIGINIUM_SEALED_CANISTER.getId())) {
            helper.assertTrue(bindings.getOrDefault(item, Set.of()).contains("crystal_clusters"), "clusters from " + item);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "ponder")
    public static void trophyPagesMatchActualCrafterIngredients(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        var weapons = new HashMap<ResourceLocation, String>();
        weapons.put(COIItems.WHALEFALL.getId(), COIPonderKeys.WHALEFALL_FORGE.id());
        weapons.put(COIItems.DAYBREAK.getId(), COIPonderKeys.DAYBREAK_FORGE.id());
        for (var arm : Armament.values())
            weapons.put(COIItems.armament(arm).getId(), COIPonderKeys.forge(arm).id());

        // Derive the expected set from the loaded recipes, independently of ForgePlan.of().
        int links = 0;
        for (var part : ForgePlan.Part.values()) {
            var expected = new HashSet<String>();
            var stack = part.trophy.asStack();
            for (var weapon : weapons.entrySet()) {
                var id = weapon.getKey().withPrefix("mechanical_crafting/");
                var recipe = recipes.byKey(id).orElseThrow().value();
                if (recipe.getIngredients().stream().anyMatch(ingredient -> ingredient.test(stack)))
                    expected.add(weapon.getValue());
            }
            var actual = COIPonderPlugin.LESSONS.stream()
                    .filter(lesson -> lesson.items().contains(part.trophy.getId()))
                    .map(lesson -> lesson.keys().id()).collect(Collectors.toSet());
            helper.assertValueEqual(actual, expected, "forge pages from " + part);
            helper.assertTrue(expected.size() > 1, "multiple uses for " + part);
            links += actual.size();
        }
        helper.assertValueEqual(links, 2 * weapons.size(), "two routes to each weapon");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "ponder")
    public static void captionNumbersMatchBothLanguages(GameTestHelper helper) {
        var en = TestResources.readJson(TestResources.ASSETS + "lang/en_us.json");
        var zh = TestResources.readJson(TestResources.ASSETS + "lang/zh_cn.json");
        var keys = new HashSet<>(Set.of(COIPonderKeys.TAG_TITLE, COIPonderKeys.TAG_DESCRIPTION));
        COIPonderKeys.SCENES.forEach(scene -> keys.addAll(scene.keys()));
        for (String key : keys) {
            helper.assertTrue(Language.getInstance().has(key), "English fallback for " + key);
            helper.assertFalse(COIPonderKeys.copy(key).equals(key), "resolved caption " + key);
            helper.assertTrue(en.has(key) && !en.get(key).getAsString().isBlank(), "missing English " + key);
            helper.assertTrue(zh.has(key) && !zh.get(key).getAsString().isBlank(), "missing Chinese " + key);
        }
        helper.assertTrue(en.keySet().equals(zh.keySet()), "bilingual resources");
        for (String key : en.keySet()) {
            if (key.startsWith(CreateOriginiumIndustry.MODID + ".ponder.")) {
                helper.assertTrue(keys.contains(key), "unreferenced caption " + key);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "ponder")
    public static void schematicResourcesExist(GameTestHelper helper) throws IOException {
        for (var scene : COIPonderKeys.SCENES) {
            var nbt = schematic(scene);
            var template = new StructureTemplate();
            template.load(BuiltInRegistries.BLOCK.asLookup(), nbt);
            var size = template.getSize();
            helper.assertTrue(size.getX() == 7 && size.getZ() == 7 && size.getY() > 1, scene.id() + " stage");
            var palette = nbt.getList("palette", Tag.TAG_COMPOUND);
            for (int i = 0; i < palette.size(); i++) {
                var entry = palette.getCompound(i);
                var id = ResourceLocation.parse(entry.getString("Name"));
                var block = BuiltInRegistries.BLOCK.getOptional(id).orElseThrow();
                var properties = entry.getCompound("Properties");
                for (String key : properties.getAllKeys()) {
                    var property = block.getStateDefinition().getProperty(key);
                    helper.assertTrue(property != null && property.getValue(properties.getString(key)).isPresent(),
                            scene.id() + " invalid state " + id + " " + key);
                }
            }
            var blocks = blocks(nbt);
            helper.assertTrue(blocks.size() > 49, scene.id() + " machines above the plate");
            helper.assertValueEqual(blocks.size(), nbt.getList("blocks", Tag.TAG_COMPOUND).size(), "unique positions");
            for (var pos : blocks.keySet()) {
                helper.assertTrue(pos.getX() >= 0 && pos.getX() < size.getX()
                        && pos.getY() >= 0 && pos.getY() < size.getY()
                        && pos.getZ() >= 0 && pos.getZ() < size.getZ(), scene.id() + " bounds " + pos);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "ponder")
    public static void everyShownCrafterFeedsTheDepot(GameTestHelper helper) throws IOException {
        for (var keys : Set.of(COIPonderKeys.WHALEFALL_FORGE, COIPonderKeys.DAYBREAK_FORGE)) {
            var design = blocks(schematic(keys));
            var trim = keys == COIPonderKeys.WHALEFALL_FORGE ? COIBlocks.AEGIR_CURRENT_INLAY : COIBlocks.IBERIAN_SUNSTONE;
            for (int x : new int[]{2, 4})
                helper.assertTrue(trim.has(design.get(new BlockPos(x, 1, 2))), "sentry plinth at " + x);
            var depot = new BlockPos(3, 1, 4);
            helper.assertTrue(AllBlocks.DEPOT.has(design.get(depot)), "return path for " + keys.id());
            var gear = depot.west(3).above();
            var cog = design.get(gear);
            helper.assertTrue(AllBlocks.COGWHEEL.has(cog) && cog.getValue(BlockStateProperties.AXIS) == Direction.Axis.Z,
                    "gear meshes with bottom row");
            var drive = design.get(gear.south());
            helper.assertTrue(AllBlocks.CREATIVE_MOTOR.has(drive) && drive.getValue(BlockStateProperties.FACING) == Direction.NORTH,
                    "drive enters from behind");
            for (int row = 1; row <= 5; row++) {
                for (int x = -2; x <= 2; x++) {
                    var pos = depot.above(row).east(x);
                    var block = design.get(pos);
                    helper.assertTrue(AllBlocks.MECHANICAL_CRAFTER.has(block)
                            && block.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.NORTH, "face at " + pos);
                    helper.assertValueEqual(MechanicalCrafterBlock.getTargetDirection(block),
                            x == 0 ? Direction.DOWN : x < 0 ? Direction.EAST : Direction.WEST, "arrow at " + pos);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "ponder")
    public static void tutorialAttachmentsFaceAwayFromSupports(GameTestHelper helper) throws IOException {
        var filter = blocks(schematic(COIPonderKeys.DUST_FILTER));
        var machine = new BlockPos(2, 2, 2);
        helper.assertTrue(filter.get(machine).is(COIBlocks.DUST_FILTER.get()), "filter above receiver");
        helper.assertValueEqual(id(filter.get(machine.below())), "minecraft:barrel", "collect dust below");
        helper.assertValueEqual(id(filter.get(machine.above())), "minecraft:hopper", "supply spare sieves");
        helper.assertValueEqual(filter.get(machine.west()).getValue(BlockStateProperties.HORIZONTAL_FACING),
                Direction.EAST, "comparator reads filter");
        checkAttachment(helper, filter, new BlockPos(4, 1, 1), "create:basin");
        checkAttachment(helper, filter, new BlockPos(4, 1, 3), "create:encased_fan");
        var purest = blocks(schematic(COIPonderKeys.PUREST_SUPERCOOLING));
        checkAttachment(helper, purest, new BlockPos(3, 2, 2), "create:basin");
        var basin = new BlockPos(3, 2, 3);
        helper.assertValueEqual(id(purest.get(basin.above(2))), "create:mechanical_mixer", "mixer height");
        helper.assertValueEqual(id(purest.get(basin.below())), "create:blaze_burner", "heat directly below");
        helper.assertTrue(purest.values().stream().noneMatch(state -> id(state).endsWith("_ice")),
                "feed a cooler, never place an ice block");
        var reactor = blocks(schematic(COIPonderKeys.POWER_CORE));
        var pos = new BlockPos(3, 3, 3);
        helper.assertTrue(reactor.get(pos.south().below(2)).is(COIBlocks.COOLING_CHAMBER.get()), "under tank");
        var front = reactor.get(pos).getValue(PowerCoreBlock.FACING);
        helper.assertTrue(front == Direction.NORTH && !reactor.containsKey(pos.north()), "clear rod gap");
        helper.assertValueEqual(id(reactor.get(pos.south())), "create:fluid_tank", "tank mount");
        helper.assertTrue(reactor.get(pos.east()).is(Blocks.HOPPER)
                && reactor.get(pos.east()).getValue(BlockStateProperties.FACING_HOPPER) == Direction.WEST, "hopper to core");
        helper.assertTrue(reactor.get(pos.below()).is(Blocks.REDSTONE_BLOCK), "signal touches core");
        helper.assertValueEqual(reactor.get(pos.north(2)).getValue(BlockStateProperties.AXIS),
                Direction.Axis.X, "transverse shaft");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "ponder")
    public static void reactorLessonCanStartAndStop(GameTestHelper helper) throws IOException {
        var layout = blocks(schematic(COIPonderKeys.POWER_CORE));
        var pos = new BlockPos(3, 3, 3);
        var lower = pos.south().below();
        helper.setBlock(lower, layout.get(lower));
        helper.setBlock(lower.above(), layout.get(lower.above()));
        ReactorRig.form(helper, lower);
        helper.setBlock(pos, layout.get(pos));
        helper.setBlock(pos.north(2), layout.get(pos.north(2)));
        ReactorRig.cool(helper, lower.below());
        PowerCoreBlockEntity core = helper.getBlockEntity(pos);
        ReactorRig.charge(core, 2, 3000);
        core.tickReactor(helper.getLevel());
        helper.assertValueEqual(core.getBlockState().getValue(PowerCoreBlock.INDICATOR),
                WorkshopIndicator.STABLE, "one chamber and three buckets");
        helper.destroyBlock(lower.below());
        core.tickReactor(helper.getLevel());
        helper.assertValueEqual(core.getBlockState().getValue(PowerCoreBlock.INDICATOR),
                WorkshopIndicator.ALARM, "loss of cooling");
        helper.assertTrue(core.extractFuel().is(COIItems.PUREST_ORIGINIUM.get()), "withdraw unburned fuel");
        helper.assertTrue(core.extractFuel().isEmpty(), "quench spent fuel without duplicating it");
        core.tickReactor(helper.getLevel());
        helper.assertFalse(core.isRunning(), "stop on last withdrawal");
        helper.assertTrue(layout.containsKey(pos.above()), "leak must be within the Ponder bounds");
        var leak = layout.get(pos.above()).getFluidState();
        helper.assertTrue(leak.isSource() && leak.getType().isSame(COIFluids.PUREST_MOLTEN_ORIGINIUM.getSource()),
                "molten fuel above the core");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "ponder")
    public static void crystalCutawayShowsRealBuddingFaces(GameTestHelper helper) throws IOException {
        var slice = blocks(schematic(COIPonderKeys.ORIGINIUM_GEODE));
        var first = new BlockPos(3, 2, 2);
        var second = new BlockPos(2, 3, 3);
        helper.assertTrue(COIBlocks.SMALL_ORIGINIUM_BUD.has(slice.get(first)), "small floor bud");
        helper.assertTrue(COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.has(slice.get(second)), "mature wall cluster");
        String mother = COIBlocks.BUDDING_ORIGINIUM.getId().toString();
        checkAttachment(helper, slice, first, mother);
        checkAttachment(helper, slice, second, mother);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "ponder")
    public static void fieldLessonsUseRealSubstratesAndTools(GameTestHelper helper) throws IOException {
        var deposits = blocks(schematic(COIPonderKeys.CRYSTAL_CLUSTERS));
        for (var pos : Set.of(new BlockPos(3, 2, 2), new BlockPos(2, 2, 2))) {
            helper.assertTrue(COIBlocks.CRYSTAL_BED.has(deposits.get(pos.below())), "bed under " + pos);
            helper.assertValueEqual(deposits.get(pos), pos.getX() == 2 ? COIBlocks.SMALL_ORIGINIUM_BUD.getDefaultState()
                    : COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.getDefaultState(), "first visible stage");
        }
        helper.assertTrue(deposits.get(new BlockPos(1, 1, 2)).is(Blocks.GRASS_BLOCK), "separate turf sample");
        var rig = blocks(schematic(COIPonderKeys.PUREST_SUPERCOOLING));
        for (var entry : rig.entrySet()) {
            var pos = entry.getKey();
            if (pos.getY() > 0 && pos.getZ() == 3) {
                helper.assertValueEqual(deposits.get(pos), entry.getValue(), "shared mixing station at " + pos);
            }
        }
        var tools = blocks(schematic(COIPonderKeys.POWERED_TOOLS));
        var anvil = new BlockPos(3, 1, 2);
        helper.assertValueEqual(id(tools.get(anvil)), "minecraft:anvil", "alloy repair");
        helper.assertValueEqual(id(tools.get(anvil.east())), "create:depot", "drill depot");
        helper.assertValueEqual(id(tools.get(anvil.west())), "create:depot", "saw depot");
        var ore = tools.get(anvil.east().south(2));
        helper.assertTrue(ore.is(Blocks.DEEPSLATE_IRON_ORE)
                && COIItems.IMPACT_DRILL.asStack().isCorrectToolForDrops(ore), "harvestable drill target");
        helper.succeed();
    }

    /** Drive the actual tutorial gantry to its end stop and inspect its unmounted barrel. */
    @GameTest(template = "test_workshop", batch = "ponder", timeoutTicks = 155)
    public static void crystalFarmingLessonCollectsOnlyRipeCrops(GameTestHelper helper) throws IOException {
        var layout = blocks(schematic(COIPonderKeys.CRYSTAL_FARMING));
        // GameTestServer picks X up to ±15 million. Create 6.0.4 uses float for the shaft
        // midpoint, so beyond 2^23 an odd end X rounds up and the carriage overshoots by
        // one block. Translate the entire scene to land on even X within our 9-wide template.
        int originX = helper.absolutePos(BlockPos.ZERO).getX();
        var offset = new BlockPos((originX & 1) == 0 ? 1 : 2, 0, 1);
        for (int x = 2; x <= 4; x++) {
            var bed = new BlockPos(x, 1, 3);
            helper.assertTrue(COIBlocks.ALLOY_CASING.has(layout.get(bed)), "casing to convert");
            helper.setBlock(offset.offset(bed), COIBlocks.CRYSTAL_BED.getDefaultState());
        }
        var comparator = offset.offset(3, 1, 2);
        helper.setBlock(comparator.below(), Blocks.STONE);
        helper.setBlock(comparator, layout.get(new BlockPos(3, 1, 2)).setValue(BlockStateProperties.POWERED, false));
        for (int x = 2; x <= 4; x++) {
            var tip = new BlockPos(x, 2, 3);
            helper.setBlock(offset.offset(tip), layout.get(tip));
        }
        for (int x = 0; x <= 5; x++) {
            var pos = new BlockPos(x, 2, 5);
            helper.setBlock(offset.offset(pos), layout.get(pos));
        }
        for (var pos : new BlockPos[]{new BlockPos(0, 2, 4), new BlockPos(0, 2, 3), new BlockPos(1, 2, 3)}) {
            helper.setBlock(offset.offset(pos), layout.get(pos));
        }
        var crop = offset.offset(3, 2, 3);
        helper.runAfterDelay(4, () -> {
            helper.assertValueEqual(helper.getBlockState(comparator).getSignal(helper.getLevel(),
                    helper.absolutePos(comparator), Direction.SOUTH), 3, "real comparator reads a small bud");
            helper.setBlock(crop, COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.getDefaultState());
        });
        helper.runAfterDelay(10, () -> {
            helper.assertValueEqual(helper.getBlockState(comparator).getSignal(helper.getLevel(),
                    helper.absolutePos(comparator), Direction.SOUTH), 15, "comparator responds to maturity");
            var drive = offset.offset(6, 2, 5);
            helper.setBlock(drive, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.WEST));
            CreativeMotorBlockEntity motor = helper.getBlockEntity(drive);
            motor.getBehaviour(ScrollValueBehaviour.TYPE).setValue(32);
        });
        helper.succeedWhen(() -> {
            var barrel = offset.offset(5, 2, 3);
            helper.assertBlockPresent(Blocks.BARREL, barrel);
            BarrelBlockEntity bin = helper.getBlockEntity(barrel);
            helper.assertValueEqual(bin.countItem(COIItems.ORIGINIUM_DUST.get()), 2, "two mature clusters harvested");
            helper.assertBlockPresent(Blocks.AIR, crop.west());
            helper.assertBlockPresent(Blocks.AIR, crop);
            helper.assertBlockPresent(COIBlocks.MEDIUM_ORIGINIUM_BUD.get(), crop.east());
            helper.assertValueEqual(helper.getBlockState(comparator).getSignal(helper.getLevel(),
                    helper.absolutePos(comparator), Direction.SOUTH), 0, "comparator reset after harvest");
        });
    }

    @GameTest(template = "empty", batch = "ponder")
    public static void factoryCutawaysFitTheSupplyPath(GameTestHelper helper) throws IOException {
        var farm = blocks(schematic(COIPonderKeys.CATALYST_SUPPLY));
        var pump = new BlockPos(2, 1, 2);
        helper.assertTrue(AllBlocks.MECHANICAL_PUMP.has(farm.get(pump)), "outlet pump");
        var outlet = pump.relative(farm.get(pump).getValue(BlockStateProperties.FACING));
        helper.assertTrue(AllBlocks.FLUID_TANK.has(farm.get(outlet))
                && COIBlocks.CRYSTAL_BED.has(farm.get(outlet.above())), "pump into the bed's tank");
        helper.assertTrue(AllBlocks.BASIN.has(farm.get(pump.east())), "pull from buffer, not mixing inputs");
        var works = blocks(schematic(COIPonderKeys.SIEVE_FEEDING));
        var hand = new BlockPos(3, 2, 0);
        helper.assertTrue(AllBlocks.DEPLOYER.has(works.get(hand)), "replacement arm");
        var face = works.get(hand).getValue(BlockStateProperties.FACING);
        var mesh = hand.relative(face, 2);
        helper.assertFalse(works.containsKey(hand.relative(face)), "clear reach");
        helper.assertTrue(COIBlocks.DUST_SIEVE.has(works.get(mesh)), "reach the mesh");
        checkAttachment(helper, works, mesh, "create:basin");
        helper.assertTrue(works.get(mesh.below()).is(Blocks.BARREL), "collect recovered dust");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "ponder")
    public static void supplyLessonStartsFromItsHoppers(GameTestHelper helper) throws IOException {
        var template = new StructureTemplate();
        template.load(BuiltInRegistries.BLOCK.asLookup(), schematic(COIPonderKeys.FUEL_SUPPLY));
        var level = helper.getLevel();
        var base = helper.absolutePos(BlockPos.ZERO);
        helper.assertTrue(template.placeInWorld(level, base, base, new StructurePlaceSettings(), level.random, 2),
                "place the fuel lesson");
        var corePos = new BlockPos(3, 3, 3);
        helper.runAfterDelay(25, () -> {
            PowerCoreBlockEntity core = helper.getBlockEntity(corePos);
            helper.assertTrue(level.hasNeighborSignal(core.getBlockPos()), "cold interlock defaults to held");
            helper.assertBlockPresent(Blocks.REDSTONE_WALL_TORCH, corePos.below(2));
            FluidTankBlockEntity tank = helper.getBlockEntity(new BlockPos(3, 2, 4));
            helper.assertValueEqual(tank.getTotalTankSize(), 8, "cutaway assembles a vessel");
            Fluid coolant = COIFluids.ORIGINIUM_COOLANT.getSource();
            tank.getTankInventory().setFluid(new FluidStack(coolant, 3000));
            BarrelBlockEntity bin = helper.getBlockEntity(new BlockPos(5, 2, 4));
            bin.setItem(0, Items.BLUE_ICE.getDefaultInstance());
            HopperBlockEntity hopper = helper.getBlockEntity(corePos.above());
            hopper.setItem(0, COIItems.PUREST_ORIGINIUM.asStack());
        });
        helper.succeedWhen(() -> {
            PowerCoreBlockEntity core = helper.getBlockEntity(corePos);
            helper.assertTrue(core.isGenerating() && core.fuelCount() == 1 && core.instability() == 0,
                    "automated supply starts the illustrated circuit");
        });
    }

    @GameTest(template = "test_workshop", batch = "ponder", timeoutTicks = 4700)
    public static void recoveryLessonPowersItsMixerAndFeedsIceBack(GameTestHelper helper) throws IOException {
        var template = new StructureTemplate();
        template.load(BuiltInRegistries.BLOCK.asLookup(), schematic(COIPonderKeys.FACTORY_RECOVERY));
        var level = helper.getLevel();
        var origin = helper.absolutePos(BlockPos.ZERO);
        helper.assertTrue(template.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.random, 2),
                "place the recovery lesson");
        var base = new BlockPos(3, 2, 4);
        var mixer = base.west().above(3);
        var pump = base.east().above(2);
        helper.runAfterDelay(25, () -> {
            FluidTankBlockEntity tank = helper.getBlockEntity(base);
            helper.assertValueEqual(tank.getTotalTankSize(), 4, "assembled tank");
            Fluid coolant = COIFluids.ORIGINIUM_COOLANT.getSource();
            tank.getTankInventory().setFluid(new FluidStack(coolant, 3000));
            CoolingChamberBlockEntity cooler = helper.getBlockEntity(base.below());
            helper.assertTrue(cooler.feed(Items.BLUE_ICE.getDefaultInstance(), false), "prime once");
            PowerCoreBlockEntity core = helper.getBlockEntity(base.north());
            for (int i = 0; i < 4; i++)
                helper.assertTrue(core.insertFuel(COIItems.PUREST_ORIGINIUM.asStack(), false), "load the core");
            BasinBlockEntity basin = helper.getBlockEntity(mixer.below(2));
            basin.getFilter().setFilter(Items.BLUE_ICE.getDefaultInstance());
            basin.inputTank.getCapability().fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE);
        });
        helper.runAfterDelay(600, () -> {
            KineticBlockEntity extractor = helper.getBlockEntity(pump);
            MechanicalMixerBlockEntity drive = helper.getBlockEntity(mixer);
            helper.assertValueEqual(Math.abs(extractor.getSpeed()), 32f, "drive the pump");
            helper.assertValueEqual(Math.abs(drive.getSpeed()), 32f, "drive the mixer");
            helper.assertTrue(drive.processingTicks > 512, "long recovery recipe runs at its intended speed");
        });
        helper.runAfterDelay(4400, () -> {
            CoolingChamberBlockEntity cooler = helper.getBlockEntity(base.below());
            helper.assertTrue(cooler.remainingTicks() > 6000, "a new ice block reached the golem");
            PowerCoreBlockEntity core = helper.getBlockEntity(base.north());
            helper.assertTrue(core.isGenerating() && core.instability() == 0, "still generating");
            helper.succeed();
        });
    }

    @GameTest(template = "test_workshop", batch = "workshop_lesson", timeoutTicks = 15000)
    public static void workshopLessonCanRestartFromItsOwnIce(GameTestHelper helper) throws IOException {
        var template = new StructureTemplate();
        template.load(BuiltInRegistries.BLOCK.asLookup(), schematic(COIPonderKeys.WORKSHOP_RESTART));
        var level = helper.getLevel();
        var origin = helper.absolutePos(BlockPos.ZERO);
        helper.assertTrue(template.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.random, 2),
                "place the workshop lesson");
        var station = new StationGameTests.Station(new WorkshopLine(helper, new BlockPos(-1, 1, 0), Rotation.NONE));
        helper.runAfterDelay(48, () -> {
            station.fillCoolant();
            station.addWater();
            station.addIce();
        });
        for (int arrival : new int[]{150, 13150}) {
            helper.runAfterDelay(arrival, () -> {
                station.assertColdStart();
                station.depot().setHeldItem(Items.COPPER_INGOT.getDefaultInstance());
                station.deliver(1);
            });
            helper.runAfterDelay(arrival + 1160, () -> {
                station.assertRunning();
                helper.assertTrue(AllItems.COPPER_SHEET.isIn(station.depot().getHeldItem()), "copper sheet");
                helper.assertTrue(station.ice().countItem(Items.BLUE_ICE) > 0, "replacement ice");
                station.depot().setHeldItem(ItemStack.EMPTY);
            });
        }
        helper.runAfterDelay(14600, helper::succeed);
    }

    @GameTest(template = "test_workshop", batch = "ponder", timeoutTicks = 1050)
    public static void surplusLessonReturnsFuelBeforeItSharesAny(GameTestHelper helper) throws IOException {
        var template = new StructureTemplate();
        template.load(BuiltInRegistries.BLOCK.asLookup(), schematic(COIPonderKeys.SURPLUS_FUEL));
        var level = helper.getLevel();
        var origin = helper.absolutePos(BlockPos.ZERO);
        helper.assertTrue(template.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.random, 2),
                "place the surplus lesson");
        var corePos = new BlockPos(3, 2, 3);
        var base = corePos.south();
        var fuel = COIItems.PUREST_ORIGINIUM;
        PowerCoreBlockEntity core = helper.getBlockEntity(corePos);
        BarrelBlockEntity barrel = helper.getBlockEntity(corePos.west().above());
        BasinBlockEntity basin = helper.getBlockEntity(corePos.east().above(3));
        NixieTubeBlockEntity gauge = helper.getBlockEntity(new BlockPos(1, 1, 2));
        var gate = corePos.west().north().above();
        helper.runAfterDelay(40, () -> {
            FluidTankBlockEntity tank = helper.getBlockEntity(base);
            Fluid coolant = COIFluids.ORIGINIUM_COOLANT.getSource();
            tank.getTankInventory().setFluid(new FluidStack(coolant, 3000));
            CoolingChamberBlockEntity cooler = helper.getBlockEntity(base.below());
            helper.assertTrue(cooler.feed(Items.BLUE_ICE.getDefaultInstance(), false), "prime the cooler");
            HopperBlockEntity hopper = helper.getBlockEntity(corePos.above());
            hopper.setItem(0, fuel.asStack(16));
        });
        helper.runAfterDelay(230, () -> {
            KineticBlockEntity arm = helper.getBlockEntity(new BlockPos(3, 4, 1));
            helper.assertValueEqual(Math.abs(arm.getSpeed()), 32f, "the reactor drives the lesson arm");
            helper.assertValueEqual(gauge.getFullText().getString(), "15", "roof link excludes the active fuel");
            helper.assertTrue(helper.getBlockState(gate).getValue(BlockStateProperties.POWERED), "torch locks exports");
            basin.getOutputInventory().setStackInSlot(0, fuel.asStack());
        });
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(barrel.isEmpty() && core.fuelReserve() == 16, "first item refuels the core");
            for (int i = 0; i < 8; i++) helper.assertTrue(core.insertFuel(fuel.asStack(), false), "warm-up");
        });
        helper.runAfterDelay(460, () -> {
            helper.assertValueEqual(gauge.getFullText().getString(), "24", "reserve reaches the upper threshold");
            helper.assertFalse(helper.getBlockState(gate).getValue(BlockStateProperties.POWERED), "export unlocked");
            basin.getOutputInventory().setStackInSlot(0, fuel.asStack());
        });
        helper.runAfterDelay(610, () -> basin.getOutputInventory().setStackInSlot(0, fuel.asStack()));
        helper.runAfterDelay(780, () -> {
            helper.assertValueEqual(barrel.countItem(fuel.get()), 1, "one new charge delivered");
            helper.assertValueEqual(core.fuelReserve(), 25, "the other returns");
            helper.succeed();
        });
    }

    private static void checkAttachment(GameTestHelper helper, Map<BlockPos, BlockState> blocks,
                                        BlockPos pos, String support) {
        var facing = blocks.get(pos).getValue(BlockStateProperties.FACING);
        helper.assertValueEqual(id(blocks.get(pos.relative(facing.getOpposite()))), support, "support at " + pos);
    }

    private static String id(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }

    private static Map<BlockPos, BlockState> blocks(CompoundTag nbt) {
        var palette = nbt.getList("palette", Tag.TAG_COMPOUND);
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        for (var tag : nbt.getList("blocks", Tag.TAG_COMPOUND)) {
            var block = (CompoundTag) tag;
            var pos = block.getList("pos", Tag.TAG_INT);
            var state = palette.getCompound(block.getInt("state"));
            blocks.put(new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2)),
                    NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), state));
        }
        return blocks;
    }

    private static CompoundTag schematic(COIPonderKeys scene) throws IOException {
        String path = TestResources.ASSETS + "ponder/" + scene.schematic() + ".nbt";
        try (var in = CreateOriginiumIndustry.class.getResourceAsStream(path)) {
            if (in == null) throw new IOException("Missing " + path);
            return NbtIo.readCompressed(in, NbtAccounter.create(2 * 1024 * 1024));
        }
    }
}
