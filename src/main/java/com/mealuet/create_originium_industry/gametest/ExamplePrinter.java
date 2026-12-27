package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.schematics.SchematicItem;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Objects;

final class ExamplePrinter {
    private ExamplePrinter() {}

    static void load(GameTestHelper helper, SchematicannonBlockEntity cannon, BlockPos anchor,
                     String example, Rotation rotation) throws IOException {
        // Create reads uploaded files from disk. Use a unique test owner and remove just this fixture.
        var uploads = Files.createDirectories(FMLPaths.GAMEDIR.get().resolve("schematics/uploaded"));
        var owner = Files.createTempDirectory(uploads, "coi-test-");
        var file = owner.resolve(example + ".nbt");
        try (var stream = CreateOriginiumIndustry.class.getResourceAsStream(
                "/data/create_originium_industry/structure/example/" + file.getFileName())) {
            Files.copy(Objects.requireNonNull(stream), file);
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
