package com.mealuet.create_originium_industry.gametest;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.DustMeterBlockEntity;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.block.ReactorMount;
import com.mealuet.create_originium_industry.compat.WorldSpace;
import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.core.a11y.AccessibilityCues;
import com.mealuet.create_originium_industry.core.audio.IndustrialSoundPolicy;
import com.mealuet.create_originium_industry.core.oridust.DustLevel;
import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.reactor.StabilityMath;
import com.mealuet.create_originium_industry.index.COIAttachments;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Coverage for issue #60: CLIENT accessibility knobs, non-color critical-state
 * cues, and goggle / HUD / particle defaults that preserve current feel.
 */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class AccessibilityGameTests {

    private AccessibilityGameTests() {}

    @GameTest(template = "empty", batch = "a11y")
    public static void defaultsPreserveCurrentFeel(GameTestHelper helper) {
        helper.assertFalse(COIClientOptions.reduceFlicker(), "reduceFlicker off");
        helper.assertFalse(COIClientOptions.highContrastIndicators(), "highContrast off");
        helper.assertFalse(COIClientOptions.nonColorAlerts(), "nonColor off");
        helper.assertFalse(COIClientOptions.simplifyParticles(), "simplify off");
        helper.assertValueEqual(COIClientOptions.particleDensity(), 0.4, "particle density");
        helper.assertValueEqual(COIClientOptions.particleCount(10), 4, "0.4 * 10");
        helper.assertValueEqual(COIClientOptions.particlePeriod(), 4, "spawn every 4 ticks");
        helper.assertTrue(COIClientOptions.pulseAudio(), "alarm still pulses");
        helper.assertValueEqual(
                AccessibilityCues.indicatorBackgroundAlpha(false, false, 0x55),
                0x55,
                "HUD still pulses"
        );

        Component risk = AccessibilityCues.dustRiskLabel(DustLevel.HIGH, false, false);
        helper.assertTrue(hasKey(risk, DustLevel.HIGH.getLangKey()), "default uses colored lang key");
        helper.assertFalse(risk.getString().contains(AccessibilityCues.ICON_HIGH), "default has no icon");

        Component warn = AccessibilityCues.reactorWarnLabel(false, false);
        helper.assertTrue(
                hasKey(warn, "block.create_originium_industry.originium_power_core.goggle.warn"),
                "default warn key"
        );
        helper.assertFalse(warn.getString().contains(AccessibilityCues.ICON_REACTOR), "default warn has no icon");

        Component exposure = AccessibilityCues.exposureHudText(DustLevel.CRITICAL, 2, false, false);
        helper.assertTrue(hasKey(exposure, "hud.create_originium_industry.sickness"), "default sickness HUD");
        helper.assertFalse(exposure.getString().contains(AccessibilityCues.ICON_CRITICAL), "default HUD has no icon");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "a11y")
    public static void highContrastAndReduceFlickerChangeIndicators(GameTestHelper helper) {
        helper.assertValueEqual(
                DustLevel.CRITICAL.getArgb(false),
                0xFFAA0000,
                "default critical ARGB"
        );
        helper.assertValueEqual(
                DustLevel.CRITICAL.getArgb(true),
                0xFFFF00FF,
                "high-contrast critical is magenta, not dark red"
        );
        helper.assertValueEqual(
                AccessibilityCues.chatFormatting(DustLevel.CRITICAL, true),
                ChatFormatting.LIGHT_PURPLE,
                "goggle contrast formatting"
        );
        helper.assertValueEqual(
                AccessibilityCues.indicatorBackgroundAlpha(true, false, 0x44),
                0xEE,
                "opaque contrast plate"
        );
        helper.assertValueEqual(
                AccessibilityCues.indicatorBackgroundAlpha(false, true, 0x44),
                0x88,
                "steady reduce-flicker plate"
        );

        Component contrast = AccessibilityCues.dustRiskLabel(DustLevel.HIGH, true, false);
        helper.assertTrue(hasKey(contrast, DustLevel.HIGH.getPlainLangKey()), "contrast uses plain name");
        helper.assertValueEqual(
                contrast.getStyle().getColor() != null ? contrast.getStyle().getColor().getValue() : -1,
                ChatFormatting.RED.getColor(),
                "contrast applies bright red"
        );
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "a11y")
    public static void nonColorIconsDistinguishCriticalStates(GameTestHelper helper) {
        Component high = AccessibilityCues.dustRiskLabel(DustLevel.HIGH, false, true);
        Component critical = AccessibilityCues.dustRiskLabel(DustLevel.CRITICAL, false, true);
        helper.assertTrue(high.getString().contains(AccessibilityCues.ICON_HIGH), "high icon");
        helper.assertTrue(critical.getString().contains(AccessibilityCues.ICON_CRITICAL), "critical icon");
        helper.assertTrue(
                AccessibilityCues.distinguishableWithoutColor(high, critical),
                "high vs critical without § codes"
        );
        helper.assertTrue(hasKey(high, DustLevel.HIGH.getPlainLangKey()), "icon path uses plain name");

        Component exposure = AccessibilityCues.exposureHudText(DustLevel.CRITICAL, 3, false, true);
        helper.assertTrue(exposure.getString().contains(AccessibilityCues.ICON_CRITICAL), "exposure severity icon");

        Component reactor = AccessibilityCues.reactorWarnLabel(false, true);
        helper.assertTrue(reactor.getString().startsWith(AccessibilityCues.ICON_REACTOR + " "), "reactor icon");

        Component unstable = AccessibilityCues.reactorSignLabel(
                StabilityMath.Sign.NEGATIVE,
                "block.create_originium_industry.originium_power_core.sign.negative",
                false,
                true
        );
        Component stable = AccessibilityCues.reactorSignLabel(
                StabilityMath.Sign.POSITIVE,
                "block.create_originium_industry.originium_power_core.sign.positive",
                false,
                true
        );
        helper.assertTrue(unstable.getString().contains(AccessibilityCues.ICON_REACTOR), "unstable icon");
        helper.assertFalse(stable.getString().contains(AccessibilityCues.ICON_REACTOR + " "), "stable has no alarm icon");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "a11y")
    public static void criticalStatesReuseExistingSoundsAndSubtitles(GameTestHelper helper) {
        helper.assertValueEqual(
                AccessibilityCues.soundPath(AccessibilityCues.CriticalState.HIGH_DUST),
                AccessibilityCues.SOUND_HIGH_DUST,
                "high dust sound"
        );
        helper.assertValueEqual(
                AccessibilityCues.soundPath(AccessibilityCues.CriticalState.EXPOSURE),
                AccessibilityCues.SOUND_HIGH_DUST,
                "exposure reuses high_dust"
        );
        helper.assertValueEqual(
                AccessibilityCues.soundPath(AccessibilityCues.CriticalState.REACTOR_UNSTABLE),
                AccessibilityCues.SOUND_REACTOR_ALARM,
                "reactor sound"
        );
        helper.assertValueEqual(
                AccessibilityCues.subtitleKey(AccessibilityCues.CriticalState.HIGH_DUST),
                AccessibilityCues.SUBTITLE_HIGH_DUST,
                "high dust subtitle"
        );
        helper.assertValueEqual(
                AccessibilityCues.subtitleKey(AccessibilityCues.CriticalState.EXPOSURE),
                AccessibilityCues.SUBTITLE_HIGH_DUST,
                "exposure subtitle"
        );
        helper.assertValueEqual(
                AccessibilityCues.subtitleKey(AccessibilityCues.CriticalState.REACTOR_UNSTABLE),
                AccessibilityCues.SUBTITLE_REACTOR_ALARM,
                "reactor subtitle"
        );

        helper.assertTrue(AccessibilityCues.isHighDust(DustLevel.HIGH), "high is critical dust");
        helper.assertTrue(AccessibilityCues.isHighDust(DustLevel.CRITICAL), "critical is critical dust");
        helper.assertFalse(AccessibilityCues.isHighDust(DustLevel.MEDIUM), "medium is not");

        helper.assertValueEqual(
                IndustrialSoundPolicy.reactorCue(true, -10, 0),
                IndustrialSoundPolicy.ReactorCue.ALARM,
                "S<0 still alarms"
        );
        helper.assertValueEqual(
                AccessibilityCues.exposureFallbackAmbience(false, true, 1.0F),
                0.0F,
                "no fallback when option off"
        );
        helper.assertValueEqual(
                AccessibilityCues.exposureFallbackAmbience(true, true, 1.0F),
                0.18F,
                "exposure fallback reuses high_dust"
        );
        helper.assertValueEqual(
                AccessibilityCues.exposureFallbackAmbience(true, false, 1.0F),
                0.0F,
                "no sickness → no fallback"
        );
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "a11y")
    public static void particleKnobsScaleDustFog(GameTestHelper helper) {
        helper.assertValueEqual(COIClientOptions.particleCount(0), 0, "no base → none");
        helper.assertValueEqual(COIClientOptions.particleCount(6), 2, "CRITICAL base 6 * 0.4");
        helper.assertValueEqual(COIClientOptions.particlePeriod(), 4, "default period");
        helper.assertFalse(COIClientOptions.simplifyParticles(), "simplify off by default");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "a11y")
    public static void bilingualA11yKeysLockstep(GameTestHelper helper) {
        JsonObject en = TestResources.readJson("/assets/create_originium_industry/lang/en_us.json");
        JsonObject zh = TestResources.readJson("/assets/create_originium_industry/lang/zh_cn.json");
        helper.assertValueEqual(en.size(), zh.size(), "en_us/zh_cn key count");
        for (String key : en.keySet()) {
            helper.assertTrue(zh.has(key), "zh_cn missing " + key);
        }
        Set<String> required = Set.of(
                "hud.create_originium_industry.high_dust",
                "hud.create_originium_industry.reactor_unstable",
                "dust_level.create_originium_industry.safe.plain",
                "dust_level.create_originium_industry.low.plain",
                "dust_level.create_originium_industry.medium.plain",
                "dust_level.create_originium_industry.high.plain",
                "dust_level.create_originium_industry.critical.plain",
                AccessibilityCues.SUBTITLE_HIGH_DUST,
                AccessibilityCues.SUBTITLE_REACTOR_ALARM
        );
        for (String key : required) {
            helper.assertTrue(en.has(key) && zh.has(key), key);
            helper.assertFalse(en.get(key).getAsString().isBlank(), key + " en");
            helper.assertFalse(zh.get(key).getAsString().isBlank(), key + " zh");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "a11y")
    public static void meterRiskAndUnassembledCoreHints(GameTestHelper helper) {
        BlockPos meterRel = new BlockPos(1, 1, 1);
        helper.setBlock(meterRel, COIBlocks.DUST_METER.getDefaultState());
        DustMeterBlockEntity meter = helper.getBlockEntity(meterRel);
        helper.assertTrue(meter != null, "meter BE");
        ChunkPos chunk = WorldSpace.toDustChunk(helper.getLevel(), helper.absolutePos(meterRel));
        OriginiumDustManager.setDust(helper.getLevel(), chunk, 4000, DustReason.DEBUG);
        meter.refreshFromServer();
        helper.assertValueEqual(meter.risk(), DustLevel.HIGH, "high dust");

        List<Component> meterTip = new ArrayList<>();
        meter.addToGoggleTooltip(meterTip, false);
        helper.assertTrue(containsKey(meterTip, DustLevel.HIGH.getLangKey()), "meter still uses colored risk key");
        helper.assertFalse(containsText(meterTip, AccessibilityCues.ICON_HIGH + " "), "meter default has no icon");
        String reading = COIBlocks.DUST_METER.get().getDescriptionId() + ".goggle.";
        helper.assertTrue(containsKey(meterTip, reading + "dust"), "precise reading");
        helper.assertFalse(containsKey(meterTip, reading + "protection"), "compact readout");
        meterTip.clear();
        meter.addToGoggleTooltip(meterTip, true);
        helper.assertTrue(containsKey(meterTip, reading + "protection"), "viewer detail on sneak");

        helper.setBlock(new BlockPos(2, 1, 1), COIBlocks.POWER_CORE.getDefaultState());
        PowerCoreBlockEntity core = helper.getBlockEntity(new BlockPos(2, 1, 1));
        helper.assertTrue(core != null, "core BE");
        List<Component> coreTip = new ArrayList<>();
        core.appendOriginiumGoggleLines(coreTip);
        String root = COIBlocks.POWER_CORE.get().getDescriptionId() + ".";
        helper.assertTrue(containsKey(coreTip, root + "assembly.tank"), "missing tank");
        helper.assertTrue(containsKey(coreTip, root + "status.idle"), "unassembled core is cold");
        helper.assertFalse(containsKey(coreTip, root + "goggle.s"), "cold core has no stability readout");
        helper.assertFalse(containsText(coreTip, AccessibilityCues.ICON_REACTOR + " "), "core default has no icon");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "a11y")
    public static void reactorInspectionTracksHeatSeparatelyFromRotation(GameTestHelper helper) {
        var world = helper.getLevel();
        var core = ReactorRig.place(helper, false);
        ReactorRig.charge(core, 0, 4000);
        core.tickReactor(world);
        verifyCore(helper, core, "install_cooler", null);
        helper.setBlock(ReactorRig.COOLER, COIBlocks.COOLING_CHAMBER.getDefaultState());
        core.tickReactor(world);
        verifyCore(helper, core, "cooler", null);

        CoolingChamberBlockEntity cooler = helper.getBlockEntity(ReactorRig.COOLER);
        cooler.feed(Items.ICE.getDefaultInstance(), false);
        core.tickReactor(world);
        helper.assertTrue(core.snapshot().stability() > 0, "positive reserve without fuel");
        verifyCore(helper, core, "fuel", null);

        ReactorRig.charge(core, 2, 4000);
        helper.setBlock(ReactorRig.CORE.south(), Blocks.REDSTONE_BLOCK);
        core.tickReactor(world);
        verifyCore(helper, core, "held", null);
        helper.setBlock(ReactorRig.CORE.south(), Blocks.AIR);
        core.tickReactor(world);
        helper.assertTrue(core.isGenerating(), "shaft engaged");
        verifyCore(helper, core, "running", "positive");
        helper.setBlock(ReactorRig.CORE.south(), Blocks.REDSTONE_BLOCK);
        core.tickReactor(world);
        verifyCore(helper, core, "stopping", "positive");
        helper.setBlock(ReactorRig.COOLER, Blocks.AIR);
        core.tickReactor(world);
        helper.assertTrue(core.isRunning() && !core.isGenerating(), "hot with shaft stopped");
        verifyCore(helper, core, "install_cooler", "negative");
        core.extractFuel();
        core.extractFuel();
        verifyCore(helper, core, "install_cooler", null);
        core.triggerMeltdown(world);
        verifyCore(helper, core, "shutdown", null);
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "a11y")
    public static void everyVesselWallKeepsCreateFluidDataAndShowsTheBurn(GameTestHelper helper) {
        var core = ReactorRig.place(helper, true);
        ReactorRig.charge(core, 3, 4000);
        var world = helper.getLevel();
        FluidTankBlockEntity lower = helper.getBlockEntity(ReactorRig.TANK);
        FluidTankBlockEntity upper = helper.getBlockEntity(ReactorRig.TANK.above());
        var fluid = inspectWall(lower);
        helper.assertValueEqual(fluid.size(), 1, "no extra section before the first claim");
        helper.assertFalse(lower.hasData(COIAttachments.REACTOR_MOUNT), "inspecting a tank cannot claim it");
        core.tickReactor(world);
        String root = COIBlocks.POWER_CORE.get().getDescriptionId() + ".";
        for (var part : List.of(lower, upper)) {
            var lines = inspectWall(part);
            helper.assertValueEqual(lines.subList(0, fluid.size()), fluid, "fluid section intact");
            helper.assertTrue(containsKey(lines, root + "goggle.vessel_rpm"), "rotational speed");
            helper.assertTrue(containsKey(lines, root + "goggle.charge"), "burn countdown");
            helper.assertTrue(containsKey(lines, root + "sign.positive"), "stability");
            helper.assertFalse(containsKey(lines, root + "assembly.running"), "do not repeat fluid amount");
        }
        helper.setBlock(ReactorRig.CORE.south(), Blocks.REDSTONE_BLOCK);
        core.tickReactor(world);
        helper.assertTrue(containsKey(inspectWall(upper), root + "assembly.stopping"), "stopping");
        helper.setBlock(ReactorRig.COOLER, Blocks.AIR);
        core.tickReactor(world);
        helper.assertTrue(containsKey(inspectWall(upper), root + "residual"), "hot after cooling fault");
        core.triggerMeltdown(world);
        var tripped = inspectWall(upper);
        helper.assertTrue(containsKey(tripped, root + "assembly.shutdown"), "meltdown warning");
        helper.assertFalse(containsKey(tripped, root + "goggle.charge"), "no active charge");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "a11y")
    public static void reactorReadoutNeverLeaksToUnclaimedTanks(GameTestHelper helper) {
        var core = ReactorRig.place(helper, true);
        var world = helper.getLevel();
        core.tickReactor(world);
        FluidTankBlockEntity part = helper.getBlockEntity(ReactorRig.TANK);
        helper.assertTrue(ReactorMount.attachedCore(part) == core, "mounted owner");
        var spare = ReactorRig.TANK.south(2);
        helper.setBlock(spare, AllBlocks.FLUID_TANK.getDefaultState());
        FluidTankBlockEntity neighbour = helper.getBlockEntity(spare);
        helper.assertTrue(ReactorMount.attachedCore(neighbour) == null, "independent tank");
        helper.assertFalse(neighbour.hasData(COIAttachments.REACTOR_MOUNT), "no new attachment");
        part.boiler.attachedEngines = 1;
        helper.assertTrue(ReactorMount.attachedCore(part) == null, "boiler takes precedence");
        part.boiler.attachedEngines = 0;
        helper.setBlock(ReactorRig.CORE, Blocks.AIR);
        helper.assertTrue(ReactorMount.attachedCore(part) == null, "no stale claim after removal");
        helper.assertFalse(containsKey(inspectWall(part), COIBlocks.POWER_CORE.get().getDescriptionId() +
                ".goggle.vessel"), "ordinary fluid tank again");
        helper.succeed();
    }

    private static List<Component> inspectWall(FluidTankBlockEntity tank) {
        List<Component> lines = new ArrayList<>();
        // Create's own fluid formatter needs Minecraft.getInstance(). Exercise the same
        // append hook in a dedicated server with a pre-existing fluid line.
        lines.add(Component.translatable("create.gui.goggles.fluid_container"));
        boolean added = ReactorMount.appendGoggles(tank, lines);
        if (added != (lines.size() > 1)) throw new AssertionError("tooltip visibility changed");
        return lines;
    }

    private static void verifyCore(GameTestHelper helper, PowerCoreBlockEntity core, String assembly, String sign) {
        String root = COIBlocks.POWER_CORE.get().getDescriptionId() + ".";
        List<Component> lines = new ArrayList<>();
        helper.assertTrue(core.addToGoggleTooltip(lines, false), assembly + " visible");
        boolean hot = sign != null;
        helper.assertTrue(containsKey(lines, root + "goggle.s") == hot, assembly + " goggle values");
        helper.assertTrue(containsKey(lines, root + "assembly." + assembly), assembly + " in " + lines);
        helper.assertTrue(containsKey(lines, root + "status.idle") == (!hot && !core.shutdown()), assembly + " idle");
        helper.assertTrue(containsKey(lines, root + "residual") == (hot && !core.isGenerating()), assembly + " heat");
        for (String suffix : List.of("positive", "zero", "negative")) {
            helper.assertTrue(containsKey(lines, root + "sign." + suffix) == suffix.equals(sign), assembly + " " + suffix);
        }
        if (core.shutdown()) helper.assertValueEqual(lines.size(), 1, "one shutdown message");
    }

    @GameTest(template = "test_workshop", batch = "a11y")
    public static void instrumentsLeaveEmptyClicksFree(GameTestHelper helper) {
        var level = helper.getLevel();
        List<Component> chat = new ArrayList<>();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "coi-reader")) {
            @Override public void sendSystemMessage(Component message) { chat.add(message); }
            @Override public void displayClientMessage(Component message, boolean actionBar) { chat.add(message); }
        };
        BlockPos pos = new BlockPos(2, 2, 2);
        BlockPos absolute = helper.absolutePos(pos);
        var hit = new BlockHitResult(absolute.getCenter(), Direction.UP, absolute, false);
        for (var entry : List.of(COIBlocks.CRYSTAL_BED, COIBlocks.CONDENSER, COIBlocks.DUST_SIEVE,
                COIBlocks.ALLOY_SIEVE, COIBlocks.DUST_NOZZLE, COIBlocks.DUST_METER, COIBlocks.COOLING_CHAMBER,
                COIBlocks.POWER_CORE, COIBlocks.DUST_FILTER)) {
            helper.setBlock(pos, entry.getDefaultState());
            var state = level.getBlockState(absolute);
            helper.assertTrue(state.is(entry.get()), "placed " + entry.getId());
            var itemUse = state.useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hit);
            helper.assertFalse(itemUse.consumesAction(), "no empty item action " + entry.getId());
            helper.assertValueEqual(state.useWithoutItem(level, player, hit), InteractionResult.PASS,
                    "empty hand passes through " + entry.getId());
        }
        var filter = COIBlocks.DUST_FILTER.get().getBlockEntity(level, absolute);
        var sieve = COIBlocks.ALLOY_SIEVE.asStack(2);
        var state = level.getBlockState(absolute);
        helper.assertTrue(state.useItemOn(sieve, level, player, InteractionHand.MAIN_HAND, hit).consumesAction(),
                "load a filter");
        helper.assertTrue(filter.hasSieve() && sieve.getCount() == 1, "one sieve installed");
        state.useItemOn(sieve, level, player, InteractionHand.MAIN_HAND, hit);
        helper.assertValueEqual(sieve.getCount(), 1, "no silent consumption on rejection");
        player.setShiftKeyDown(true);
        helper.assertTrue(state.useWithoutItem(level, player, hit).consumesAction(), "unload a filter");
        helper.assertFalse(filter.hasSieve(), "unloaded");
        helper.assertTrue(chat.isEmpty(), "no chat or action bar " + chat);
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "a11y")
    public static void bedProxiesOnlyItsOwnFeedTank(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        BlockPos abs = helper.absolutePos(pos);
        var bed = COIBlocks.CRYSTAL_BED.get();
        helper.setBlock(pos, bed);
        var state = helper.getLevel().getBlockState(abs);
        helper.assertValueEqual(bed.getInformationSource(helper.getLevel(), abs, state), abs, "dry bed");
        helper.setBlock(pos.below(), AllBlocks.FLUID_TANK.getDefaultState());
        helper.assertValueEqual(bed.getInformationSource(helper.getLevel(), abs, state), abs.below(), "irrigated bed");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "a11y")
    public static void chamberHintsFollowTheMachineAbove(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 1);
        String key = COIBlocks.COOLING_CHAMBER.get().getDescriptionId() + ".goggle.";
        helper.setBlock(pos, COIBlocks.COOLING_CHAMBER.getDefaultState());
        for (boolean tank : List.of(false, true)) {
            helper.setBlock(pos.above(), tank ? AllBlocks.FLUID_TANK.getDefaultState() : AllBlocks.BASIN.getDefaultState());
            CoolingChamberBlockEntity be = helper.getBlockEntity(pos);
            List<Component> lines = new ArrayList<>();
            be.addToGoggleTooltip(lines, false);
            helper.assertValueEqual(lines.size(), 1, "only tier and time by default");
            lines.clear();
            be.addToGoggleTooltip(lines, true);
            helper.assertTrue(containsKey(lines, key + "core") == tank, key + "tank");
            helper.assertTrue(containsKey(lines, key + "hint") != tank, key + "basin");
        }
        helper.succeed();
    }

    private static boolean containsKey(List<Component> lines, String key) {
        for (Component line : lines) {
            if (hasKey(line, key)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsText(List<Component> lines, String fragment) {
        for (Component line : lines) {
            if (line.getString().contains(fragment)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasKey(Component component, String key) {
        if (component.getContents() instanceof TranslatableContents contents) {
            if (key.equals(contents.getKey())) return true;
            for (Object arg : contents.getArgs()) {
                if (arg instanceof Component text && hasKey(text, key)) return true;
            }
        }
        for (Component sibling : component.getSiblings()) {
            if (hasKey(sibling, key)) {
                return true;
            }
        }
        return false;
    }
}
