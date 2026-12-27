package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.schematic.WorkshopBlueprint;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.schematics.SchematicItem;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;

final class ExamplePrinter {
    private ExamplePrinter() {}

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
