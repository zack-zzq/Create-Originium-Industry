package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CoolingChamberBlock;
import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import com.mealuet.create_originium_industry.index.COIBlockEntityTypes;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlock;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class CoolingChamberGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);

    private CoolingChamberGameTests() {}

    @GameTest(template = "empty", batch = "snow_golem")
    public static void emptyCageCapturesOneSnowGolem(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack cage = COIBlocks.EMPTY_COOLING_CAGE.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, cage);
        var target = helper.spawn(EntityType.SNOW_GOLEM, POS);
        helper.assertTrue(cage.interactLivingEntity(player, target, InteractionHand.MAIN_HAND).consumesAction(),
                "golem captured");
        helper.assertTrue(target.isRemoved(), "no second golem");
        helper.assertTrue(player.getMainHandItem().is(COIBlocks.COOLING_CHAMBER.asItem()), "chamber in hand");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "snow_golem")
    public static void hopperSimulationDoesNotSpendIce(GameTestHelper helper) {
        helper.setBlock(POS, COIBlocks.COOLING_CHAMBER.getDefaultState());
        var level = helper.getLevel();
        var position = helper.absolutePos(POS);
        CoolingChamberBlockEntity chamber = helper.getBlockEntity(POS);
        var hopper = level.getCapability(Capabilities.ItemHandler.BLOCK, position, Direction.WEST);
        helper.assertTrue(hopper != null, "item capability");
        ItemStack blue = new ItemStack(Items.BLUE_ICE, 5);
        helper.assertValueEqual(hopper.insertItem(0, blue, true).getCount(), 4, "would take one");
        helper.assertValueEqual(chamber.coolingKind(), CoolingKind.IDLE, "simulation stays idle");
        helper.assertValueEqual(hopper.insertItem(0, blue, false).getCount(), 4, "takes one");
        helper.assertValueEqual(blue.getCount(), 5, "never mutate the input");
        helper.assertValueEqual(chamber.coolingKind(), CoolingKind.SUPER, "blue ice");
        helper.assertValueEqual(chamber.remainingTicks(), 6000, "blue ice duration");
        hopper.insertItem(0, blue, false);
        helper.assertValueEqual(hopper.insertItem(0, blue, false).getCount(), 5, "no overfill");
        helper.assertTrue(hopper.extractItem(0, 1, false).isEmpty(), "cannot extract charge");
        helper.assertFalse(hopper.isItemValid(0, Items.COAL.getDefaultInstance()), "reject fuel");
        helper.setBlock(POS, Blocks.AIR);
        helper.assertFalse(hopper.insertItem(0, Items.SNOWBALL.getDefaultInstance(), false).isEmpty(),
                "detached handler cannot eat snowballs");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "snow_golem")
    public static void thresholdSwitchReadsActiveColdInSeconds(GameTestHelper helper) {
        helper.setBlock(POS, COIBlocks.COOLING_CHAMBER.getDefaultState());
        var target = helper.absolutePos(POS);
        CoolingChamberBlockEntity chamber = helper.getBlockEntity(POS);
        var side = POS.east();
        helper.setBlock(side, AllBlocks.THRESHOLD_SWITCH.getDefaultState()
                .setValue(ThresholdSwitchBlock.FACING, Direction.WEST));
        ThresholdSwitchBlockEntity sensor = helper.getBlockEntity(side);
        sensor.updateCurrentLevel();
        helper.assertValueEqual(sensor.getTypeOfCurrentTarget(), ThresholdSwitchBlockEntity.ThresholdType.CUSTOM,
                "use cold units instead of the intake slot");
        helper.assertValueEqual(sensor.getStockLevel(), 0, "no cold on placement");
        helper.assertValueEqual(sensor.getMaxLevel(), 600, "standard chamber in seconds");
        helper.assertTrue(sensor.format(300, false).equals(chamber.format(300)), "label the GUI in seconds");
        var feeder = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, target, null);
        helper.assertTrue(feeder != null && feeder.insertItem(0, Items.ICE.getDefaultInstance(), false).isEmpty(),
                "unsided automation still feeds the chamber");
        chamber.tick();
        sensor.updateCurrentLevel();
        helper.assertValueEqual(sensor.getStockLevel(), 60, "round fractional seconds up");
        chamber.feed(Items.BLUE_ICE.getDefaultInstance(), false);
        sensor.updateCurrentLevel();
        helper.assertValueEqual(sensor.getStockLevel(), 300, "do not count the paused normal charge");
        helper.assertTrue(sensor.getState(), "release when charged");

        helper.setBlock(POS, Blocks.BARREL);
        sensor.updateCurrentLevel();
        helper.assertValueEqual(sensor.getTypeOfCurrentTarget(), ThresholdSwitchBlockEntity.ThresholdType.ITEM,
                "ordinary item targets still report items");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "snow_golem")
    public static void blueIcePausesOrdinaryCooling(GameTestHelper helper) {
        helper.setBlock(POS, COIBlocks.COOLING_CHAMBER.getDefaultState());
        CoolingChamberBlockEntity chamber = helper.getBlockEntity(POS);
        helper.assertValueEqual(chamber.limit(), 12000, "storage");
        helper.assertValueEqual(chamber.getMaxValue(), chamber.limit() / 20, "threshold range");
        stage(helper, chamber, CoolingKind.IDLE, 0);
        chamber.feed(Items.PACKED_ICE.getDefaultInstance(), false);
        chamber.feed(Items.SNOWBALL.getDefaultInstance(), false);
        stage(helper, chamber, CoolingKind.NORMAL, 7);
        helper.assertValueEqual(chamber.remainingTicks(), 5000, "snow adds time");
        chamber.feed(Items.BLUE_ICE.getDefaultInstance(), false);
        stage(helper, chamber, CoolingKind.SUPER, 15);
        var tag = chamber.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.assertValueEqual(tag.getInt("CoolingTicks"), 5000, "paused normal charge");
        tag.putInt("SuperTicks", 1);
        chamber.loadWithComponents(tag, helper.getLevel().registryAccess());
        chamber.tick();
        stage(helper, chamber, CoolingKind.NORMAL, 7);
        helper.assertValueEqual(chamber.remainingTicks(), 5000, "normal resumes without double consumption");
        helper.succeed();
    }

    private static void stage(GameTestHelper helper, CoolingChamberBlockEntity chamber, CoolingKind tier, int signal) {
        var state = helper.getBlockState(POS);
        helper.assertValueEqual(chamber.coolingKind(), tier, "actual tier");
        helper.assertValueEqual(state.getValue(CoolingChamberBlock.COOLING), tier, "visible tier");
        helper.assertValueEqual(state.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(POS)), signal, "redstone");
        helper.assertTrue(helper.getBlockEntity(POS) == chamber, "same block entity after tier change");
    }

    @GameTest(template = "empty", batch = "snow_golem")
    public static void reinforcedSavesResolveToAnOrdinaryCooler(GameTestHelper helper) {
        var legacy = ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "originium_super_cooling_chamber");
        helper.assertFalse(BuiltInRegistries.ITEM.keySet().contains(legacy), "no second item");
        helper.assertFalse(BuiltInRegistries.BLOCK.keySet().contains(legacy), "no second block");
        var old = new CompoundTag();
        old.putString("Name", legacy.toString());
        var properties = new CompoundTag();
        properties.putString("cooling", "supercooling");
        old.put("Properties", properties);
        var block = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), old);
        helper.assertTrue(COIBlocks.COOLING_CHAMBER.has(block), "save palette remaps");
        helper.assertValueEqual(block.getValue(CoolingChamberBlock.COOLING), CoolingKind.SUPER, "preserve stage");
        var stack = new CompoundTag();
        stack.putString("id", legacy.toString());
        stack.putInt("count", 3);
        var parsed = ItemStack.parseOptional(helper.getLevel().registryAccess(), stack);
        helper.assertTrue(COIBlocks.COOLING_CHAMBER.isIn(parsed) && parsed.getCount() == 3, "legacy stack preserved");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "snow_golem")
    public static void oldDurabilityNeverBecomesPermanentCooling(GameTestHelper helper) {
        var state = COIBlocks.COOLING_CHAMBER.getDefaultState();
        var old = new CoolingChamberBlockEntity(COIBlockEntityTypes.COOLING_CHAMBER.get(), BlockPos.ZERO, state);
        CompoundTag tag = new CompoundTag();
        tag.putInt("version", 1);
        tag.putInt("ChamberDurability", 800);
        old.loadWithComponents(tag, helper.getLevel().registryAccess());
        helper.assertFalse(old.isChamberActive(), "legacy chamber starts empty");
        helper.assertValueEqual(old.coolingFactor(), 0.0, "no free cooling");
        tag.putInt("SuperTicks", Integer.MAX_VALUE);
        tag.putInt("CoolingTicks", -42);
        old.loadWithComponents(tag, helper.getLevel().registryAccess());
        helper.assertValueEqual(old.remainingTicks(), old.limit(), "clamp imported data");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "snow_golem")
    public static void realMixerRechecksColdBeforeSpendingFluid(GameTestHelper helper) {
        helper.setBlock(POS.above(), AllBlocks.BASIN.getDefaultState());
        helper.setBlock(POS, COIBlocks.COOLING_CHAMBER.getDefaultState());
        BasinBlockEntity basin = helper.getBlockEntity(POS.above());
        var contents = basin.inputTank.getCapability();
        contents.fill(new FluidStack((Fluid) COIFluids.CULTURED_ORIGINIUM.getSource(), 100), IFluidHandler.FluidAction.EXECUTE);
        var mixer = new TestMixer(helper);
        var recipe = mixer.recipe("purest_originium_supercooling");
        helper.assertFalse(mixer.matches().contains(recipe), "idle");
        CoolingChamberBlockEntity chamber = helper.getBlockEntity(POS);
        chamber.feed(Items.SNOWBALL.getDefaultInstance(), false);
        helper.assertFalse(mixer.matches().contains(recipe), "cold is below supercooling");
        chamber.feed(Items.BLUE_ICE.getDefaultInstance(), false);
        helper.assertTrue(mixer.matches().contains(recipe), "mixer finds a fluid-only recipe over blue ice");
        helper.setBlock(POS, Blocks.AIR);
        mixer.apply(recipe);
        helper.assertValueEqual(contents.getFluidInTank(0).getAmount(), 100, "cold lost during mixing");
        helper.setBlock(POS, COIBlocks.COOLING_CHAMBER.getDefaultState());
        chamber = helper.getBlockEntity(POS);
        chamber.feed(Items.BLUE_ICE.getDefaultInstance(), false);
        mixer.apply(recipe);
        helper.assertTrue(contents.getFluidInTank(0).isEmpty(), "consumed exactly once");
        int count = 0;
        for (var inv : basin.getInvs()) {
            for (int i = 0; i < inv.getSlots(); i++) {
                var stack = inv.getStackInSlot(i);
                if (stack.is(COIItems.PUREST_ORIGINIUM.get())) count += stack.getCount();
            }
        }
        helper.assertValueEqual(count, 1, "purest originium");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "snow_golem")
    public static void iceBelowBasinProducesCoolant(GameTestHelper helper) {
        helper.setBlock(POS.above(), AllBlocks.BASIN.getDefaultState());
        helper.setBlock(POS, COIBlocks.COOLING_CHAMBER.getDefaultState());
        BasinBlockEntity basin = helper.getBlockEntity(POS.above());
        var contents = basin.inputTank.getCapability();
        contents.fill(new FluidStack(Fluids.WATER, 200), IFluidHandler.FluidAction.EXECUTE);
        contents.fill(new FluidStack((Fluid) COIFluids.ORIGINIUM_CATALYST.getSource(), 50), IFluidHandler.FluidAction.EXECUTE);
        var mixer = new TestMixer(helper);
        var recipe = mixer.recipe("originium_coolant");
        helper.assertFalse(mixer.matches().contains(recipe), "idle");
        CoolingChamberBlockEntity chamber = helper.getBlockEntity(POS);
        chamber.feed(Items.ICE.getDefaultInstance(), false);
        helper.assertTrue(mixer.matches().contains(recipe), "water + catalyst over regular ice");
        mixer.apply(recipe);
        int amount = 0;
        for (var tank : basin.getTanks()) {
            var fluids = tank.getCapability();
            for (int i = 0; i < fluids.getTanks(); i++) {
                var fluid = fluids.getFluidInTank(i);
                if (fluid.getFluid() == COIFluids.ORIGINIUM_COOLANT.getSource()) amount += fluid.getAmount();
            }
        }
        helper.assertValueEqual(amount, 250, "coolant volume");
        helper.succeed();
    }

    private static final class TestMixer extends MechanicalMixerBlockEntity {
        TestMixer(GameTestHelper helper) {
            super(AllBlockEntityTypes.MECHANICAL_MIXER.get(), helper.absolutePos(POS.above(3)),
                    AllBlocks.MECHANICAL_MIXER.getDefaultState());
            setLevel(helper.getLevel());
        }

        Recipe<?> recipe(String path) {
            return level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(
                    CreateOriginiumIndustry.MODID, "mixing/" + path)).orElseThrow().value();
        }

        List<Recipe<?>> matches() {
            return getMatchingRecipes();
        }

        void apply(Recipe<?> recipe) {
            currentRecipe = recipe;
            applyBasinRecipe();
        }
    }
}
