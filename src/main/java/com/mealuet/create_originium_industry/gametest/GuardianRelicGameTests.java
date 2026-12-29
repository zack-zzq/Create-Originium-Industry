package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.entity.RuinSentinel;
import com.mealuet.create_originium_industry.index.COIEntityTypes;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.ponder.ForgePlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class GuardianRelicGameTests {
    private GuardianRelicGameTests() {}

    private record Trophy(EntityType<? extends RuinSentinel> type, Item part) {}

    private static List<Trophy> trophies() {
        return List.of(new Trophy(COIEntityTypes.RIVET_PINCER.get(), COIItems.AEGIR_PRESSURE_SCUTE.get()),
                new Trophy(COIEntityTypes.BELL_MEDUSA.get(), COIItems.AEGIR_RESONANT_MARROW.get()),
                new Trophy(COIEntityTypes.WINCH_HOUND.get(), COIItems.IBERIAN_WINCH_SPRING.get()),
                new Trophy(COIEntityTypes.FOG_LANTERN.get(), COIItems.IBERIAN_EVERBURNING_WICK.get()),
                new Trophy(COIEntityTypes.TIDE_SKIMMER.get(), COIItems.AEGIR_TRIM_FIN.get()),
                new Trophy(COIEntityTypes.BELL_WARDEN.get(), COIItems.IBERIAN_ECHO_REED.get()));
    }

    private static RuinSentinel spawn(GameTestHelper h, Trophy trophy, MobSpawnType reason) {
        var world = h.getLevel();
        var at = h.absolutePos(new BlockPos(2, 2, 2));
        var mob = trophy.type().create(world);
        mob.moveTo(at, 0, 0);
        EventHooks.finalizeMobSpawn(mob, world, world.getCurrentDifficultyAt(at), reason, null);
        mob.guard(at);
        return mob;
    }

    @GameTest(template = "test_workshop", batch = "coastal_sentries")
    public static void playerCombatRecoversTheMatchingPartAfterReload(GameTestHelper h) {
        h.assertValueEqual(recoverDrops(h, h.makeMockPlayer(GameType.SURVIVAL)).size(), 6, "six distinct parts");
        h.succeed();
    }

    static Map<Item, ItemStack> recoverDrops(GameTestHelper h, Player player) {
        return collect(h, player, trophies());
    }

    static Map<Item, ItemStack> recoverDrops(GameTestHelper h, Player player, ForgePlan plan) {
        return collect(h, player, List.of(new Trophy(plan.first.guard.get(), plan.first.trophy.get()),
                new Trophy(plan.second.guard.get(), plan.second.trophy.get())));
    }

    private static Map<Item, ItemStack> collect(GameTestHelper h, Player player, List<Trophy> guards) {
        var level = h.getLevel();
        var drops = new HashMap<Item, ItemStack>();
        for (Trophy trophy : guards) {
            var tag = spawn(h, trophy, MobSpawnType.STRUCTURE).saveWithoutId(new CompoundTag());
            var mob = trophy.type().create(level);
            mob.load(tag);
            mob.setNoAi(true);
            level.addFreshEntity(mob);
            h.assertTrue(mob.hurt(level.damageSources().playerAttack(player), 512), "defeat " + trophy.type());
            var found = level.getEntitiesOfClass(ItemEntity.class, new AABB(mob.blockPosition()).inflate(2));
            var parts = found.stream().map(ItemEntity::getItem)
                    .filter(stack -> trophies().stream().anyMatch(t -> stack.is(t.part()))).toList();
            h.assertTrue(parts.size() == 1 && parts.getFirst().is(trophy.part())
                    && parts.getFirst().getCount() == 1, "one matching relic for " + trophy.type());
            drops.put(trophy.part(), parts.getFirst().copy());
            found.forEach(ItemEntity::discard);
            mob.discard();
        }
        return drops;
    }

    @GameTest(template = "test_workshop", batch = "coastal_sentries")
    public static void onlyCreditedLandmarkKillsPayRelicsAndLootingIsBounded(GameTestHelper h) {
        var level = h.getLevel();
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var blade = new ItemStack(Items.DIAMOND_SWORD);
        blade.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.LOOTING), 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, blade);
        for (Trophy trophy : trophies()) {
            for (var reason : List.of(MobSpawnType.STRUCTURE, MobSpawnType.SPAWN_EGG, MobSpawnType.SPAWNER)) {
                var mob = spawn(h, trophy, reason);
                var loot = level.getServer().reloadableRegistries().getLootTable(mob.getLootTable());
                for (boolean credited : List.of(false, true)) {
                    var builder = new LootParams.Builder(level)
                            .withParameter(LootContextParams.THIS_ENTITY, mob)
                            .withParameter(LootContextParams.ORIGIN, mob.position())
                            .withParameter(LootContextParams.DAMAGE_SOURCE, credited
                                    ? level.damageSources().playerAttack(player) : level.damageSources().fall());
                    if (credited) builder.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                            .withParameter(LootContextParams.ATTACKING_ENTITY, player);
                    var params = builder.create(LootContextParamSets.ENTITY);
                    boolean eligible = credited && reason == MobSpawnType.STRUCTURE;
                    boolean bonus = false;
                    for (long seed = 1; seed <= 16; ++seed) {
                        var stacks = loot.getRandomItems(params, seed);
                        int count = stacks.stream().filter(s -> s.is(trophy.part())).mapToInt(ItemStack::getCount).sum();
                        h.assertTrue(eligible ? count == 1 || count == 2 : count == 0, reason + " drop " + count);
                        bonus |= count == 2;
                    }
                    if (eligible) h.assertTrue(bonus, "Looting bonus " + trophy.part());
                }
            }
        }
        h.succeed();
    }
}
