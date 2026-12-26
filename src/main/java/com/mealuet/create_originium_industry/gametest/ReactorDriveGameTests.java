package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.block.ReactorShaftBlock;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.reactor.SliderCrank;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3f;

import static com.mealuet.create_originium_industry.gametest.ReactorRig.*;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class ReactorDriveGameTests {
    private ReactorDriveGameTests() {}

    @GameTest(template = "test_workshop", batch = "crank")
    public static void pistonAndCrankPinsStayJoinedForAllMounts(GameTestHelper helper) {
        for (Direction out : Direction.values()) for (Direction.Axis axis : Direction.Axis.values()) {
            if (axis == out.getAxis()) continue;
            var orientation = SliderCrank.orientation(out, axis);
            var shaft = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE).step();
            helper.assertTrue(new Vector3f(1, 0, 0).rotate(orientation).distance(shaft) < 1e-5, "shaft aligned");
            for (int degrees = -360; degrees <= 360; degrees += 3) {
                float angle = (float) Math.toRadians(degrees);
                var motion = SliderCrank.at(angle);
                var pin = new Vector3f(0, 0, SliderCrank.RADIUS).rotateX(angle)
                        .add(0, 0, 2).rotate(orientation);
                var rodEnd = new Vector3f(0, 0, SliderCrank.ROD).rotateX(motion.inclination())
                        .add(0, 0, motion.travel()).rotate(orientation);
                helper.assertTrue(pin.distance(rodEnd) < 1e-5, "rod stays attached at " + degrees);
                helper.assertTrue(motion.travel() >= .625f && motion.travel() <= 1.125f, "piston stroke");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void noArbitraryCasingOrSingleTankPower(GameTestHelper helper) {
        var world = helper.getLevel();
        helper.setBlock(TANK, COIBlocks.CORE_HOUSING.getDefaultState());
        var state = COIBlocks.POWER_CORE.getDefaultState().setValue(PowerCoreBlock.FACING, Direction.EAST);
        helper.assertFalse(state.canSurvive(world, helper.absolutePos(CORE)), "housing cannot mount a core");
        helper.setBlock(CORE, state);
        helper.setBlock(SHAFT, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Direction.Axis.Z));
        cool(helper, COOLER);
        PowerCoreBlockEntity core = helper.getBlockEntity(CORE);
        core.configureForGameTest(2, 4000, 0, 0, 0);
        core.tickReactor(world);
        helper.assertFalse(core.isGenerating(), "retired standalone layout");
        helper.setBlock(TANK, AllBlocks.FLUID_TANK.getDefaultState());
        charge(core, 1, 4000);
        core.tickReactor(world);
        helper.assertFalse(core.isGenerating(), "one tank");
        helper.assertTrue(AllBlocks.SHAFT.has(helper.getBlockState(SHAFT)), "ordinary shaft");
        helper.setBlock(TANK.above(), AllBlocks.FLUID_TANK.getDefaultState());
        form(helper, TANK);
        core.tickReactor(world);
        helper.assertTrue(core.isGenerating(), "paired tanks");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void wrongAxisAndObstructionsDoNotEatFuel(GameTestHelper helper) {
        var core = place(helper, true);
        charge(core, 1, 3000);
        var world = helper.getLevel();
        helper.setBlock(SHAFT, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Direction.Axis.X));
        core.tickReactor(world);
        helper.assertFalse(core.isRunning(), "parallel shaft");
        helper.setBlock(CORE.east(), Blocks.GLASS);
        helper.setBlock(SHAFT, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Direction.Axis.Y));
        core.tickReactor(world);
        helper.assertFalse(core.isRunning(), "glass in rod path");
        helper.assertTrue(AllBlocks.SHAFT.has(helper.getBlockState(SHAFT)), "shaft is not claimed");
        helper.assertValueEqual(core.saveWithoutMetadata(world.registryAccess()).getInt("FuelTicks"), 0, "fuel intact");
        helper.setBlock(CORE.east(), Blocks.AIR);
        core.tickReactor(world);
        helper.assertTrue(core.isGenerating(), "accepted vertical cross-shaft");
        helper.setBlock(CORE.east(), Blocks.STONE);
        core.tickReactor(world);
        helper.assertFalse(core.isGenerating(), "blocked crank stops immediately");
        helper.assertTrue(AllBlocks.SHAFT.has(helper.getBlockState(SHAFT)), "shaft released");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void wetShaftSurvivesDisassemblyWithoutDuplication(GameTestHelper helper) {
        var core = place(helper, true);
        charge(core, 1, 3000);
        var original = helper.getBlockState(SHAFT).setValue(BlockStateProperties.WATERLOGGED, true);
        helper.setBlock(SHAFT, original);
        core.tickReactor(helper.getLevel());
        var linked = helper.getBlockState(SHAFT);
        helper.assertTrue(ReactorShaftBlock.belongsTo(linked, Direction.EAST), "claimed by mount");
        helper.assertTrue(linked.getValue(BlockStateProperties.WATERLOGGED), "still waterlogged");
        var drops = Block.getDrops(linked, helper.getLevel(),
                helper.absolutePos(SHAFT), shaft(helper));
        helper.assertTrue(drops.size() == 1 && AllBlocks.SHAFT.isIn(drops.getFirst()), "one Create shaft");
        helper.setBlock(CORE, Blocks.AIR);
        helper.assertValueEqual(helper.getBlockState(SHAFT), original, "orientation and water restored");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void lossOfBottomCoolingCutsPowerAndRestoresOnBlueIce(GameTestHelper helper) {
        var core = place(helper, false);
        var world = helper.getLevel();
        charge(core, 1, 3000);
        core.tickReactor(world);
        helper.assertFalse(core.isRunning(), "cold required to ignite");
        var cooler = cool(helper, COOLER);
        core.tickReactor(world);
        helper.assertTrue(core.isGenerating(), "normal");
        var saved = cooler.saveWithoutMetadata(world.registryAccess());
        saved.putInt("CoolingTicks", 1);
        cooler.loadWithComponents(saved, world.registryAccess());
        cooler.tick();
        core.tickReactor(world);
        helper.assertTrue(core.isRunning() && !core.isGenerating(), "residual heat but no output");
        helper.assertValueEqual(shaft(helper).getGeneratedSpeed(), 0f, "disconnected from power");
        helper.assertTrue(core.instability() > 0, "risk rises");
        cooler.feed(Items.BLUE_ICE.getDefaultInstance(), false);
        core.tickReactor(world);
        helper.assertTrue(core.isGenerating(), "generation resumes");
        helper.assertValueEqual(core.snapshot().cooling(), 2.5, "uses active tier");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void runsOnUpperTankAndDrivesExistingNetwork(GameTestHelper helper) {
        place(helper, true);
        helper.setBlock(CORE, Blocks.AIR);
        helper.setBlock(CORE.above(), COIBlocks.POWER_CORE.getDefaultState().setValue(PowerCoreBlock.FACING, Direction.EAST));
        var cross = AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Direction.Axis.Z);
        helper.setBlock(SHAFT.above(), cross);
        helper.setBlock(SHAFT.above().south(), cross);
        PowerCoreBlockEntity core = helper.getBlockEntity(CORE.above());
        charge(core, 1, 3000);
        core.tickReactor(helper.getLevel());
        KineticBlockEntity follower = helper.getBlockEntity(SHAFT.above().south());
        helper.assertValueEqual(follower.getTheoreticalSpeed(), COIConfig.reactorGeneratedRpm(), "propagates to neighbour");
        core.reverse();
        helper.assertValueEqual(follower.getTheoreticalSpeed(), -COIConfig.reactorGeneratedRpm(), "reversed");
        core.extractFuel();
        helper.assertValueEqual(follower.getTheoreticalSpeed(), 0f, "no ghost power");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void tanksAndPipesShareOneConservedInventory(GameTestHelper helper) {
        var world = helper.getLevel();
        var core = place(helper, true);
        var pipe = core.fluidHandler();
        Fluid coolant = COIFluids.ORIGINIUM_COOLANT.getSource();
        var water = new FluidStack(Fluids.WATER, 4000);
        helper.assertValueEqual(pipe.fill(new FluidStack(Fluids.LAVA, 4000), FluidAction.EXECUTE), 0, "reject lava");
        helper.assertValueEqual(pipe.fill(water, FluidAction.SIMULATE), 4000, "simulate");
        helper.assertTrue(tank(helper).isEmpty(), "no double insert");
        helper.assertValueEqual(pipe.fill(water, FluidAction.EXECUTE), 4000, "insert into Create tank");
        core.insertFuel(COIItems.PUREST_ORIGINIUM.asStack(), false);
        core.tickReactor(world);
        helper.assertValueEqual(core.snapshot().stability(), 0.0, "four buckets of water are borderline");
        helper.assertValueEqual(tank(helper).getFluidAmount(), 3990, "real tank drained once");
        helper.assertValueEqual(core.coolantTank().getFluidAmount(), 10, "product isolated");
        for (int i = 1; i < 400; i++) core.tickReactor(world);
        helper.assertValueEqual(tank(helper).getFluidAmount(), 4000, "returns converted fluid");
        helper.assertTrue(tank(helper).getFluid().getFluid() == coolant, "coolant replaces depleted water");
        helper.assertTrue(core.coolantTank().isEmpty(), "no duplicate in core");
        helper.assertValueEqual(pipe.drain(5000, FluidAction.EXECUTE).getAmount(), 4000, "exact recovery");
        core.tickReactor(world);
        helper.assertFalse(core.isGenerating(), "drained");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void multipleCoresDoNotMultiplyOneTankBudget(GameTestHelper helper) {
        var world = helper.getLevel();
        var first = place(helper, true);
        charge(first, 1, 3000);
        first.tickReactor(world);
        helper.setBlock(CORE.above(), helper.getBlockState(CORE));
        helper.setBlock(SHAFT.above(), AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Direction.Axis.Z));
        PowerCoreBlockEntity second = helper.getBlockEntity(CORE.above());
        second.insertFuel(COIItems.PUREST_ORIGINIUM.asStack(), false);
        second.tickReactor(world);
        helper.assertTrue(first.isGenerating() && !second.isRunning(), "one generator");
        helper.assertTrue(first.shell() != null && second.shell() == null, "one jacket owner");
        helper.assertTrue(AllBlocks.SHAFT.has(helper.getBlockState(SHAFT.above())), "second shaft untouched");
        helper.setBlock(CORE, Blocks.AIR);
        second.tickReactor(world);
        helper.assertTrue(second.isGenerating(), "new owner after removal");
        helper.assertValueEqual(second.shell().owner(), second.getBlockPos(), "jacket follows the new owner");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void boilersAndOtherFluidsAreOffLimits(GameTestHelper helper) {
        var world = helper.getLevel();
        var core = place(helper, true);
        charge(core, 2, 3000);
        FluidTankBlockEntity base = helper.getBlockEntity(TANK);
        base.boiler.attachedEngines = 1;
        core.tickReactor(world);
        helper.assertFalse(core.isRunning(), "steam engine present");
        helper.assertTrue(core.shell() == null, "steam boiler keeps its own casing");
        helper.assertTrue(core.fluidHandler().drain(500, FluidAction.EXECUTE).isEmpty(), "boiler supply reserved");
        base.boiler.attachedEngines = 0;
        tank(helper).setFluid(new FluidStack(Fluids.LAVA, 1000));
        core.tickReactor(world);
        helper.assertFalse(core.isRunning(), "lava is not a coolant");
        core.triggerMeltdown(world);
        helper.assertTrue(tank(helper).getFluid().getFluid() == Fluids.LAVA
                && tank(helper).getFluidAmount() == 1000, "meltdown cannot transmute foreign fluid");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void wideTankCountsOnlyFootprintAndSupportsTopMounts(GameTestHelper helper) {
        var world = helper.getLevel();
        for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) {
            helper.setBlock(TANK.offset(x, 0, z), AllBlocks.FLUID_TANK.getDefaultState());
        }
        form(helper, TANK);
        var mount = TANK.above();
        helper.setBlock(mount, COIBlocks.POWER_CORE.getDefaultState().setValue(PowerCoreBlock.FACING, Direction.UP));
        helper.setBlock(mount.above(2), AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Direction.Axis.X));
        PowerCoreBlockEntity core = helper.getBlockEntity(mount);
        cool(helper, COOLER.east(2));
        charge(core, 1, 3000);
        core.tickReactor(world);
        helper.assertFalse(core.isRunning(), "outside footprint cannot cool");
        cool(helper, COOLER.south().east());
        core.tickReactor(world);
        helper.assertTrue(core.isGenerating(), "opposite corner cools whole controller");
        helper.assertValueEqual(core.snapshot().cooling(), 1.0, "off-grid chamber excluded");
        cool(helper, COOLER);
        core.tickReactor(world);
        helper.assertValueEqual(core.snapshot().cooling(), 2.0, "second chamber counts exactly once");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void breakingCorePreservesOnlyItsOwnProductBuffers(GameTestHelper helper) {
        var world = helper.getLevel();
        var core = place(helper, true);
        charge(core, 2, 3000);
        core.configureForGameTest(2, 640, 440, 240, 0);
        var state = helper.getBlockState(CORE);
        var drops = Block.getDrops(state, world, core.getBlockPos(), core);
        helper.assertTrue(drops.size() == 1 && COIBlocks.POWER_CORE.isIn(drops.getFirst()), "one core");
        helper.setBlock(CORE, Blocks.AIR);
        helper.setBlock(CORE, state);
        var pos = helper.absolutePos(CORE);
        helper.assertTrue(BlockItem.updateCustomBlockEntityTag(world, null, pos, drops.getFirst()), "restore products");
        PowerCoreBlockEntity fresh = helper.getBlockEntity(CORE);
        helper.assertValueEqual(fresh.coolantTank().getFluidAmount(), 640, "coolant retained");
        helper.assertValueEqual(fresh.waterTank().getFluidAmount(), 440, "water retained");
        helper.assertValueEqual(fresh.hotWaterTank().getFluidAmount(), 240, "hot water retained");
        helper.assertValueEqual(tank(helper).getFluidAmount(), 3000, "main tank untouched");
        helper.assertValueEqual(fresh.fuelCount(), 0, "no duplication of dropped fuel");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void bracketedShaftRemainsIntact(GameTestHelper helper) {
        var world = helper.getLevel();
        var core = place(helper, true);
        charge(core, 1, 3000);
        KineticBlockEntity axle = helper.getBlockEntity(SHAFT);
        var bracket = axle.getBehaviour(BracketedBlockEntityBehaviour.TYPE);
        bracket.applyBracket(AllBlocks.METAL_BRACKET.getDefaultState());
        core.tickReactor(world);
        helper.assertTrue(helper.getBlockEntity(SHAFT) == axle && bracket.isBracketPresent(), "kept bracket");
        helper.assertFalse(core.isGenerating(), "wait for a plain shaft");
        bracket.removeBracket(false);
        core.tickReactor(world);
        helper.assertTrue(core.isGenerating(), "attaches after bracket removal");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void interruptionCannotRefundOrSpendAFreshCharge(GameTestHelper helper) {
        var world = helper.getLevel();
        var core = place(helper, true);
        charge(core, 2, 3000);
        core.tickReactor(world);
        helper.setBlock(SHAFT, Blocks.AIR);
        for (int i = 0; i < 10; i++) core.tickReactor(world);
        var tag = core.saveWithoutMetadata(world.registryAccess());
        helper.assertValueEqual(tag.getInt("FuelTicks"), 1, "no burn without a shaft");
        helper.assertTrue(core.extractFuel().is(COIItems.PUREST_ORIGINIUM.get()), "one intact item");
        helper.assertTrue(core.extractFuel().isEmpty(), "partially burned fuel is spent");
        helper.assertTrue(core.extractFuel().isEmpty(), "no further refund");
        helper.assertFalse(core.isRunning(), "quenched");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void twoEnginesCannotFightOverTheSameShaft(GameTestHelper helper) {
        var world = helper.getLevel();
        var first = place(helper, true);
        charge(first, 1, 3000);
        first.tickReactor(world);
        var other = SHAFT.east(2);
        helper.setBlock(other.east(), AllBlocks.FLUID_TANK.getDefaultState());
        helper.setBlock(other.east().above(), AllBlocks.FLUID_TANK.getDefaultState());
        form(helper, other.east());
        cool(helper, other.east().below());
        helper.setBlock(other, helper.getBlockState(CORE).setValue(PowerCoreBlock.FACING, Direction.WEST));
        PowerCoreBlockEntity second = helper.getBlockEntity(other);
        charge(second, 1, 3000);
        second.tickReactor(world);
        helper.assertTrue(first.isGenerating() && !second.isRunning(), "one crank owner");
        helper.assertTrue(ReactorShaftBlock.belongsTo(helper.getBlockState(SHAFT), Direction.EAST), "first owner unchanged");
        helper.setBlock(CORE, Blocks.AIR);
        second.tickReactor(world);
        helper.assertTrue(second.isGenerating(), "second assembly acquired released shaft");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void bucketsAndPipesCombineMatchingProductsWithTheTank(GameTestHelper helper) {
        var world = helper.getLevel();
        var core = place(helper, true);
        var pipe = core.fluidHandler();
        Fluid coolant = COIFluids.ORIGINIUM_COOLANT.getSource();
        for (boolean bucket : new boolean[]{false, true}) {
            pipe.fill(new FluidStack(Fluids.WATER, 4000), FluidAction.EXECUTE);
            core.insertFuel(COIItems.PUREST_ORIGINIUM.asStack(), false);
            core.tickReactor(world);
            core.extractFuel();
            pipe.drain(new FluidStack(Fluids.WATER, 4000), FluidAction.EXECUTE);
            pipe.fill(new FluidStack(coolant, 990), FluidAction.EXECUTE);

            var request = new FluidStack(coolant, 1000);
            helper.assertValueEqual(pipe.drain(request, FluidAction.SIMULATE).getAmount(), 1000, "typed probe");
            helper.assertValueEqual(pipe.drain(1000, FluidAction.SIMULATE).getAmount(), 1000, "untyped probe");
            helper.assertValueEqual(core.coolantTank().getFluidAmount(), 10, "buffer unchanged");
            helper.assertValueEqual(tank(helper).getFluidAmount(), 990, "tank unchanged");
            if (bucket) {
                var fill = FluidUtil.tryFillContainer(Items.BUCKET.getDefaultInstance(), pipe, Integer.MAX_VALUE, null, true);
                helper.assertTrue(fill.isSuccess() && fill.getResult().is(coolant.getBucket()), "one coolant bucket");
            } else {
                helper.assertValueEqual(pipe.drain(request, FluidAction.EXECUTE).getAmount(), 1000, "one pipe transfer");
            }
            helper.assertTrue(tank(helper).isEmpty() && core.coolantTank().isEmpty(), "charged exactly once");
        }
        charge(core, 0, 1400);
        core.configureForGameTest(0, 0, 10, 0, 0);
        var full = pipe.drain(1000, FluidAction.EXECUTE);
        helper.assertTrue(full.getFluid() == coolant && full.getAmount() == 1000, "skip incompatible residue");
        helper.assertValueEqual(core.waterTank().getFluidAmount(), 10, "no mixing");
        helper.assertValueEqual(tank(helper).getFluidAmount(), 400, "remainder");
        helper.succeed();
    }
}
