package com.mealuet.create_originium_industry.gametest;

import com.google.gson.JsonObject;
import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.block.ProcessSieveBlock;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.core.audio.IndustrialSoundPolicy;
import com.mealuet.create_originium_industry.core.oridust.DustLevel;
import com.mealuet.create_originium_industry.core.oridust.DustPurification;
import com.mealuet.create_originium_industry.core.oridust.PurificationResult;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COISounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Coverage for issue #23: industrial SFX, sounds.json, subtitles, and
 * client-config density / reduce-flicker wiring.
 */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class AudioGameTests {

    private static final List<String> EVENTS = Stream.concat(Arrays.stream(Armament.values()).flatMap(
            arm -> arm.cues().stream()), Stream.of(
            "filter_work", "high_dust", "reactor_steady", "reactor_alarm", "cooler_snow", "cooler_frost",
            "drill_work", "drill_overdrive", "saw_work", "saw_overdrive",
            "probe_tick", "clutch_in", "clutch_out",
            "anchor_draw", "anchor_swing", "anchor_latch", "anchor_haul", "anchor_plunge", "anchor_sweep",
            "prism_draw", "prism_swing", "prism_latch", "prism_ray", "prism_beam", "prism_vigil",
            "tide_draw", "tide_swing", "tide_impact",
            "rapier_draw", "rapier_thrust", "rapier_strike", "rapier_mark",
            "lantern_chain", "lantern_reveal",
            "watchlight_draw", "watchlight_open", "watchlight_eject", "watchlight_eject_one", "watchlight_seat",
            "watchlight_close", "watchlight_focus", "watchlight_fire", "watchlight_impact"
    )).toList();

    // Vanilla sound-event references have their own subtitles without bundling game assets.
    private static final Set<String> SENTINELS = Set.of(
            "skimmer_chirp", "skimmer_fold", "skimmer_dive", "skimmer_hit",
            "skimmer_flop", "skimmer_hurt", "skimmer_death", "warden_rattle",
            "warden_swing", "warden_impact", "warden_step", "warden_hurt",
            "warden_death", "warden_stun", "warden_wake",
            "medusa_breath", "medusa_charge", "medusa_pulse", "medusa_hurt", "medusa_death",
            "pincer_tick", "pincer_open", "pincer_snap", "pincer_guard", "pincer_hurt",
            "pincer_death", "lantern_tinkle", "lantern_focus", "lantern_flare", "lantern_hurt",
            "lantern_death", "hound_growl", "hound_wind", "hound_leap", "hound_bite", "hound_step",
            "hound_hurt", "hound_death"
    );
    private static final List<String> ALL_EVENTS = Stream.concat(EVENTS.stream(), SENTINELS.stream()).toList();
    private static final Set<String> DOUBLE = Set.of("tide_draw", "rapier_draw", "lantern_chain");
    private static final Set<String> TRIPLE = Set.of(
            "drill_work", "drill_overdrive", "saw_work", "saw_overdrive", "probe_tick",
            "anchor_swing", "anchor_haul", "prism_ray", "prism_swing",
            "tide_swing", "tide_impact", "rapier_thrust", "rapier_strike", "rapier_mark",
            "lantern_reveal", "watchlight_fire", "watchlight_impact"
    );

    private AudioGameTests() {}

    @GameTest(template = "empty", batch = "audio")
    public static void soundEventsAreRegistered(GameTestHelper helper) {
        for (String path : ALL_EVENTS) {
            helper.assertTrue(
                    BuiltInRegistries.SOUND_EVENT.containsKey(id(path)),
                    "missing sound " + path
            );
        }
        helper.assertTrue(COISounds.FILTER_WORK.get() != null, "filter holder");
        helper.assertTrue(COISounds.HIGH_DUST.get() != null, "dust holder");
        helper.assertTrue(COISounds.REACTOR_STEADY.get() != null, "steady holder");
        helper.assertTrue(COISounds.REACTOR_ALARM.get() != null, "alarm holder");
        helper.assertValueEqual(
                COISounds.FILTER_WORK.getId(),
                id("filter_work"),
                "filter registry path"
        );
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "audio")
    public static void soundsJsonAndOggFilesLoad(GameTestHelper helper) {
        JsonObject root = TestResources.readJson("/assets/create_originium_industry/sounds.json");
        helper.assertValueEqual(root.size(), ALL_EVENTS.size(), "sounds.json event count");
        for (String path : ALL_EVENTS) {
            helper.assertTrue(root.has(path), "sounds.json missing " + path);
            JsonObject event = root.getAsJsonObject(path);
            helper.assertTrue(event.has("subtitle"), path + " subtitle");
            helper.assertValueEqual(
                    event.get("subtitle").getAsString(),
                    "subtitles.create_originium_industry." + path,
                    path + " subtitle key"
            );
            helper.assertTrue(event.has("sounds"), path + " sounds array");
            var variations = event.getAsJsonArray("sounds");
            int count = TRIPLE.contains(path) ? 3 : DOUBLE.contains(path) ? 2 : 1;
            helper.assertValueEqual(variations.size(), count, path + " alternate take count");
            for (int i = 0; i < count; ++i) {
                var variant = variations.get(i);
                String name = variant.isJsonObject()
                        ? variant.getAsJsonObject().get("name").getAsString() : variant.getAsString();
                if (SENTINELS.contains(path)) {
                    helper.assertValueEqual(variant.getAsJsonObject().get("type").getAsString(), "event", path);
                    var source = ResourceLocation.parse(name);
                    helper.assertTrue(source.getNamespace().equals("minecraft")
                            && BuiltInRegistries.SOUND_EVENT.containsKey(source), path + " source");
                    continue;
                }
                String file = i == 0 ? path : path + "_" + (i + 1);
                helper.assertValueEqual(name, CreateOriginiumIndustry.MODID + ":" + file, "ogg name");
                verifyMonoVorbis(helper, file);
            }
        }
        helper.assertTrue(CreateOriginiumIndustry.class.getResource("/COI-SOUND-CREDITS.txt") != null,
                "equipment sound sources packaged alongside the effects");
        helper.succeed();
    }

    private static void verifyMonoVorbis(GameTestHelper helper, String file) {
        String ogg = "/assets/create_originium_industry/sounds/" + file + ".ogg";
        try (InputStream in = CreateOriginiumIndustry.class.getResourceAsStream(ogg)) {
            helper.assertTrue(in != null, "missing " + ogg);
            // The first Ogg page contains just the Vorbis identification packet.
            byte[] header = in.readNBytes(40);
            helper.assertTrue(header.length == 40
                    && new String(header, 0, 4, StandardCharsets.US_ASCII).equals("OggS")
                    && header[26] == 1 && header[28] == 1
                    && new String(header, 29, 6, StandardCharsets.US_ASCII).equals("vorbis")
                    && header[39] == 1, "expected mono Vorbis for positional sound " + ogg);
        } catch (IOException e) {
            throw new IllegalStateException(ogg, e);
        }
    }

    @GameTest(template = "empty", batch = "audio")
    public static void subtitleKeysAreBilingualAndLockstep(GameTestHelper helper) {
        JsonObject en = TestResources.readJson("/assets/create_originium_industry/lang/en_us.json");
        JsonObject zh = TestResources.readJson("/assets/create_originium_industry/lang/zh_cn.json");
        helper.assertValueEqual(en.size(), zh.size(), "en_us/zh_cn key count");
        for (String key : en.keySet()) {
            helper.assertTrue(zh.has(key), "zh_cn missing " + key);
        }
        for (String key : zh.keySet()) {
            helper.assertTrue(en.has(key), "en_us missing " + key);
        }
        for (String path : ALL_EVENTS) {
            String key = "subtitles.create_originium_industry." + path;
            helper.assertTrue(en.has(key) && zh.has(key), key);
            helper.assertFalse(en.get(key).getAsString().isBlank(), key + " en");
            helper.assertFalse(zh.get(key).getAsString().isBlank(), key + " zh");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "audio")
    public static void industrialCuesFollowConfigAndState(GameTestHelper helper) {
        helper.assertFalse(IndustrialSoundPolicy.filterWorking(false, 64f), "no sieve");
        helper.assertFalse(IndustrialSoundPolicy.filterWorking(true, 0f), "no RPM");
        helper.assertTrue(IndustrialSoundPolicy.filterWorking(true, 32f), "spinning filter");

        helper.assertFalse(IndustrialSoundPolicy.highDustAmbience(DustLevel.SAFE), "safe");
        helper.assertFalse(IndustrialSoundPolicy.highDustAmbience(DustLevel.MEDIUM), "medium");
        helper.assertTrue(IndustrialSoundPolicy.highDustAmbience(DustLevel.HIGH), "high");
        helper.assertTrue(IndustrialSoundPolicy.highDustAmbience(DustLevel.CRITICAL), "critical");
        helper.assertValueEqual(IndustrialSoundPolicy.dustAmbienceGain(DustLevel.HIGH), 0.55f, "high gain");
        helper.assertValueEqual(IndustrialSoundPolicy.dustAmbienceGain(DustLevel.CRITICAL), 1.0f, "critical gain");

        helper.assertValueEqual(
                IndustrialSoundPolicy.reactorCue(false, 1500, 0),
                IndustrialSoundPolicy.ReactorCue.NONE,
                "idle core"
        );
        helper.assertValueEqual(
                IndustrialSoundPolicy.reactorCue(true, 1500, 0),
                IndustrialSoundPolicy.ReactorCue.STEADY,
                "stable core"
        );
        helper.assertValueEqual(
                IndustrialSoundPolicy.reactorCue(true, -2500, 0),
                IndustrialSoundPolicy.ReactorCue.ALARM,
                "S<0 alarm"
        );
        helper.assertValueEqual(
                IndustrialSoundPolicy.reactorCue(true, 1500, 50),
                IndustrialSoundPolicy.ReactorCue.ALARM,
                "instability warning"
        );

        helper.assertTrue(IndustrialSoundPolicy.shouldPlayCaptureOneShot(20, 0, 20), "interval elapsed");
        helper.assertFalse(IndustrialSoundPolicy.shouldPlayCaptureOneShot(19, 0, 20), "too soon");

        helper.assertTrue(COIClientOptions.industrialSoundsEnabled(), "enabled fallback");
        helper.assertValueEqual(COIClientOptions.ambientDustSoundVolume(), 0.4F, "particleDensity scales dust SFX");
        helper.assertTrue(COIClientOptions.pulseAudio(), "reduceFlicker off → pulse");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "audio")
    public static void sieveCapturePlaysFilterWorkWithoutThrowing(GameTestHelper helper) {
        BlockPos sieveRel = new BlockPos(1, 1, 1);
        helper.setBlock(sieveRel, COIBlocks.DUST_SIEVE.getDefaultState().setValue(ProcessSieveBlock.FACING, Direction.EAST));
        ProcessSieveBlockEntity sieve = helper.getBlockEntity(sieveRel);
        helper.assertTrue(sieve != null, "sieve BE");
        sieve.activatePurifierForGameTest();

        BlockPos emit = helper.absolutePos(new BlockPos(2, 1, 1));
        PurificationResult result = DustPurification.reduceNearby(helper.getLevel(), emit, 80);
        helper.assertTrue(result.captured() > 0, "sieve captured");
        COISounds.playFilterWork(helper.getLevel(), helper.absolutePos(sieveRel));
        helper.succeed();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, path);
    }
}
