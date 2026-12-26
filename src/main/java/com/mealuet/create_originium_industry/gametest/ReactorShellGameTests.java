package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.block.ReactorMount;
import com.mealuet.create_originium_industry.core.reactor.ReactorShell;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.mealuet.create_originium_industry.core.reactor.ReactorShell.*;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class ReactorShellGameTests {
    private ReactorShellGameTests() {}

    @GameTest(template = "empty", batch = "crank")
    public static void vesselTilesMeetOnAllSixFaces(GameTestHelper helper) {
        var origin = new BlockPos(-17, 14, 15);
        for (int w = 1; w <= 3; w++) for (int h = 1; h <= 5; h++) {
            if (w * w * h == 1) continue;
            var shell = new ReactorShell(origin.west(), origin, w, h);
            var far = origin.offset(w - 1, h - 1, w - 1);
            int count = 0;
            for (var pos : BlockPos.betweenClosed(origin, far)) {
                for (var face : Direction.values()) {
                    int mask = shell.tile(pos, face);
                    helper.assertValueEqual(mask == HIDDEN, shell.contains(pos.relative(face)), "only exterior panels");
                    if (mask == HIDDEN) continue;
                    count++;
                    Direction right = face.getAxis().isVertical() ? Direction.EAST : face.getCounterClockWise();
                    Direction up = switch (face) {
                        case UP -> Direction.NORTH;
                        case DOWN -> Direction.SOUTH;
                        default -> Direction.UP;
                    };
                    checkEdge(helper, shell, pos, mask, RIGHT, right);
                    checkEdge(helper, shell, pos, mask, LEFT, right.getOpposite());
                    checkEdge(helper, shell, pos, mask, TOP, up);
                    checkEdge(helper, shell, pos, mask, BOTTOM, up.getOpposite());
                }
            }
            helper.assertValueEqual(count, 2 * w * w + 4 * w * h, "one closed shell");
            helper.assertValueEqual(shell.tile(far.east(), Direction.UP), HIDDEN, "neighbour excluded");
        }
        helper.succeed();
    }

    private static void checkEdge(GameTestHelper helper, ReactorShell shell, BlockPos pos,
                                  int mask, int flag, Direction edge) {
        helper.assertValueEqual((mask & flag) == 0, shell.contains(pos.relative(edge)), "UV edge " + edge);
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void idleMountCoversTheControllerWithoutEditingTheTank(GameTestHelper helper) {
        var world = helper.getLevel();
        var origin = new BlockPos(2, 1, 2);
        var support = origin.offset(1, 2, 1);
        for (var p : BlockPos.betweenClosed(origin, support)) {
            helper.setBlock(p, AllBlocks.FLUID_TANK.getDefaultState());
        }
        ReactorRig.form(helper, origin);
        FluidTankBlockEntity tank = helper.getBlockEntity(origin);
        var savedState = helper.getBlockState(support);
        var pos = support.east();
        helper.setBlock(pos, COIBlocks.POWER_CORE.getDefaultState().setValue(PowerCoreBlock.FACING, Direction.EAST));
        PowerCoreBlockEntity engine = helper.getBlockEntity(pos);
        ReactorRig.charge(engine, 0, 4500);
        engine.tickReactor(world);
        var expected = new ReactorShell(engine.getBlockPos(), helper.absolutePos(origin), 2, 3);
        helper.assertValueEqual(engine.shell(), expected, "idle, no shaft and no cooler");
        var registries = world.registryAccess();
        var client = engine.getUpdateTag(registries);
        var packet = ReactorShell.read(client, engine.getBlockPos(), engine.outward(), client.getInt("TankSize"));
        helper.assertValueEqual(packet, expected, "initial tracking and late join");
        helper.assertFalse(engine.saveWithoutMetadata(registries).contains("VesselOrigin"), "mount geometry is transient");
        helper.assertValueEqual(helper.getBlockState(support), savedState, "tank windows are untouched");
        helper.setBlock(pos, Blocks.AIR);
        helper.assertValueEqual(helper.getBlockState(support), savedState, "original tank after disassembly");
        helper.assertValueEqual(tank.getTankInventory().getFluidAmount(), 4500, "fluid remains in the controller");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crank")
    public static void splitWithdrawsTheJacketAndRejoinRestoresIt(GameTestHelper helper) {
        var core = ReactorRig.place(helper, false);
        var world = helper.getLevel();
        core.tickReactor(world);
        helper.assertValueEqual(core.shell().height(), 2, "two-high column");
        var top = ReactorRig.TANK.above();
        helper.setBlock(top, Blocks.AIR);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(core.shell() == null, "single tank loses jacket");
            helper.assertTrue(ReactorMount.attachedCore(helper.getBlockEntity(ReactorRig.TANK)) == null,
                    "single tank loses the goggle readout");
            helper.assertFalse(core.getUpdateTag(world.registryAccess()).contains("VesselOrigin"), "stale shell cleared");
            helper.setBlock(top, AllBlocks.FLUID_TANK.getDefaultState());
            ReactorRig.form(helper, ReactorRig.TANK);
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(core.shell() != null && core.shell().contains(helper.absolutePos(top)), "reformed");
            helper.assertTrue(ReactorMount.attachedCore(helper.getBlockEntity(top)) == core,
                    "replacement tank shows the active owner");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "crank")
    public static void malformedOrStaleJacketsCannotPaintOtherTanks(GameTestHelper helper) {
        var data = new CompoundTag();
        var origin = new BlockPos(15, 31, 47);
        var core = origin.south(2);
        var shell = new ReactorShell(core, origin, 2, 2);
        shell.write(data);
        helper.assertTrue(ReactorShell.read(data, core, Direction.NORTH, 8) == null, "wrong attachment");
        helper.assertTrue(ReactorShell.read(data, core, Direction.SOUTH, 7) == null, "not a complete column");
        helper.assertTrue(ReactorShell.read(data, origin, Direction.NORTH, 8) == null, "core inside vessel");
        data.remove("VesselWidth");
        helper.assertTrue(ReactorShell.read(data, core, Direction.SOUTH, 8) == null, "no bounds");
        helper.succeed();
    }
}
