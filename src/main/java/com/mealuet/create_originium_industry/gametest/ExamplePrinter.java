package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.schematic.WorkshopBlueprint;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.schematics.SchematicItem;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.function.Consumer;

final class ExamplePrinter {
    private ExamplePrinter() {}

    static void print(WorkshopLine line, WorkshopBlueprint plan, ItemStack[] bill,
                      int gunpowder, int deadline) throws IOException {
        var helper = line.helper();
        helper.assertValueEqual(plan.parts(), Arrays.stream(bill).mapToInt(ItemStack::getCount).sum(),
                "guide parts for " + plan.command());
        helper.assertValueEqual(plan.gunpowder(), gunpowder, "guide gunpowder for " + plan.command());
        BlockPos gun = new BlockPos(2, 2, 3);
        helper.setBlock(gun, AllBlocks.SCHEMATICANNON.getDefaultState());
        SchematicannonBlockEntity cannon = helper.getBlockEntity(gun);
        helper.setBlock(gun.east(), Blocks.BARREL);
        helper.setBlock(gun.west(), Blocks.BARREL);
        BarrelBlockEntity parts = helper.getBlockEntity(gun.east());
        BarrelBlockEntity extra = helper.getBlockEntity(gun.west());
        // A combined print can share partial stacks from both bills of materials.
        for (ItemStack stack : bill) {
            var rest = HopperBlockEntity.addItem(null, parts, stack.copy(), null);
            if (!rest.isEmpty()) rest = HopperBlockEntity.addItem(null, extra, rest, null);
            helper.assertTrue(rest.isEmpty(), "space for " + stack);
        }
        cannon.inventory.setStackInSlot(4, new ItemStack(Items.GUNPOWDER, gunpowder));
        load(helper, cannon, line.anchor(), plan, line.rotation());
        cannon.state = SchematicannonBlockEntity.State.RUNNING;
        helper.runAfterDelay(deadline, () -> {
            helper.assertTrue(AllItems.EMPTY_SCHEMATIC.isIn(cannon.inventory.getStackInSlot(1))
                    && cannon.flyingBlocks.isEmpty(), "survival print: " + cannon.statusMsg + " " + cannon.missingItem);
            helper.assertTrue(parts.isEmpty() && extra.isEmpty(), "exact bill of materials for " + plan.command());
        });
    }

    static void load(GameTestHelper helper, SchematicannonBlockEntity cannon, BlockPos anchor,
                     WorkshopBlueprint example, Rotation rotation) throws IOException {
        withBlueprint(helper, anchor, example, blueprint -> {
            blueprint.set(AllDataComponents.SCHEMATIC_ROTATION, rotation);
            cannon.inventory.setStackInSlot(0, blueprint);
            cannon.tick();
            helper.assertTrue(cannon.printer.isLoaded() && !cannon.printer.isErrored(), "load schematic");
        });
    }

    static void withBlueprint(GameTestHelper helper, BlockPos anchor, WorkshopBlueprint example,
                              Consumer<ItemStack> action) throws IOException {
        // Create reads uploaded files from disk. Use a unique test owner and remove just this fixture.
        var uploads = Files.createDirectories(FMLPaths.GAMEDIR.get().resolve("schematics/uploaded"));
        var owner = Files.createTempDirectory(uploads, "coi-test-");
        var file = example.install(owner).file();
        try {
            var blueprint = SchematicItem.create(helper.getLevel(), file.getFileName().toString(),
                    owner.getFileName().toString());
            blueprint.set(AllDataComponents.SCHEMATIC_ANCHOR, helper.absolutePos(anchor));
            blueprint.set(AllDataComponents.SCHEMATIC_DEPLOYED, true);
            action.accept(blueprint);
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(owner);
        }
    }
}
