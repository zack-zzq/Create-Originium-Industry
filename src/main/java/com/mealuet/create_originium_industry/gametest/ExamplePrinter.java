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
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;

final class ExamplePrinter {
    private ExamplePrinter() {}

    static void print(WorkshopLine line, WorkshopBlueprint plan, ItemStack[] bill,
                      int gunpowder, int deadline) throws IOException {
        var helper = line.helper();
        BlockPos gun = new BlockPos(2, 2, 3);
        helper.setBlock(gun, AllBlocks.SCHEMATICANNON.getDefaultState());
        SchematicannonBlockEntity cannon = helper.getBlockEntity(gun);
        helper.setBlock(gun.east(), Blocks.BARREL);
        helper.setBlock(gun.west(), Blocks.BARREL);
        BarrelBlockEntity parts = helper.getBlockEntity(gun.east());
        BarrelBlockEntity extra = helper.getBlockEntity(gun.west());
        int slots = parts.getContainerSize();
        for (int i = 0; i < bill.length; i++) {
            if (i < slots) parts.setItem(i, bill[i]);
            else extra.setItem(i - slots, bill[i]);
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
        // Create reads uploaded files from disk. Use a unique test owner and remove just this fixture.
        var uploads = Files.createDirectories(FMLPaths.GAMEDIR.get().resolve("schematics/uploaded"));
        var owner = Files.createTempDirectory(uploads, "coi-test-");
        var file = example.install(owner).file();
        try {
            var blueprint = SchematicItem.create(helper.getLevel(), file.getFileName().toString(),
                    owner.getFileName().toString());
            blueprint.set(AllDataComponents.SCHEMATIC_ANCHOR, helper.absolutePos(anchor));
            blueprint.set(AllDataComponents.SCHEMATIC_ROTATION, rotation);
            blueprint.set(AllDataComponents.SCHEMATIC_DEPLOYED, true);
            cannon.inventory.setStackInSlot(0, blueprint);
            cannon.tick();
            helper.assertTrue(cannon.printer.isLoaded() && !cannon.printer.isErrored(), "load schematic");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(owner);
        }
    }
}
