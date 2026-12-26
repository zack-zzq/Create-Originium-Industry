package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.Oridust;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.oridust.PlayerExposure;
import com.mealuet.create_originium_industry.core.oridust.internal.CrystalClusterGrowth;
import com.mealuet.create_originium_industry.core.oridust.internal.PlayerExposureHandler;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.index.COITags;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Issue #61: deterministic checks of the same growth path used by the level tick. */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class CrystalClusterGameTests {

    private CrystalClusterGameTests() {}

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void hotChunkCondensesOneItemOnlyOnce(GameTestHelper helper) {
        try (Plot plot = new Plot(helper)) {
            int high = COIConfig.DUST_LEVEL_HIGH.get();
            int cost = COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get();
            plot.dust(high - 1);
            helper.assertValueEqual(plot.grow(), 0, "below HIGH");
            plot.dust(high);
            helper.assertValueEqual(plot.grow(), 1, "at HIGH");
            helper.assertTrue(plot.state().is(COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.get()), "placed cluster");
            helper.assertValueEqual(plot.state().getValue(AmethystClusterBlock.FACING), Direction.UP, "upright");
            helper.assertValueEqual(plot.dust(), high - cost, "paid for one dust item");

            plot.dust(high + cost);
            helper.assertValueEqual(plot.grow(), 0, "occupied site");
            helper.assertValueEqual(plot.dust(), high + cost, "no charge for a failed placement");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void sustainedPollutionCannotCoverAFlatFloor(GameTestHelper helper) {
        try (Plot plot = new Plot(helper)) {
            plot.dust(8000);
            FixedRoll hits = new FixedRoll(0);
            int interval = COIConfig.CLUSTER_GROWTH_INTERVAL.get();
            for (int i = 0; i < 8; i++) {
                int count = CrystalClusterGrowth.growNearPlayers(plot.level, List.of(plot.player),
                        (i + 1L) * interval, hits);
                helper.assertValueEqual(count, i < 4 ? 1 : 0, "first visit only, attempt " + i);
            }
            for (BlockPos site : plot.sites) {
                helper.assertTrue(plot.level.getBlockState(site).is(COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.get()),
                        "one deposit in each quadrant");
            }
            helper.assertValueEqual(plot.dust(), 8000 - 4 * COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get(),
                    "four deposits paid exactly once");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void growthRespectsIntervalChanceAndSharedWindows(GameTestHelper helper) {
        try (Plot plot = new Plot(helper)) {
            plot.dust(9000);
            int interval = COIConfig.CLUSTER_GROWTH_INTERVAL.get();
            Player second = helper.makeMockPlayer(GameType.SURVIVAL);
            second.setPos(plot.player.position());
            List<Player> both = List.of(plot.player, second);
            FixedRoll miss = new FixedRoll(COIConfig.CLUSTER_GROWTH_CHANCE.get());
            helper.assertValueEqual(CrystalClusterGrowth.growNearPlayers(plot.level, both, interval - 1, miss),
                    0, "off interval");
            helper.assertValueEqual(miss.rolls, 0, "off interval does no work");
            helper.assertValueEqual(CrystalClusterGrowth.growNearPlayers(plot.level, both, interval, miss),
                    0, "failed growth roll");
            helper.assertValueEqual(miss.rolls, 1, "one roll for overlapping windows, none for eight clean chunks");
            helper.assertValueEqual(plot.dust(), 9000, "miss costs nothing");
            helper.assertTrue(plot.state().isAir(), "no deposit");

            Player spectator = helper.makeMockPlayer(GameType.SPECTATOR);
            spectator.setPos(plot.player.position());
            helper.assertValueEqual(CrystalClusterGrowth.growNearPlayers(plot.level, List.of(spectator),
                    interval, new FixedRoll(0)), 0, "spectators do not trigger growth");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void settingsGateGrowthAndConserveDust(GameTestHelper helper) {
        var dimensions = COIConfig.CLUSTER_DIMENSIONS.get();
        int cost = COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get();
        int min = COIConfig.CLUSTER_MIN_DUST.get();
        int high = COIConfig.DUST_LEVEL_HIGH.get();
        double chance = COIConfig.CLUSTER_GROWTH_CHANCE.get();
        boolean enabled = COIConfig.ENABLE_CRYSTAL_CLUSTERS.get();
        try (Plot plot = new Plot(helper)) {
            helper.assertValueEqual(dimensions, List.of("minecraft:overworld"), "Overworld only by default");
            plot.dust(5000);
            COIConfig.ENABLE_CRYSTAL_CLUSTERS.set(false);
            helper.assertValueEqual(plot.grow(), 0, "master switch");
            COIConfig.ENABLE_CRYSTAL_CLUSTERS.set(true);
            COIConfig.CLUSTER_GROWTH_CHANCE.set(0.0);
            helper.assertValueEqual(plot.grow(), 0, "zero chance even for a roll of zero");
            COIConfig.CLUSTER_GROWTH_CHANCE.set(1.0);
            COIConfig.CLUSTER_DIMENSIONS.set(List.of("minecraft:the_nether"));
            helper.assertValueEqual(plot.grow(), 0, "excluded dimension");
            COIConfig.CLUSTER_DIMENSIONS.set(List.of());
            helper.assertValueEqual(plot.grow(), 0, "empty allow-list");
            COIConfig.CLUSTER_DIMENSIONS.set(dimensions);
            COIConfig.DUST_LEVEL_HIGH.set(5001);
            helper.assertValueEqual(plot.grow(), 0, "default threshold follows live HIGH");
            COIConfig.DUST_LEVEL_HIGH.set(high);
            COIConfig.CLUSTER_MIN_DUST.set(5001);
            helper.assertValueEqual(plot.grow(), 0, "custom threshold");
            COIConfig.CLUSTER_MIN_DUST.set(1);
            COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.set(0);
            helper.assertValueEqual(plot.grow(), 0, "no free deposits when byproducts are off");
            COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.set(5001);
            helper.assertValueEqual(plot.grow(), 0, "cannot spend more dust than available");
            helper.assertValueEqual(plot.dust(), 5000, "all failed checks left dust intact");
            COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.set(5000);
            helper.assertValueEqual(plot.grow(), 1, "exactly enough dust");
            helper.assertValueEqual(plot.dust(), 0, "custom item cost");
        } finally {
            COIConfig.ENABLE_CRYSTAL_CLUSTERS.set(enabled);
            COIConfig.CLUSTER_GROWTH_CHANCE.set(chance);
            COIConfig.CLUSTER_DIMENSIONS.set(dimensions);
            COIConfig.CLUSTER_MIN_DUST.set(min);
            COIConfig.DUST_LEVEL_HIGH.set(high);
            COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.set(cost);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void depositsRespectTerrainAndFluids(GameTestHelper helper) {
        try (Plot plot = new Plot(helper)) {
            plot.dust(8000);
            plot.level.setBlockAndUpdate(plot.site, Blocks.WATER.defaultBlockState());
            helper.assertValueEqual(plot.grow(), 0, "no underwater growth");
            helper.assertTrue(plot.state().is(Blocks.WATER), "water remains");
            plot.level.setBlockAndUpdate(plot.site, Blocks.TORCH.defaultBlockState());
            helper.assertValueEqual(plot.grow(), 0, "no replacement of a torch");
            helper.assertTrue(plot.state().is(Blocks.TORCH), "torch remains");
            plot.level.removeBlock(plot.site, false);
            plot.level.setBlockAndUpdate(plot.site.below(), COIBlocks.ALLOY_CASING.getDefaultState());
            helper.assertValueEqual(plot.grow(), 0, "no deposits on factory casing");
            helper.assertValueEqual(plot.dust(), 8000, "invalid ground costs nothing");
            plot.level.setBlockAndUpdate(plot.site.below(), Blocks.DEEPSLATE.defaultBlockState());
            helper.assertValueEqual(plot.grow(), 1, "grows on deepslate below an open air block");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void caveFloorHasPriorityOverRoof(GameTestHelper helper) {
        try (Plot plot = new Plot(helper)) {
            BlockPos roof = plot.site.above(4);
            helper.assertTrue(plot.level.isEmptyBlock(roof) && plot.level.isEmptyBlock(roof.above()), "empty roof");
            try {
                plot.level.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
                plot.dust(8000);
                helper.assertValueEqual(plot.grow(), 1, "one deposit");
                helper.assertTrue(plot.state().is(COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.get()), "nearest floor");
                helper.assertTrue(plot.level.isEmptyBlock(roof.above()), "roof stays clear");
            } finally {
                plot.level.removeBlock(roof.above(), false);
                plot.level.removeBlock(roof, false);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void depositsAvoidEntitiesAndRespectVerticalRange(GameTestHelper helper) {
        try (Plot plot = new Plot(helper)) {
            plot.dust(8000);
            Vec3 center = Vec3.atBottomCenterOf(plot.site);
            ArmorStand obstacle = new ArmorStand(plot.level, center.x, center.y, center.z);
            helper.assertTrue(plot.level.addFreshEntity(obstacle), "added obstacle");
            try {
                helper.assertValueEqual(plot.grow(), 0, "entity occupies the site");
            } finally {
                obstacle.discard();
            }
            plot.player.setPos(center.add(0, 9, 0));
            helper.assertValueEqual(plot.grow(), 0, "out of reach");
            helper.assertValueEqual(plot.dust(), 8000, "no cost for either miss");
            plot.player.setPos(center.add(0, 8, 0));
            helper.assertValueEqual(plot.grow(), 1, "within reach at the range boundary");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void remoteDustCannotForceLoadChunks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos far = new ChunkPos(-20123, 19876);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(far.getMiddleBlockPosition(80)));
        helper.assertTrue(level.getChunkSource().getChunkNow(far.x, far.z) == null, "unloaded before");
        int before = OriginiumDustManager.getDust(level, far);
        try {
            OriginiumDustManager.applySimulated(level, far, 6000);
            int count = CrystalClusterGrowth.growNearPlayers(level, List.of(player),
                    COIConfig.CLUSTER_GROWTH_INTERVAL.get(), new FixedRoll(0));
            helper.assertValueEqual(count, 0, "no far growth");
            helper.assertTrue(level.getChunkSource().getChunkNow(far.x, far.z) == null, "still unloaded");
            helper.assertValueEqual(OriginiumDustManager.getDust(level, far), 6000, "no cost");
        } finally {
            OriginiumDustManager.applySimulated(level, far, before);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void contactUsesExposureGearAndRecovery(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = playerOnCluster(helper);
        ChunkPos chunk = player.chunkPosition();
        int before = OriginiumDustManager.getDust(level, chunk);
        try {
            OriginiumDustManager.applySimulated(level, chunk, 0);
            PlayerTickEvent.Post tick = new PlayerTickEvent.Post(player);
            player.tickCount = 1;
            PlayerExposureHandler.onPlayerTick(tick);
            helper.assertValueEqual(PlayerExposure.getExposure(player), 0, "no per-tick damage");
            player.tickCount = COIConfig.EFFECT_CHECK_INTERVAL.get();
            PlayerExposureHandler.onPlayerTick(tick);
            helper.assertValueEqual(PlayerExposure.getExposure(player), 4, "residual hazard after cleanup");
            player.setItemSlot(EquipmentSlot.HEAD, COIItems.ORIGINIUM_RESPIRATOR.asStack());
            player.setItemSlot(EquipmentSlot.CHEST, COIItems.ORIGINIUM_FILTER_CANISTER.asStack());
            player.tickCount *= 2;
            PlayerExposureHandler.onPlayerTick(tick);
            helper.assertValueEqual(PlayerExposure.getExposure(player), 6, "protection halves contact gain");
            player.setPos(player.position().add(1, 0, 0));
            player.tickCount += COIConfig.EFFECT_CHECK_INTERVAL.get();
            PlayerExposureHandler.onPlayerTick(tick);
            helper.assertValueEqual(PlayerExposure.getExposure(player), 1, "stepping out restores normal decay");
        } finally {
            OriginiumDustManager.applySimulated(level, chunk, before);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void airAndContactShareOneProtectionCheck(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = playerOnCluster(helper);
        ChunkPos chunk = player.chunkPosition();
        int before = OriginiumDustManager.getDust(level, chunk);
        int contact = COIConfig.CLUSTER_CONTACT_EXPOSURE.get();
        int interval = COIConfig.EFFECT_CHECK_INTERVAL.get();
        try {
            OriginiumDustManager.applySimulated(level, chunk,
                    COIConfig.DUST_EFFECT_THRESHOLD.get() + 2 * COIConfig.DUST_PER_EFFECT_LEVEL.get());
            ItemStack mask = COIItems.ORIGINIUM_RESPIRATOR.asStack();
            player.setItemSlot(EquipmentSlot.HEAD, mask);
            player.setItemSlot(EquipmentSlot.CHEST, COIItems.ORIGINIUM_FILTER_CANISTER.asStack());
            PlayerTickEvent.Post tick = new PlayerTickEvent.Post(player);
            player.tickCount = interval;
            PlayerExposureHandler.onPlayerTick(tick);
            helper.assertValueEqual(PlayerExposure.getExposure(player), 3, "half of two airborne plus four contact");
            helper.assertValueEqual(mask.getDamageValue(), 1, "one wear check for both sources");

            COIConfig.CLUSTER_CONTACT_EXPOSURE.set(0);
            player.tickCount += interval;
            PlayerExposureHandler.onPlayerTick(tick);
            helper.assertValueEqual(PlayerExposure.getExposure(player), 4, "airborne gain still works");
            OriginiumDustManager.applySimulated(level, chunk, 0);
            player.tickCount += interval;
            PlayerExposureHandler.onPlayerTick(tick);
            helper.assertValueEqual(PlayerExposure.getExposure(player), 0, "disabled contact allows recovery in place");
            helper.assertValueEqual(mask.getDamageValue(), 2, "clean air and disabled contact do not wear gear");
        } finally {
            COIConfig.CLUSTER_CONTACT_EXPOSURE.set(contact);
            OriginiumDustManager.applySimulated(level, chunk, before);
        }
        helper.succeed();
    }

    private static FakePlayer playerOnCluster(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.getDefaultState());
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "coi-contact"));
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(pos)));
        return player;
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void pickaxeRecoversDustOrIntactCluster(GameTestHelper helper) {
        BlockState cluster = COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.getDefaultState();
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        helper.assertTrue(cluster.requiresCorrectToolForDrops(), "bare hands cannot harvest a deposit");
        helper.assertTrue(cluster.is(BlockTags.MINEABLE_WITH_PICKAXE), "mineable with pickaxe");
        helper.assertTrue(pickaxe.isCorrectToolForDrops(cluster), "pickaxe harvests");
        helper.assertFalse(new ItemStack(Items.IRON_AXE).isCorrectToolForDrops(cluster), "wrong tool");
        helper.assertTrue(Blocks.STONE.defaultBlockState().is(COITags.Blocks.CRYSTAL_CLUSTER_SUBSTRATES), "stone");
        helper.assertFalse(cluster.hasBlockEntity(), "deposits have no ticker");
        var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        ItemStack fortune = pickaxe.copy();
        fortune.enchant(enchantments.getOrThrow(Enchantments.FORTUNE), 3);
        ItemStack silk = pickaxe.copy();
        silk.enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        for (ItemStack tool : List.of(pickaxe, fortune, silk)) {
            List<ItemStack> drops = Block.getDrops(cluster, helper.getLevel(), pos, null, null, tool);
            helper.assertValueEqual(drops.size(), 1, "mutually exclusive drops");
            helper.assertValueEqual(drops.getFirst().getCount(), 1, "one item per deposit");
            helper.assertTrue(drops.getFirst().is(tool == silk
                    ? COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.asItem() : COIItems.ORIGINIUM_DUST.get()), "drop " + tool);
        }
        helper.succeed();
    }

    private static final class FixedRoll extends LegacyRandomSource {
        private final double roll;
        private int rolls;
        private int nextSite;

        FixedRoll(double roll) {
            super(0);
            this.roll = roll;
        }

        @Override
        public double nextDouble() {
            rolls++;
            return roll;
        }

        @Override
        public int nextInt(int bound) {
            // Start at site 0 and cycle all sites on successive hits.
            return nextSite++ % bound;
        }
    }

    /** Isolate the four possible sites in open air above the tiny 3×3 test structures. */
    private static final class Plot implements AutoCloseable {
        final ServerLevel level;
        final Player player;
        final ChunkPos chunk;
        final BlockPos[] sites = new BlockPos[4];
        final BlockPos site;
        private final Map<ChunkPos, Integer> original = new HashMap<>();

        Plot(GameTestHelper helper) {
            level = helper.getLevel();
            BlockPos center = helper.absolutePos(new BlockPos(1, 1, 1)).above(24);
            player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setPos(Vec3.atBottomCenterOf(center));
            chunk = new ChunkPos(center);
            for (int i = 0; i < sites.length; i++) {
                BlockPos pos = CrystalClusterGrowth.growthColumn(level.getSeed(), chunk, center.getY(), i);
                helper.assertTrue(level.isEmptyBlock(pos) && level.isEmptyBlock(pos.below()), "empty test plot");
                sites[i] = pos;
            }
            site = sites[0];
            ChunkPos.rangeClosed(chunk, 1).forEach(pos -> {
                original.put(pos, OriginiumDustManager.getDust(level, pos));
                OriginiumDustManager.applySimulated(level, pos, 0);
            });
            for (BlockPos pos : sites) {
                level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            }
        }

        void dust(int value) {
            OriginiumDustManager.applySimulated(level, chunk, value);
        }

        int dust() {
            return OriginiumDustManager.getDust(level, chunk);
        }

        BlockState state() {
            return level.getBlockState(site);
        }

        int grow() {
            return CrystalClusterGrowth.growNearPlayers(level, List.of(player),
                    COIConfig.CLUSTER_GROWTH_INTERVAL.get(), new FixedRoll(0));
        }

        @Override
        public void close() {
            for (BlockPos pos : sites) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(pos.below(), Blocks.AIR.defaultBlockState());
            }
            original.forEach((pos, dust) -> OriginiumDustManager.applySimulated(level, pos, dust));
            Oridust.unmarkWritten(chunk);
        }
    }
}
