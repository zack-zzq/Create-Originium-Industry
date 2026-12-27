package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.schematic.WorkshopBlueprint;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class BlueprintGameTests {
    private BlueprintGameTests() {}

    @GameTest(template = "empty", batch = "fuel_line")
    public static void exportsAreRepeatableAndDoNotOverwriteEdits(GameTestHelper helper) throws IOException {
        var directory = Files.createTempDirectory("coi-blueprints-");
        try {
            for (var plan : WorkshopBlueprint.values()) {
                var id = ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "example/" + plan.id());
                var size = helper.getLevel().getStructureManager().get(id).orElseThrow().getSize();
                helper.assertValueEqual(plan.size(), size.getX() + " × " + size.getY() + " × " + size.getZ(),
                        "guide dimensions for " + plan.command());
                var first = plan.install(directory);
                helper.assertTrue(first.created() && Files.size(first.file()) > 0, "first export");
                var again = plan.install(directory);
                helper.assertTrue(!again.created() && first.file().equals(again.file()), "same file on repeat");
                var edited = Files.readAllBytes(first.file());
                edited[edited.length - 1] ^= 1;
                Files.write(first.file(), edited, StandardOpenOption.TRUNCATE_EXISTING);
                var fresh = plan.install(directory);
                helper.assertTrue(fresh.created() && !fresh.file().equals(first.file()), "use another filename");
                helper.assertTrue(Arrays.equals(edited, Files.readAllBytes(first.file())), "keep the edit intact");
                helper.assertTrue(plan.install(directory).file().equals(fresh.file()), "reuse the alternate name");
            }
        } finally {
            try (var files = Files.list(directory)) {
                for (var file : files.toList()) Files.deleteIfExists(file);
            }
            Files.deleteIfExists(directory);
        }
        helper.succeed();
    }
}
