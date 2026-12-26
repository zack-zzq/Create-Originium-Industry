package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.compat.recipeviewer.ClientViewerData;
import com.mealuet.create_originium_industry.compat.recipeviewer.DustEmissionDisplay;
import com.mealuet.create_originium_industry.compat.recipeviewer.ReactorInfoDisplay;
import com.mealuet.create_originium_industry.compat.recipeviewer.RecipeViewerEntries;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerData;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerPage;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.DustEmissionIndex;
import com.mealuet.create_originium_industry.core.purest.BasinProcessSpec;
import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import com.mealuet.create_originium_industry.network.ViewerSyncPayload;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.VarInt;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.Map;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class ViewerSyncGameTests {
    private static final ResourceLocation MILLING = id("milling/raw_originium_milling");

    private ViewerSyncGameTests() {}

    @GameTest(template = "empty", batch = "viewer_sync")
    public static void serverSettingsAndGatesReachViewerWithoutLocalOverrides(GameTestHelper helper) {
        var amounts = new HashMap<ResourceLocation, Integer>();
        amounts.put(MILLING, 917);
        amounts.put(id("mixing/catalyst_mixing"), 0);
        var gates = new BasinProcessSpec(true, CoolingKind.SUPER, true);
        var remote = new ViewerData(Map.of(id("mixing/filtered_molten_originium"), gates), amounts,
                Map.of(id("raw_originium"), 7), Map.of(id("dust_producing"), 13), 1499, 9000);
        amounts.clear();
        ViewerData decoded = roundTrip(helper, remote);
        helper.assertValueEqual(decoded, remote, "all four maps and reactor values round trip");
        var entries = new RecipeViewerEntries(helper.getLevel().getRecipeManager(), decoded);
        helper.assertValueEqual(entries.basinProcesses().size(), 1, "remote gates replace local gates");
        helper.assertValueEqual(entries.basinProcesses().getFirst().spec(), gates, "all requirements survive");
        var emissions = entries.dustEmissions();
        helper.assertValueEqual(emissions.size(), 4, "recipe, item and tag amounts");
        helper.assertTrue(emissions.stream().anyMatch(d -> d.id().equals(MILLING) && d.amount() == 917
                && !d.inputs().isEmpty()), "server milling override with synced recipe inputs");
        helper.assertTrue(emissions.stream().anyMatch(d -> d.kind() == DustEmissionDisplay.Kind.RECIPE
                && d.amount() == 0), "explicit zero remains visible");
        helper.assertTrue(entries.reactorInfo().stream().anyMatch(d -> d.kind() == ReactorInfoDisplay.Kind.FUEL
                && d.fuelTicks() == 1499), "server fuel time");
        helper.assertTrue(entries.reactorInfo().stream().anyMatch(d -> d.kind() == ReactorInfoDisplay.Kind.COOLING
                && d.inputs().getFirst() instanceof ViewerPage.FluidSlot fluid && fluid.choices().getFirst().getAmount() == 9000), "server tank capacity");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "viewer_sync")
    public static void reloadAndDisconnectDiscardOldMappings(GameTestHelper helper) {
        int initial = DustEmissionIndex.getRecipeAmount(MILLING);
        try {
            var first = roundTrip(helper, ViewerData.fromServer());
            ClientViewerData.replace(first);
            helper.assertValueEqual(ClientViewerData.get().recipes().get(MILLING),
                    COIConfig.DUST_FROM_MILLING.get(), "server config applied at capture");
            ClientViewerData.replace(new ViewerData(Map.of(), Map.of(id("new"), 14), Map.of(), Map.of(), 1, 100));
            helper.assertFalse(ClientViewerData.get().recipes().containsKey(MILLING), "reload replaces old ids");
            helper.assertTrue(ClientViewerData.get().processes().isEmpty(), "old gates evicted");
            helper.assertValueEqual(DustEmissionIndex.getRecipeAmount(MILLING), initial, "gameplay index untouched");
        } finally {
            ClientViewerData.clear();
        }
        helper.assertTrue(ClientViewerData.get().recipes().isEmpty(), "no previous world on disconnect");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "viewer_sync")
    public static void serverProductionToggleChangesAmountsWithoutDroppingRows(GameTestHelper helper) {
        boolean enabled = COIConfig.ENABLE_DUST_PRODUCTION.get();
        int milling = COIConfig.DUST_FROM_MILLING.get();
        try {
            COIConfig.ENABLE_DUST_PRODUCTION.set(true);
            COIConfig.DUST_FROM_MILLING.set(83);
            var active = ViewerData.fromServer();
            helper.assertValueEqual(active.recipes().get(MILLING), 83, "override wins over mapping");
            COIConfig.ENABLE_DUST_PRODUCTION.set(false);
            var disabled = roundTrip(helper, ViewerData.fromServer());
            helper.assertValueEqual(disabled.recipes().keySet(), active.recipes().keySet(), "retain recipe ids");
            helper.assertValueEqual(disabled.tags().keySet(), active.tags().keySet(), "retain tag ids");
            helper.assertTrue(disabled.recipes().values().stream().allMatch(n -> n == 0), "no recipe dust");
            helper.assertTrue(disabled.tags().values().stream().allMatch(n -> n == 0), "no tag dust");
        } finally {
            COIConfig.DUST_FROM_MILLING.set(milling);
            COIConfig.ENABLE_DUST_PRODUCTION.set(enabled);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "viewer_sync")
    public static void oversizedMappingsCannotBlockLoginOrAllocateUnboundedMaps(GameTestHelper helper) {
        var tooLarge = new ViewerData(Map.of(), Map.of(id("a".repeat(32768)), 17), Map.of(), Map.of(), 1, 100);
        helper.assertTrue(roundTrip(helper, tooLarge).recipes().isEmpty(), "oversized ids omit viewer mappings");
        var buffer = Unpooled.buffer();
        try {
            VarInt.write(buffer, Integer.MAX_VALUE);
            ViewerSyncPayload.STREAM_CODEC.decode(buffer);
            helper.fail("unbounded map length accepted");
        } catch (DecoderException expected) {
            helper.succeed();
        } finally {
            buffer.release();
        }
    }

    @GameTest(template = "empty", batch = "viewer_sync")
    public static void largeSupercoolingPackFitsAndInvalidTierIsRejected(GameTestHelper helper) {
        var rules = new HashMap<ResourceLocation, BasinProcessSpec>();
        var rule = new BasinProcessSpec(true, CoolingKind.SUPER, true);
        for (int i = 0; i < 16_000; i++) {
            String suffix = Integer.toString(i);
            rules.put(ResourceLocation.fromNamespaceAndPath("test", "x".repeat(45 - suffix.length()) + suffix), rule);
        }
        var data = new ViewerData(rules, Map.of(), Map.of(), Map.of(), 1200, 4000);
        var buffer = Unpooled.buffer();
        try {
            ViewerSyncPayload.STREAM_CODEC.encode(buffer, ViewerSyncPayload.from(data));
            helper.assertTrue(buffer.readableBytes() <= 1_048_576, "encoded payload fits in 1 MiB");
            helper.assertValueEqual(ViewerSyncPayload.STREAM_CODEC.decode(buffer).data().processes().size(),
                    rules.size(), "all valid rules survive");
            buffer.clear();
            VarInt.write(buffer, 1);
            ResourceLocation.STREAM_CODEC.encode(buffer, MILLING);
            buffer.writeBoolean(false);
            buffer.writeByte(3);
            buffer.writeBoolean(false);
            for (int i = 0; i < 5; i++) VarInt.write(buffer, 0);
            ViewerSyncPayload.STREAM_CODEC.decode(buffer);
            helper.fail("unknown cooling tier accepted");
        } catch (DecoderException expected) {
            helper.assertTrue(expected.getMessage().contains("Unknown cooler stage"), "decoder rejects unknown tier");
            helper.succeed();
        } finally {
            buffer.release();
        }
    }

    private static ViewerData roundTrip(GameTestHelper helper, ViewerData data) {
        var buffer = Unpooled.buffer();
        try {
            ViewerSyncPayload.STREAM_CODEC.encode(buffer, ViewerSyncPayload.from(data));
            var result = ViewerSyncPayload.STREAM_CODEC.decode(buffer);
            helper.assertFalse(buffer.isReadable(), "complete viewer packet read");
            return result.data();
        } finally {
            buffer.release();
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, path);
    }
}
