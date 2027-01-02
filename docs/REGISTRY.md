# Registry, lang keys, and save compatibility

This document freezes identifiers for Create: Originium Industry so later
changes do not break existing worlds, recipes, or translations. The v1 loop
(dust, purification, reactor) is shipped; new ids stay additive.

**Rule:** registry ids are compatibility contracts. Display names are not.

Inspired-by-Arknights flavour belongs in lang, Ponder, and tooltips — never in
registry ids, recipe paths, or NBT keys.

## Compatibility principles

1. **Do not rename** a published item, block, fluid, effect, recipe, tag, or
   attachment id. Add a new id and deprecate the old one if the design changes.
2. **Do not change** the namespace `create_originium_industry`.
3. **Display names may change.** `originium_catalyst` stays the registry id;
   players see 培养液 / Originium Catalyst.
4. **NBT, attachments, and SavedData** must keep reading old keys. New fields
   are additive. When a schema actually changes, write a `version` int (start
   at `1`; missing = `0`) and migrate in `deserializeNBT` /
   `OriDustSavedData.load`. Dust fog lives in Overworld `OriDustSavedData`;
   the chunk attachment is a lazy-migration leftover.
5. **Lang keys** follow `category.create_originium_industry.path`. Missing keys
   are a bug; deleting a key that is still referenced is a bug.
6. **Common tags (`c:`)** already published stay. Conventional aliases may be
   added beside them.

## Create compatibility

Minecraft 1.21.1 and Java 21 are required. The mod targets Create
`[6.0.4,6.1)` and NeoForge `[21.1.147,21.2)`. Create can impose a higher
NeoForge minimum. The [build workflow](../.github/workflows/build.yml)
runs GameTests with the same default compile settings on all four lanes.
The alternate lanes change the runtime without recompiling the mod.
After the runtime test, the minimum lane also checks source compatibility
with JEI 19.8.4.110 and EMI 1.1.13, the first APIs targeting Minecraft 1.21.1.

| Create | NeoForge | Ponder | Flywheel | Registrate | Optional mods |
|---|---|---|---|---|---|
| 6.0.4-53 | 21.1.147 | 1.0.46 | 1.0.2 | MC1.21-1.3.0+62 | None |
| 6.0.10-281 (default) | 21.1.219 | 1.0.82 | 1.0.6 | MC1.21-1.3.0+67 | JEI |
| 6.0.11-346 | 21.1.219 | 1.0.92 | 1.0.7 | MC1.21-1.3.0+67 | EMI |
| 6.0.10-281 | 21.1.219 | 1.0.82 | 1.0.6 | MC1.21-1.3.0+67 | JEI + EMI + Curios |

`gradle.properties` pins the development versions. The workflow overrides
`ponder_artifact` for the older Maven coordinates and clears `create_classifier`
for 6.0.11, which publishes the default artifact. Only the default lane uploads a jar.

## `core/oridust` Java API

The dust simulation is no longer an unmarked implementation dump. Registry
ids, NBT keys, and gameplay numbers stay frozen in this file. Java helpers
may still be reorganized *inside* `core.oridust.internal`.

**Stable surface** (blocks, mixins, commands, viewers, GameTests should call these):

| Type | Role |
|---|---|
| `OriginiumDustManager` | Chunk dust get / set / clear (WorldSpace-aware `*At` overloads) |
| `IOridustProducer` / `DustSubmission` | Machine emission submit path |
| `IDustPurifier` / `DustPurification` / `PurificationResult` | Capture / absorb |
| `DustProductionHelper` / `DustEmissionIndex` | Recipe / item emission amounts |
| `PlayerExposure` | Exposure / infection accessors |
| `VisibleDust` | Side-aware HUD / goggles / tooltip reads + client sync apply |
| `Oridust` | Game-bus registration and debug / GameTest hooks |
| `DustReason`, `DustLevel`, `InfectionStage` | Value types used with the surface above |

Device helpers used by this mod's blocks (`SieveKind`, `ByproductBuffer`,
`DustByproduct`, `ProcessAttachments`, `DustRedirect`, `AlloyHousing`,
`ProtectionHooks`) stay in `core.oridust` because blocks implement the
purifier / attachment contracts. They are not a third-party SPI.

**Persist contract** (do not rename keys or skip migrate steps):
`OriDustSavedData`, `OriDustData` (legacy chunk attachment),
`PlayerExposureData`. GameTests that assert migrate steps may construct
these types directly. See Attachments / SavedData below.

**Internals** (`core.oridust.internal`): diffusion, cluster growth, active-set cache, client
sync planner/tracker, client caches, exposure/death tick handlers. Those
classes stay public so GameTests and packet handlers can reach them; they
are **not** a stability contract. Prefer `Oridust` / `VisibleDust` /
`PlayerExposure`.

## Frozen registry ids

### Items

| Registry id | zh_cn | en_us | Notes |
|---|---|---|---|
| `raw_originium` | 粗制源石 | Raw Originium | Harvested from clusters attached to Budding Originium |
| `originium_shard` | 源石碎片 | Originium Shard | |
| `originium` | 源石 | Originium | |
| `originium_dust` | 源石尘 | Originium Dust | Item form; chunk pollution is separate |
| `originium_alloy_ingot` | 源石合金锭 | Originium Alloy Ingot | Also tagged under `c:ingots` |
| `aegir_trim_fin` | 导流鳍 | Trim Fin | Tide Skimmer at any undersea ruin |
| `iberian_echo_reed` | 余响簧片 | Echo Reed | Bell Warden at any coastal ruin |
| `aegir_pressure_scute` | 深潜甲片 | Pressure Scute | Rivet Pincer at a landmark |
| `aegir_resonant_marrow` | 鸣潮髓 | Resonant Marrow | Bell Medusa at a landmark |
| `iberian_winch_spring` | 绞盘主簧 | Winch Mainspring | Winch Hound at a landmark |
| `iberian_everburning_wick` | 长明灯芯 | Everlasting Wick | Fog Lamplighter at a landmark |
| `purest_originium` | 至纯源石 | Purest Originium | Survival: filter → 培养液 culture → supercool |
| `originium_dust_sieve` | 源石尘滤网 | Originium Dust Sieve | Placeable Basin/process attachment; also inserted into the kinetic filter |
| `originium_dust_nozzle` | 源石尘分散滤网 | Originium Dust Nozzle | Encased Fan attachment (block + BlockItem, same id) |
| `empty_snow_golem_cage` | 空的雪傀儡冷却室 | Empty Snow Golem Cage | Right-click a snow golem or craft with 2 snow blocks and 1 carved pumpkin |
| `originium_cooling_chamber` | 雪傀儡冷却室 | Snow Golem Cooler | Feed under a Basin or Fluid Tank |
| `originium_condenser` | 源石冷凝器 | Originium Condenser | Roof outlet (BlockItem) |
| `originium_power_core` | 源石动力核心 | Originium Power Core | M3 tank-mounted engine (BlockItem) |
| `originium_debug_wand` | 源石调试棒 | Originium Debug Wand | Debug-only; do not add survival recipes |
| `originium_respirator` | 源石防护面罩 | Originium Respirator | Head or Curios head slot, grants Create goggles. Tagged `originium_protection` |
| `originium_filter_canister` | 源石滤毒罐 | Originium Filter Canister | Chest-slot Equipable; tagged `originium_protection` |
| `originium_sealed_canister` | 源石密封滤毒罐 | Originium Sealed Canister | Alloy chest upgrade; also tagged `originium_reinforced_protection` |
| `originium_flywheel_saw` | 源石飞轮锯 | Originium Flywheel Saw | Sword with switchable overdrive |
| `originium_impact_drill` | 源石冲击钻 | Originium Impact Drill | Single-block pickaxe with switchable overdrive |
| `aegir_tidesplitter` | 涌潮悲歌 | Tide’s Lament | Alloy greatsword with three charge marks |
| `iberian_watchlight` | 破寂钟声 | The First Toll | Six-shot hand cannon |
| `inquisition_rapier` | 黄金遗律 | Law of the Golden Age | Single-target thrust, +2 against glowing enemies |
| `inquisition_lantern` | 归航余火 | Ember of Homecoming | Reveals infected and crystallizing monsters and ruin sentinels |
| `aegir_whalefall` | 鲸落无声 | Whalefall | Two-handed grappling anchor |
| `iberian_daybreak` | 长夜将明 | First Light of Dawn | One-handed focusing mirror |
| `aegir_marlin` | 霜锋裁浪 | Seamripper | Harpoon, Pressure Scute + Trim Fin |
| `aegir_threnody` | 沉歌未央 | Drowned Refrain | Resonator, Resonant Marrow + Trim Fin |
| `aegir_inkfall` | 落墨无痕 | Inkfall | Ink rifle, Pressure Scute + Resonant Marrow |
| `aegir_palimpsest` | 海若有色 | The Living Canvas | Ink brush, Resonant Marrow + Trim Fin |
| `aegir_astrolabe` | 雾海量星 | A Sea in Degrees | Astrolabe, Trim Fin + Pressure Scute |
| `aegir_lucent` | 碧落流金 | Gilt Current | Crystal saber, Pressure Scute + Trim Fin |
| `aegir_lionfish` | 逆鳞之誓 | Nacre Oath | Shield bow, Trim Fin + Pressure Scute |
| `iberian_destreza` | 金棘无律 | Gilded Exception | Injector blade, Winch Mainspring + Echo Reed |
| `iberian_lodestar` | 白昼引航 | Quicksilver North | Mercury gauntlet, Everlasting Wick + Winch Mainspring |
| `iberian_petrel` | 海燕裁云 | Petrel’s Verdict | Sword cane, Echo Reed + Winch Mainspring |
| `iberian_undertide` | 余生如沫 | Borrowed Tides | Tide scythe, Everlasting Wick + Winch Mainspring |
| `iberian_dartfrog` | 靛蓝余吻 | Cobalt Kiss | Venom crossbow, Winch Mainspring + Echo Reed |
| `iberian_fulgur` | 静海雷鸣 | Thunder at Slack Tide | Induction gun, Winch Mainspring + Everlasting Wick |
| `iberian_eventide` | 暮光囚笼 | The Violet Hour | Hourglass, Everlasting Wick + Echo Reed |
| `iberian_saffron` | 盐风送暖 | Saltwind Benediction | Censer, Echo Reed + Everlasting Wick |
| `iberian_waypoint` | 失路之北 | True Bearings | Surveyor, Echo Reed + Winch Mainspring |
| `iberian_haven` | 长明伞下 | A Light in the Rain | Lantern parasol, Winch Mainspring + Everlasting Wick |
| `iberian_lethe` | 遗忘之雨 | Lethe’s Rain | Rain parasol, Everlasting Wick + Echo Reed |
| `originium_alloy_casing` | 源石合金壳体 | Originium Alloy Casing | Pollution-resistant casing (BlockItem) |
| `originium_alloy_sieve` | 源石合金滤网 | Originium Alloy Sieve | Filter upgrade attachment; also kinetic-filter insert |
| `originium_core_housing` | 源石核心外壳 | Originium Core Housing | M3 reactor shell precursor (BlockItem) |
| `originium_matrix` | 源石晶岩 | Originium Matrix | Geode lining and crystal bed ingredient |
| `originium_crystal_bed` | 源石培晶床 | Originium Crystal Bed | Apply matrix to an alloy casing |
| `budding_originium` | 源石母岩 | Budding Originium | Creative item for the natural crystal source |
| `small_originium_bud` | 小型源石晶芽 | Small Originium Bud | Silk Touch bud |
| `medium_originium_bud` | 中型源石晶芽 | Medium Originium Bud | Silk Touch bud |
| `large_originium_bud` | 大型源石晶芽 | Large Originium Bud | Silk Touch bud |
| `originium_contaminated_grass_block` | 受源石污染的草方块 | Originium-Contaminated Grass Block | Creative and recipe viewer example of a contaminated site |
| `originium_crystal_cluster` | 源石结晶簇 | Originium Crystal Cluster | Silk Touch keeps this BlockItem, placeable on a sturdy face |
| `molten_originium_bucket` | 熔融源石桶 | Molten Originium Bucket | Generated with the fluid |
| `filtered_molten_originium_bucket` | 过滤熔融源石桶 | Filtered Molten Originium Bucket | Generated with the fluid |
| `cultured_originium_bucket` | 培养源石液桶 | Cultured Originium Bucket | Filtered molten + 培养液 |
| `purest_molten_originium_bucket` | 至纯熔融源石桶 | Purest Molten Originium Bucket | Generated with the fluid |
| `originium_catalyst_bucket` | 培养液桶 | Originium Catalyst Bucket | Display = 培养液; id stays catalyst |
| `originium_coolant_bucket` | 源石冷却液桶 | Originium Coolant Bucket | Generated with the fluid |
| `hot_water_bucket` | 热水桶 | Hot Water Bucket | Generated with the fluid |

### Blocks and block entities

| Registry id | Notes |
|---|---|
| `aegir_pressure_tiles`, `aegir_rib` | Ceramic walls and copper-banded trim |
| `aegir_current_inlay` | Animated side texture, light 10 |
| `aegir_air_grate` | Light 8. Restores 60 air ticks per 10 ticks with submerged eyes 1–2 blocks above in unobstructed water |
| `iberian_salt_bricks`, `iberian_sunstone` | Masonry and carved trim |
| `iberian_rose_window` | Cutout glass. Drops itself without Silk Touch |
| `iberian_signal_lamp` | Copper bulb states `lit` and `powered`. Outputs 15 light and comparator signal while lit |
| `originium_dust_filter` | Kinetic dust absorber (block + block entity share this path). BE NBT: `HasSieve`, `SieveDurability`, additive `CapturedDust`, additive `SieveKind` (`standard` / `alloy`; missing = standard) |
| `originium_dust_sieve` | Process sieve attachment (block + BE share this path with the item). BE NBT: `SieveDurability`, additive `CapturedDust` |
| `originium_alloy_sieve` | Alloy process sieve. Shares the `originium_dust_sieve` block entity type. New id. |
| `originium_alloy_casing` | Pollution-resistant casing. Tagged `pollution_resistant` + `reactor_housing`. No BE. |
| `originium_core_housing` | Denser M3 shell. Same tags as the casing; stronger per-face emission seal. No BE. |
| `originium_dust_nozzle` | Encased Fan nozzle (block + BE share this path with the item). BE NBT: `LastMoved`, `HasFlow` |
| `originium_dust_meter` | Dust gauge. Saves and sends `Dust`. The dial and goggles share `VisibleDust`. Sneak to see personal protection. |
| `empty_snow_golem_cage` | Placeable empty cage, no block entity |
| `originium_cooling_chamber` | Standalone cooler. BE NBT `version` 2, `CoolingTicks`, `SuperTicks`. The `cooling` property is `idle`, `cooling` or `supercooling`. Legacy `ChamberDurability` supplies no charge. |
| `originium_condenser` | Tank roof outlet. A non-ticking block entity exposes a drain-only top face and stores no fluid. |
| `originium_power_core` | Mounted core, six facing directions. BE NBT `version` 2, `FuelCount`, `FuelTicks`, `Burning`, `Reversed`, `Instability`, `Shutdown`, `Heat`/`Capacity`/`Cooling`/`Stability`, `Coolant`/`Water`/`HotWater` product buffers. Optional `Condensate` (mB) and `CondensationProgress` (batch numerator) default to zero. The client receives `VesselOrigin`, `VesselWidth` and `TankSize` for the claimed tank only. The jacket and dials are transient. The tank retains its fluid, window settings and Create block ID. |
| `originium_reactor_shaft` | Internal kinetic generator. BE and block only. Keeps `axis`, `waterlogged`, `to_core`. Loot and pick block return `create:shaft`. |
| `raw_originium_ore` | Legacy stone ore in previously generated chunks. Drops `raw_originium` (silk touch keeps the block). Iron pickaxe. |
| `deepslate_raw_originium_ore` | Legacy deepslate variant with the same drops |
| `originium_matrix` | Solid inner lining of geodes. Mineable with a pickaxe. |
| `originium_crystal_bed` | Scheduled crystal growth on its upper face. Drops itself with a pickaxe. |
| `budding_originium` | Random-ticking geode lining. No loot, even with Silk Touch. Pistons break it. |
| `small_originium_bud`, `medium_originium_bud`, `large_originium_bud` | Directional, waterloggable growth stages. Heights 5, 8 and 11 pixels. Silk Touch preserves each stage. |
| `originium_contaminated_grass_block` | Dust-contaminated soil. A shovel recovers dirt, Silk Touch recovers ordinary grass. No block entity or random tick. |
| `originium_crystal_cluster` | Mature crystal. Harvest for one `raw_originium` on Budding Originium, one `originium_dust` elsewhere, or the intact cluster with Silk Touch. Supports `facing` and `waterlogged`. No block entity. |

### Machine display states

| Block | Property | Values in order |
|---|---|---|
| `originium_dust_meter` | `risk` | `safe`, `low`, `medium`, `high`, `critical` |
| `originium_power_core` | `indicator` | `industrial`, `stable`, `alarm` |

Both properties are derived on the server. An older block without the property
starts at the first value and reconciles on its next normal update. The meter
ignores legacy `Risk` and `ProtectionPercent` tags. Neither property
drives comparator output or kinetics. Models point north and use the existing
`facing` rotations. Sieve and nozzle models occupy the rear two pixels. Coolers fill an entire block.

### Create Display Link sources

Create saves the selected source as `Source.Id` on the Display Link. Each id below uses the
`create_originium_industry` namespace. Labels, target and row belong to the link. Machines
keep their existing block entity data. Each active link reads a single integer every 20 ticks.

| Source path | Host | Value |
|---|---|---|
| `reactor_rpm` | Power Core | Signed output RPM, 0 when stopped |
| `reactor_fuel` | Power Core | Total charges, including the current one |
| `reactor_reserve` | Power Core or Originium Condenser on the same tank | Unused charges, excluding a selected or partly spent one even if the shaft is removed |
| `reactor_burn_seconds` | Power Core | Seconds left on this charge, rounded up even if the shaft stops |
| `reactor_alarm` | Power Core | 1 for an alarm indicator or shutdown, 0 otherwise |
| `cooling_seconds` | Both cooler ids | Remaining seconds on the active tier, rounded up |
| `chunk_dust` | Dust Meter | Last measured chunk dust |
| `sieve_uses` | Dust Filter or either mounted sieve | Uses left, 0 on an empty filter |

Source names use `create_originium_industry.display_source.<path>` in both language files.
Create suspends periodic updates when the link is powered or either end is unloaded.

### Fluids

| Registry id | zh_cn | en_us | Notes |
|---|---|---|---|
| `molten_originium` | 熔融源石 | Molten Originium | Density fluid |
| `filtered_molten_originium` | 过滤熔融源石 | Filtered Molten Originium | Sieve-gated mixing from molten |
| `cultured_originium` | 培养源石液 | Cultured Originium | Heated mix of filtered molten + 培养液 |
| `purest_molten_originium` | 至纯熔融源石 | Purest Molten Originium | **Late intermediate / accident state** — not the clean-route output. Superheating cultured originium (or remelting the purest item) produces this fluid. Recover with a cooling chamber + blue ice. M3 reactor fuel/accident dumps use this; **meltdown does not explode**. |
| `originium_catalyst` | 培养液 | Originium Catalyst | **Never rename.** Display name is 培养液 |
| `originium_coolant` | 源石冷却液 | Originium Coolant | Reactor heat-capacity fluid (C). Mix water and 培养液 over a cooler fed snowballs or ice |
| `hot_water` | 热水 | Hot Water | Unstable conversion / meltdown heat dump. Not an originium fluid |
| `reactor_condensate` | 反应炉冷凝液 | Reactor Condensate | Create virtual fluid. Only still and flowing sprites, no bucket or liquid block. |

Each fluid in `COIFluids.ALL` uses the following client assets. Keep the full alpha byte in
both tint paths. `NO_TINT` lets the sprites supply the colour in the world and in tanks.

- Still / flowing textures: `textures/fluid/<id>_still.png` and
  `textures/fluid/<id>_flow.png` with 16 frames at 32×32 each and matching `.mcmeta`
- A stamped bucket at `textures/item/<id>_bucket.png` and its item model
- LiquidBlock blockstates: `blockstates/<id>.json` with `level=0..15` (Registrate
  `defaultBlock()` registers the block)
- Particle models: `models/block/<id>.json`
- Atlas: `assets/minecraft/atlases/blocks.json` lists every still/flow sprite

Without those files, world leaks (including meltdown `purest_molten_originium`)
and placed fluid blocks show the missing-model texture.

### Ruin sentinels

| Entity id | Health / armour | Behaviour |
|---|---|---|
| `aegir_tide_skimmer` | 24 / 3 | Aquatic. Winds up for 24 ticks, dives for up to 12, recovers for 40. One 5-damage hit per dive |
| `iberian_bell_warden` | 34 / 6 | Telegraphs an 8-damage hammer strike for 28 ticks. Vanilla bells stun for 55 ticks, with a 160-tick cooldown |
| `aegir_rivet_pincer` | 32 / 5 | Shuts its claws after 26 ticks. Its closed frontal plates reduce ordinary damage. |
| `aegir_bell_medusa` | 18 / 1 | Charges for 38 ticks, then shocks divers within four blocks. Working air grates protect divers. |
| `iberian_winch_hound` | 20 / 3 | Locks its heading for a pounce after 19 ticks. |
| `iberian_fog_lantern` | 22 / 2 | Marks a position for 36 ticks, then ignites the exposed area. |

Each has a creative item with the suffix `_spawn_egg`. They spawn with the structure.
Structure sentinels store `Station` as a block position and patrol within 15 blocks.
Shore guards also save `ChimeCooldown` in ticks. Reloading clears any pending attack.
All six belong to `#create_originium_industry:ruin_sentinels`, separate from infected mobs.
The skimmer uses the vanilla aquatic, underwater breathing and Impaling tags.

All six ruin guardians drop one matching part on a player-credited kill. The two patrol
species also inhabit minor sites. Four specialist parts require the larger landmarks.
Looting can increase the yield to two. Their entity tables check the saved NeoForge
`STRUCTURE` spawn type, so spawners and spawn eggs still give ordinary loot.
The part stays available after a chunk reload. No chest or crafting recipe supplies it.

### Infected monsters

Each type uses its host's AI and a separate registry entry. Each also has an item with the suffix `_spawn_egg` in the Spawn Eggs tab. Loot tables reference the host's entity loot and `entities/originium_infected` for one shard and one dust, subject to mob loot rules.

| Type | 中文 | Base health |
|---|---|---:|
| `originium_infected_zombie` | 源石感染僵尸 | 28 |
| `originium_infected_skeleton` | 源石感染骷髅 | 26 |
| `originium_infected_creeper` | 源石感染苦力怕 | 26 |
| `originium_infected_spider` | 源石感染蜘蛛 | 22 |
| `originium_infected_stray` | 源石感染流浪者 | 26 |

Every 200 ticks an ordinary Overworld host rolls `infectedConversionChance` at high risk or triple that chance at critical risk (capped at 1). This applies only to the five vanilla types above. The `crystal_growth` attachment persists signed progress for up to 240 loaded ticks. Negative values count back toward zero at double speed in cleaner air. A tracking snapshot, direction changes and three-second corrections keep growth synchronized. Completion preserves the host's health ratio, equipment, effects and passengers. A burning creeper fuse delays the swap. Conversion itself produces neither loot nor a death dust burst.

The server adds weight 4 with group size 1 to existing Overworld monster pools containing the host. At the configured medium threshold this becomes weight 12 and size 1–2. A matching entry supplied by another mod or a pack takes precedence. Injured hosts regenerate one health point every 100 ticks unless still recoiling. Attacks apply the exposure multiplier and the victim's protection after damage is confirmed. Death and creeper detonation emit `infected_death` dust at the logical position.

### Effect

| Registry id | zh_cn | en_us |
|---|---|---|
| `ori_dust_sickness` | 源石暴露症状 | Originium Exposure Sickness |

Exposure-layer effect. Long-term infection uses vanilla effects via `InfectionStage` (no extra effect id).

### Creative tab

| Registry id | lang key |
|---|---|
| `main` | `itemGroup.create_originium_industry.main` |

### Attachments

| Attachment id | Holder | Current NBT keys | Schema version |
|---|---|---|---|
| `art_echo` | player | Delayed pulses, counter windows and party rescue. | transient |
| `sleep_until` | living entity | Lullaby suppresses targeting and movement for 71 ticks. Damage wakes one target early and releases only the transient movement modifiers owned by this cast. Slowness and Weakness keep their own timers. | transient |
| `relic_cast` | player | None. Tracks a stroke or a remote hold seen partway through. | transient |
| `chunk_oridust_data` | chunk (legacy; lazy-migrated into SavedData) | `version` (1), `DustLevel` (int) | **1** (missing `version` = 0, identity migrate of `DustLevel`) |
| `player_exposure_data` | player (`copyOnDeath`) | `version` (1), `Exposure`, `Infection` (ints) | **1** (missing `version` = 0, identity migrate of `Exposure`/`Infection`) |

`copyOnDeath` still copies the attachment on respawn. Additive knobs `player_exposure.deathExposureRetain` (default 0) and `deathInfectionRetain` (default 0.25) then scale the clone so singleplayer deaths are not a spiral. Set both to `1.0` to keep the old full-retain behaviour.

Unversioned payloads still load. The next write stamps `version` `1`. Future
layout changes add a step in each type's `migrate` hook and bump the number.

### SavedData

Dust fog is the Overworld `DimensionDataStorage` entry
`create_originium_industry_ori_dust` (`OriDustSavedData`). Persistence does
not require the corresponding chunk to be loaded. On chunk load, a leftover
non-zero `chunk_oridust_data` attachment is merged once (`MigratedChunks`)
and then zeroed.

| Store | NBT keys | Schema version |
|---|---|---|
| `create_originium_industry_ori_dust` | `Version`, `ChunkKeys`, `DustValues`, `MigratedChunks` | **1** (missing `Version` = 0, identity migrate of the same arrays) |

`Version` is PascalCase because that key already shipped with the SavedData
store. Attachment and block-entity payloads use lowercase `version`.

### Config file

Common config spec is `COIConfig.COMMON_SPEC`. Top-level keys:

- `dust_diffusion`
- `dust_production`
- `player_exposure`
- `feature_toggles`
- `infected_mobs` with `enableInfectedSpawns` (true), `infectedConversionChance` (0.06), `infectedHitExposure` (40) and `infectedDeathDust` (80). Set a chance or amount to zero to disable that effect independently of natural spawns.
- `dust_filter`
- `dust_nozzle` *(additive)*
- `dust_meter` *(additive)*
- `crystal_clusters` *(additive, runtime growth and contact exposure)*
- `protection` *(additive; respirator + canister)*
- `infection` *(additive; stage thresholds)*
- `reactor` *(additive; power-core knobs. Frozen keys keep names; coolant/chamber/RPM keys added beside them. `generatedRpm` (default 32) is the single source for `ReactorShaftBlockEntity.getGeneratedSpeed` and Create `BlockStressValues.RPM` display. Create's RPM registry is an int snapshot, not a supplier — this mod re-reads the live config on COMMON load/reload. `stressCapacity` (default 256) is a live `DoubleSupplier`. Additive `meltdownMoltenSources` caps the world leak of `purest_molten_originium`. Meltdown never explodes.)*
- `multiplayer` *(additive; dedicated-server spread policy + nearby client dust sync)*
- `purest_line` keeps the old durability option for pack compatibility. Both cooler durability options have no effect on timers.
- `alloy_parts` *(additive; housing seal, alloy sieve, sealed canister bonus)*
- `debug`

Do not rename these sections once a release has shipped. New sections are fine.

Client spec is `COIConfig.CLIENT_SPEC` (`ModConfig.Type.CLIENT`). Top-level key:

- `client` — accessibility: `reduceFlicker`, `simplifyParticles`, `particleDensity`, `highContrastIndicators`, `uiDetailLevel`, `debugOverlayDetail`, `showSicknessHud`; additive SFX: `enableIndustrialSounds`, `soundDensity`; additive non-color channel: `nonColorAlerts`

Read client values through `COIClientOptions` so a dedicated server (where the client spec is not loaded) never calls `.get()` on an unloaded spec.

### Coastal ruins

The four outposts use the structure and piece type `create_originium_industry:coastal_ruin`.
Each has its own registry. Site ids below are also the `site` codec values and the
filenames under `structure/coast/`. New chunks with structures enabled use
`surface_structures`. Templates contain relative marker positions, never entity UUIDs.

| Structure id | Structure set and structure tag | Placement | Fixtures |
| --- | --- | --- | --- |
| `aegir_tide_court` | `aegir_ruins` | Water depth ≥ 15 | Three breathing grates |
| `aegir_broken_aqueduct` | `aegir_ruins` | Water depth ≥ 12 | Two breathing grates |
| `iberian_ruined_beacon` | `iberian_ruins` | Shore | Bell and upper chart case |
| `iberian_ebb_chapel` | `iberian_ruins` | Shore | Bell and book alcove chart case |

- Each set picks two equally weighted variants. Ocean spacing/separation is 20/9 chunks. Shore spacing/separation is 10/4. The placement exclusion zones check ocean monument and village candidates respectively.
- The biome tags are `has_structure/aegir_ruins` and `has_structure/iberian_ruins`. Shore pieces check for ocean water at 20 or 36 blocks and rotate the entrance towards it. The saved `Facing` stores the rotation. Both site checks sample the relief below the main supports.
- The combined structure tag is `#create_originium_industry:coastal_ruins`. Ocean markers place two skimmers, a service locker and an archive. Shore markers place one warden, one archive and one `chests/iberian_chart_case`. Peaceful generation skips the guards. There are no extra spawn lists.
- The chart case uses the `create_originium_industry:tide_chart` loot function. It calls vanilla structure lookup with `#create_originium_industry:aegir_ruins`, a search radius of 6 regions and known sites included. The red X and `/locate` both point to the chunk center. Only a filled map gets the localized chart name.
- The initial chart samples a 33 × 33 grid at sea level and interpolates the coast across the 128 × 128 sheet. Deep blue marks deep-ocean biomes. This preview may miss narrow islands. The unlocked map retains normal player tracking, exploration updates and item frame support. Other explorer maps and saved charts are unchanged.
- Data packs can set `destination` (required structure tag ID), `zoom` (0–4, default 2), `search_radius` (0–50, default 6) and `skip_existing_chunks` (default false). With no origin or destination in range, the input map stays blank.
- Regenerate with `python3 scripts/gen_coastal_ruins.py`. CI uses `--check` to compare decompressed NBT. Verify the final result in a generated world, since `/place template` alone does not process foundation, loot or sentry markers.

#### Maritime landmarks

The `create_originium_industry:maritime_landmark` structure type uses the same saved piece type and rotation as an outpost. Each `structure/coast/<site>/<x>_<z>.nbt` covers a 31 × 31 district, with indices from 0 through 2. The deck is two blocks above the template base. All nine districts share one rotation, and the site is skipped if the templates are incomplete. A marker for a long pier reaches down at most 56 blocks. The generator checks wall fixtures, structural connections and routes to the bells, air grates and barrels before writing the NBT.

- `maritime_landmarks` uses one random spread grid with spacing 16, separation 9 and a seven-chunk monument exclusion. Placement checks the relief, depth, coastal direction and nearby outpost candidates before assembling the districts. The `top_layer_modification` generation step keeps vegetation out of the carved paths.
- `#create_originium_industry:iberian_landmarks` selects coastal complexes. Each contains a deep sea survey chest. Its map searches up to nine grid rings for `#create_originium_industry:aegir_landmarks` and stays blank on a miss. Both tags are included in `#create_originium_industry:coastal_ruins`. Existing charts keep their original targets.

#### Ruin heraldry

The archive barrel rolls `chests/coast/<structure id>` once. This includes the regional supply table and one reusable banner pattern. At outposts the other barrel keeps the usual service locker or chart case. At the small shore sites, two red banners at the entrance carry the local motif.

| Structure | Included supply table | Banner pattern ID |
| --- | --- | --- |
| `aegir_tide_court` | `chests/aegir_service_locker` | `aegir_tide_dial` |
| `aegir_broken_aqueduct` | `chests/aegir_service_locker` | `aegir_split_arch` |
| `iberian_ruined_beacon` | `chests/iberian_watch_cache` | `iberian_last_light` |
| `iberian_ebb_chapel` | `chests/iberian_watch_cache` | `iberian_salt_rose` |
| `iberian_afterglow_cathedral` | `chests/iberian_watch_cache` | `iberian_vespers` |
| `aegir_sunken_circuit` | `chests/aegir_service_locker` | `aegir_oculus` |
| `iberian_tidal_viaduct` | `chests/iberian_watch_cache` | `iberian_high_span` |
| `aegir_leviathan_dock` | `chests/aegir_service_locker` | `aegir_sounding_whale` |
| `iberian_grand_harbor` | `chests/iberian_watch_cache` | `iberian_last_sail` |
| `aegir_turbine_hall` | `chests/aegir_service_locker` | `aegir_impeller` |
| `iberian_solar_citadel` | `chests/iberian_watch_cache` | `iberian_corona` |
| `aegir_prism_observatory` | `chests/aegir_service_locker` | `aegir_pole_star` |

For a pattern `<id>`, the matching `<id>_banner_pattern` item unlocks `#create_originium_industry:pattern_item/<id>` in the vanilla loom. Each pattern has its own banner and shield sprites. All 16 dyes and the vanilla shield decoration recipe work without custom menus.

### Originium geodes

Geodes are the only source of naturally generated Originium. Existing chunks retain
their ore blocks and loot. The old ore placement types, biome modifier and
`worldgen` configuration section have been retired.

| Path under `data/create_originium_industry` | Purpose |
|---|---|
| `worldgen/configured_feature/originium_geode.json` | Vanilla `minecraft:geode` with an air cavity, matrix and budding blocks, calcite, smooth basalt and a possible surface crack |
| `worldgen/placed_feature/originium_geode.json` | One placement attempt per 36 chunks on average, from eight blocks above the bottom through Y 24. Air and unsuitable rock can invalidate an attempt. |
| `neoforge/biome_modifier/add_originium_geode.json` | Adds the feature to `#minecraft:is_overworld` in `local_modifications`. Replace with `{"type":"neoforge:none"}` to disable it. |

Each random tick on budding rock has a one-in-five chance to try one of its
six faces. A new bud requires air or a water source. Later attempts advance a
bud facing away from the same support, keeping its water. The last stage is
the existing cluster. The wall can grow another after harvest. Chunk borders
never request loads for growth. The random tick game rule controls this
path independently of `[crystal_clusters]` dust and dimension settings.

### Crystal cluster growth

For grass contamination, the server checks a 3×3 chunk
window around each living, non-spectating player. Overlapping windows share
one roll per chunk. Growth uses logical positions and never requests a chunk
load. It runs independently of dust diffusion.

| COMMON key in `[crystal_clusters]` | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Controls grass contamination and crystal beds. Geodes grow independently. |
| `minDust` | `0` | Follow `dust_diffusion.dustLevelHigh` (4,000 by default). A positive value sets an independent inclusive threshold. |
| `growthIntervalTicks` | `200` | Ticks between checks, from 20 to 72,000. |
| `growthChance` | `0.2` | Probability of an attempt per eligible chunk for turf and per dry bed for crystals. Zero also disables supplied beds. |
| `bedCatalystMb` | `25` | mB of Originium Catalyst per ripe cluster on a supplied bed. Set to 0 to disable tank feeding. |
| `allowedDimensions` | `["minecraft:overworld"]` | Dimension IDs where growth is allowed. An empty list disables growth. All dimensions use the same Overworld dust store. |
| `contactExposure` | `4` | Extra exposure when the player's feet occupy a cluster at the usual exposure check. Set to 0 to disable contact exposure. |

Each attempt picks one of four seed-based columns per chunk and searches
within eight blocks of the player's elevation, nearest floor first. Only
exposed grass with air above it and no intersecting entity can be stained.
No natural terrain outside a geode sprouts crystals. Existing deposits remain
mineable, including crystals above previously contaminated turf.

A newly matured cluster on an unsupplied crystal bed spends exactly `dust_filter.filterByproductDustPerItem`
(default 100). Contamination and intermediate stages spend nothing. A cost
of 0, insufficient dust or a failed placement leaves the chunk unchanged. The default loot table gives no Fortune bonus. Four
recovered dust feed the existing `mixing/originium_dust_recycling` recipe.
In Survival and Adventure, contact adds to airborne exposure before the
gain multiplier and gear reduction. Both sources share a single protection
wear check.

### Placed crystal beds

A placed `originium_crystal_bed` respects the same growth switch and dimension
list. Each bed schedules one local check per interval in
ticking chunks. The first check occurs between one and two intervals after
placement to stagger large rows. The bed does not require one of the four
natural sites or a nearby player. It has no block entity or progress NBT.
Even if added to the natural substrate tag, a bed only uses its local clock.
The exposed block above it follows the same four stages as contaminated turf.
A comparator reads 0 for empty, 3 for small, 7 for medium, 11 for large
and 15 for mature. Only upward-facing Originium crystals give a signal.

A bed directly on a Create Fluid Tank checks the whole group's inventory.
With at least one dose of Originium Catalyst it advances one stage each
interval, even in clean air. Only a successful final stage consumes a dose.
It costs no airborne dust. Boilers and reactor tanks cannot supply beds.
Without a full dose the original dust threshold, chance and cost apply.
A bearing with a Mechanical Harvester can sweep over a growing bed. Players,
dropped items and obstructions still block growth.

Create's Mechanical Harvester accepts mature clusters on beds and on any face of Budding Originium. Create checks `#create:non_harvestable`,
applies the loot table, restores source water and routes drops through its
normal contraption inventory. If collection is enabled and the attached storage
has no room for one dust, the blade leaves the ripe bed for a later pass.
Bare blades and wild crystals keep normal drop handling. Other substrates
leave decorative clusters safe from the blades.

### Tool drive

The persistent, synchronized item component `create_originium_industry:overdrive` is a
unit marker. Absence means standard gear. Sneak-use sets or removes it on the held
stack. The client item predicate has the same id. The saw is in `minecraft:swords`
and the drill in `minecraft:pickaxes`. Both repair with `originium_alloy_ingot`.

Hand views use separate body, spindle and vent models. Standard gear rests at zero speed. Overdrive keeps a low idle, accelerates under load and returns to idle after the stroke. The drill shaft travels up to 1.2 model pixels. The saw blade rotates around its axle at (8, 15, 8). Switching slots resets the hand state. Changing durability or toggling the drive leaves it intact. The models in inventory, frames and dropped stacks retain the same assembled geometry. Only gameplay events generate block debris, hit sparks and dust.

Overdrive uses `DustSubmission` with `DustReason.TOOL_USE` at the operator's feet.
The saw vents 20 on a melee hit. The drill vents 10 for a positive-hardness block
that the drill can harvest as a pickaxe. Nearby purifiers can capture this dust.
Machine casing reduction applies only to machine processing. Turning off
`enableDustProduction` stops the exhaust while preserving the wear cost.

### Field weapons

`aegir_tidesplitter` is a `minecraft:swords` item with 900 durability, 9 total attack damage and 1 attack per second. Repair it with `originium_alloy_ingot`. Full attack strength gives +4 before crit against living, full-health `Enemy` targets. A fully recovered killing blow on an enemy grants Resistance I for 60 ticks regardless of the target's starting health. The brass gear, piston pair and three luminous tide marks track client-side attack recovery. A shared first- and third-person pose keeps both hands on the haft during a draw or swing. The support hand releases while using the offhand item. No charge is persisted on the stack.

The `iberian_watchlight` item has 480 durability and accepts alloy ingots for repair. The Attack binding sends one `watchlight_input` request per press. Use lines up the post and rear notch below the reticle and tightens the cone over six ticks. Recovery blocks the next shot for 14 ticks but leaves the sights free. Releasing Use never fires. The server validates the held gun, slot, action and cooldown and commits a shot only after the bolt spawns. A gun in the offhand accepts input with an empty main hand, a lantern or a shard in the main hand.

The `watchlight_cylinder` component saves the original load and spent count. With ammunition available, a held empty cylinder reloads automatically. The rebindable Reload action (R) tops up a partial cylinder. A request during recoil waits for recovery. The transient player attachment `watchlight_loading` keeps the 36-tick action separate from aiming. A switch cancels it. Live rounds stay seated and only the missing rounds cost shards, taken from the offhand before inventory at the latch, capped by remaining durability. Holding Use through a reload raises the sights again after the latch closes. The focus click and minimum spread return together after six ticks. The `watchlight_cycle` packet also gives observers the reload phase and target round count.

Successful shots incur 14 ticks of recovery. Survival shots use one durability and emit 12 `TOOL_USE` dust. Creative users still cycle the action with free rounds.

The `watchlight_bolt` projectile expires after 60 ticks. It skips its owner and allies. The `watchlight` damage type belongs to `#minecraft:is_projectile`, `#neoforge:is_magic` and `#create_originium_industry:originium_arts`. A hit deals 8 damage before stage bonuses, armor and other mitigation. A surviving `Enemy` that takes the hit gets Levitation I for 10 ticks and Glowing for 60. Lighting, the rolling vanes, the barrel kick and the hammer are client visuals.

`inquisition_rapier` belongs to `#minecraft:swords`. It has 900 durability, 5 total attack damage and 2 attacks per second. It accepts alloy repairs and disables both the sweep ability and Sweeping Edge. At full attack strength a direct thrust deals +2 damage before critical hits to an enemy with the Glowing effect. Team outlines alone give no bonus. A hit leaves the effect duration intact.

`inquisition_lantern` checks a 10-block sphere every 40 ticks when held by a living non-spectator. Monsters in `#create_originium_industry:originium_infected` or `#create_originium_industry:ruin_sentinels` and hosts with active crystal growth gain 60 ticks of Glowing. Allies are excluded. Carrying two lights gives a single pulse. A two-handed sword stows an offhand lantern.

### Relic weapons

`aegir_whalefall` and `iberian_daybreak` use the 900-durability alloy tier, the sword tag and alloy repairs. Both disable vanilla sweeps and Sweeping Edge. Full-strength melee with the mirror marks a hostile mob for five seconds, which also sets up the rapier. The anchor borrows the supporting arm like Tide’s Lament.

Hold Use in the main hand until the detent sounds, then release. A quick tap and a crouching release after the detent select the other two techniques. The server derives the elapsed time from its active use. Switching, death or changing dimensions before contact cancels the hit. One cast incurs a single cooldown and one wear cost, including on a miss. The server never grants resistance for an empty ward.

| Weapon | Input | Contact / duration / cooldown in ticks | Wear | Effect before modifiers |
|---|---|---|---|---|
| Whalefall | Tap | 4 / 15 / 26 | 1 | Pull the first hostile within 8 blocks, 5 physical |
| Whalefall | Hold 18 ticks | 7 / 21 / 52 | 3 | Forward plunge, 14 physical at centre, 9 in the outer wave, Slowness II for 2 s |
| Whalefall | Hold 18 ticks, crouch | 6 / 23 / 64 | 3 | Repel nearby enemies within 4.25 blocks, 8 physical |
| First Light of Dawn | Tap | 3 / 12 / 20 | 1 | Mark the first hostile within 14 blocks, 4 magic |
| First Light of Dawn | Hold 15 ticks | 6 / 19 / 48 | 2 | Pierce up to four enemies along a 22-block ray, 8 magic or 11 against glowing foes |
| First Light of Dawn | Hold 15 ticks, crouch | 7 / 22 / 74 | 3 | Mark and weaken within 5 blocks, 5 magic. A successful hit grants Resistance I for 2 s |

Each of the 18 additional relics has three actions. [See the gallery, controls and cooldowns](ARSENAL.zh-CN.md).
The 14 new melee and support items use the 900-durability alloy tier. Release Use before the latch for the quick action. Release it after the latch for the charged action. Crouch at full release to select the alternate action. Their attacks target visible hostile mobs. Support can reach the caster, teammates, other unteamed players when the caster is unteamed and the caster’s tamed animals.

Inkfall, Nacre Oath, Cobalt Kiss and Thunder at Slack Tide have 720 durability, accept alloy repairs and operate in the main hand. Each shot spends one round from the six-shard `watchlight_cylinder`. Attack fires, Use aims, and Reload tops up in 36 ticks. The server checks the uninterrupted aim duration and crouching state on the trigger edge. Survival shots submit 12 dust. `watchlight_input` v2 sends input only. `watchlight_cycle` v4 identifies the weapon and hand for each shot, reload or aim snapshot. A new observer sees the current pose without a second draw. Only a shot carries its confirmed technique. Reloading resets the aim timer. Update client and server together.

The server sends `relic_cast` v3 with actor id, UUID, technique, phase and elapsed ticks. A new observer joins the current hold or stroke without replaying the draw. A hold supplies visual progress only. The server selects the technique on release and sends a cancellation if the stroke ends early, even for an identical replacement stack. `relic_impact` v3 carries the technique and two world positions at contact. The tracer starts at the weapon, while aim and collision start at the eye. Neither payload accepts client input. Guard drops must come from the same faction as the weapon. Use a powered 5 × 5 array with covers on empty cells, or start the grid with a redstone pulse.

## Frozen recipe ids

Datapack path is the recipe id (`create_originium_industry:<path>`).

| Recipe id | Type | Result |
|---|---|---|
| `milling/raw_originium_milling` | `create:milling` | shards from raw |
| `crushing/raw_originium_crushing` | `create:crushing` | shards from raw |
| `mixing/originium_shard_mixing` | `create:mixing` + heated | originium from 4 shards |
| `mixing/originium_mixing` | `create:mixing` + superheated | molten originium |
| `mixing/molten_originium_iron_ingot_mixing` | `create:mixing` | alloy ingot |
| `mixing/catalyst_mixing` | `create:mixing` + heated | originium catalyst (培养液) |
| `crafting/originium_dust_sieve` | `minecraft:crafting_shaped` | process sieve (also kinetic-filter consumable) |
| `crafting/originium_dust_nozzle` | `minecraft:crafting_shaped` | Encased Fan nozzle |
| `crafting/originium_dust_meter` | `minecraft:crafting_shaped` | dust meter |
| `crafting/originium_dust_filter` | `minecraft:crafting_shaped` | kinetic filter |
| `crafting/originium_respirator` | `minecraft:crafting_shaped` | Create Engineer's Goggles + 3 leather + 2 andesite alloy + dust sieve |
| `crafting/originium_filter_canister` | `minecraft:crafting_shaped` | chest-slot filter tank |
| `crafting/originium_alloy_casing` | `minecraft:crafting_shapeless` | andesite casing + alloy ingot |
| `item_application/originium_crystal_bed` | `create:item_application` | 1 alloy casing + 1 matrix, by hand or Deployer |
| `item_application/originium_alloy_casing` | `create:item_application` | same casing (deployer / JEI) |
| `crafting/originium_alloy_sieve` | `minecraft:crafting_shapeless` | dust sieve + alloy ingot |
| `item_application/originium_alloy_sieve` | `create:item_application` | same sieve upgrade |
| `crafting/originium_sealed_canister` | `minecraft:crafting_shaped` | filter canister + alloy casing + alloy ingot |
| `crafting/originium_core_housing` | `minecraft:crafting_shaped` | 4 alloy casings + empty cage |
| `crafting/originium_condenser` | `minecraft:crafting_shaped` | 4 copper sheets + 3 fluid pipes + packed ice + alloy casing |
| `crafting/originium_power_core` | `minecraft:crafting_shaped` | 3 core housing + purest originium + shaft |
| `crafting/originium_flywheel_saw` | `minecraft:crafting_shaped` | mechanical saw, 2 alloy, purest originium, shaft, cogwheel |
| `crafting/originium_impact_drill` | `minecraft:crafting_shaped` | mechanical drill, 2 alloy, purest originium, shaft, cogwheel |
| `mechanical_crafting/aegir_whalefall` | `create:mechanical_crafting` | 4 alloy, 2 iron sheets, pressure scute, resonant marrow, cogwheel, purest originium, chain |
| `mechanical_crafting/iberian_daybreak` | `create:mechanical_crafting` | Tinted glass, 2 brass sheets, everlasting wick, 2 golden sheets, purest originium, winch mainspring, alloy |
| `mechanical_crafting/aegir_tidesplitter` | `create:mechanical_crafting` | 3 alloy, prismarine crystals, diamond sword, 2 brass, purest originium, leather |
| `mechanical_crafting/iberian_watchlight` | `create:mechanical_crafting` | sea lantern, precision mechanism, purest originium, 2 alloy, 2 brass, dark oak planks |
| `mechanical_crafting/inquisition_rapier` | `create:mechanical_crafting` | purest originium, 2 alloy, 2 iron sheets, precision mechanism, leather |
| `mechanical_crafting/inquisition_lantern` | `create:mechanical_crafting` | chain, 2 iron sheets, purest originium, 2 pink stained glass, sea lantern, alloy |
| `crafting/empty_snow_golem_cage` | `minecraft:crafting_shaped` | 4 iron bars + copper casing + 2 alloy ingots |
| `crafting/originium_cooling_chamber` | `minecraft:crafting_shaped` | empty cage + 2 snow blocks + carved pumpkin |
| `mixing/filtered_molten_originium` | `create:mixing` + basin sieve | filtered molten from molten |
| `mixing/cultured_originium` | `create:mixing` + heated | cultured originium from filtered + 培养液 |
| `mixing/purest_originium_supercooling` | `create:mixing` over a cooler fed blue ice | purest originium item |
| `mixing/purest_molten_accident` | `create:mixing` + superheated | accident: cultured → purest molten |
| `mixing/purest_originium_melting` | `create:mixing` + superheated | late remelt: purest item → purest molten |
| `mixing/purest_molten_supercooling` | `create:mixing` over a cooler fed blue ice | recover purest item from accident fluid |
| `mixing/originium_coolant` | `create:mixing` | water + 培养液 over a cooler → originium coolant |
| `mixing/originium_dust_recycling` | `create:mixing` + heated | 4 captured dust → 1 shard (recovery, not a 1:1 compact) |

Dust production for frozen recipe ids is keyed in datapack JSON under
`data/create_originium_industry/coi_dust_emission/` (recipe / item / item_tag +
`amount`). `COIConfig` `dust_production.*` values **override** the five
processing ids (mill / crush / heated shard mix / superheated melt / alloy mix)
so existing server.toml knobs keep working. Other recipe ids use the datapack
amount only. **Keep these ids working** (or data-gen aliases).

Heat tiers (intentional):

| Recipe | Heat | Default dust |
|---|---|---|
| `milling/raw_originium_milling` | none | 80 |
| `crushing/raw_originium_crushing` | none | 100 |
| `mixing/originium_shard_mixing` | heated | 120 |
| `mixing/originium_mixing` | superheated | 200 |
| `mixing/molten_originium_iron_ingot_mixing` | none (already molten) | 60 |
| `mixing/catalyst_mixing` | heated | **0** |
| `mixing/filtered_molten_originium` | none (sieve-gated) | 80 |
| `mixing/cultured_originium` | heated | 40 |
| `mixing/purest_originium_supercooling` | none (supercooling below, reject heat) | 30 |
| `mixing/purest_molten_accident` | superheated | 250 |
| `mixing/purest_originium_melting` | superheated | 200 |
| `mixing/purest_molten_supercooling` | none (supercooling below, reject heat) | 80 |
| `mixing/originium_dust_recycling` | heated | 80 (datapack only; no `dust_production.*` override) |

**Intentional omissions**

- `mixing/catalyst_mixing` ships `amount: 0`. It is heated, but the feedstock is
  redstone / sugar / lapis / water — no originium — so it must not pollute.
- No furnace, smoker, blast-furnace, or encased-fan processing recipes exist
  for originium; there are no extra mixins for those machines.
- Create 6.0.4 stores the *recipe type* on `ProcessingRecipe.id`. The field
  is absent in 6.0.10. Machine mixins pass the live recipe so
  `DustProductionHelper` can resolve the datapack id through `RecipeHolder.id()`.
  `CreateProcessing` reads NeoForge sized fluid ingredients directly and
  uses the public `getMatchingFluidStacks` method on older Create versions.
- Unmapped processing recipes that still consume originium items/fluids emit via
  a heat-aware fallback (superheated → melting amount, heated → shard-mix amount,
  originium fluid → alloy amount, else tagged-item amount).

JSON files live at `data/<namespace>/coi_dust_emission/*.json`:

```json
{ "recipe": "create_originium_industry:milling/raw_originium_milling", "amount": 80 }
{ "item": "modid:some_item", "amount": 40 }
{ "item_tag": "create_originium_industry:dust_producing", "amount": 40 }
```

Machines submit through `IOridustProducer` (`DustSubmission`). Devices that
reduce emission or absorb chunk dust implement `IDustPurifier` (the kinetic
filter and the Basin/process sieve). A spinning filter with a sieve or a
placed sieve captures a configured fraction and converts it to `originium_dust`
(remainder stays in `ByproductBuffer`). The search covers the emission block,
its neighbours, the faces of adjacent Basins and the Basin two blocks below
a mixer or press. A sieve must face away from its supporting Basin to unlock
filtration there. A second Basin cannot use the back of that sieve.

Aim a Deployer at the sieve position, two blocks from the sieve and three
from the Basin. A hopper can supply either grade. Stick to one grade per
Deployer so it waits while that block is present. Installing a sieve tells the
Basin to check waiting recipes. The final recipe check still runs before
consumption, including when a sieve disappears during a mix.

The filter's item handler accepts one usable sieve from any side when empty.
Its comparator reads the fraction of uses left, rounded up to 1–15, or 0 if empty.
Filters and process sieves offer dust to the top of the inventory immediately
below them and drop any remainder. A sieve mounted on top of its support skips
that inventory so collected dust cannot change the recipe.

A dropped filter keeps its `CapturedDust` and ejects its insert separately.
Both sieve grades use the vanilla `minecraft:block_entity_data` component
with the shared sieve type for `SieveDurability` and any `CapturedDust`
from the process attachment. Inserting that attachment transfers its partial
batch to the filter once. Pristine inserts stack as before.

`originium_dust_nozzle` attaches to an Encased Fan (`IAirCurrentSource`) and
redirects chunk dust into the downwind neighbouring chunk (`DustReason.DIFFUSER`).
It never voids dust.

A critically damped hand travels 144 degrees across five equal sectors. The
sector boundaries follow the configured risk thresholds and maximum dust.
The final five windows are discrete, so they also work without colour. No
animation state is synced. The local player's equipment is only checked when
they request the detailed reading. The comparator and Display Link continue
to use server measurements.

The dust meter copies server chunk dust onto the block entity (goggles /
comparator). Nearby players also receive a low-frequency dirty-set / on-demand
window of chunk dust (`multiplayer.syncDustToClients`, default on). Meter
goggles, debug overlay, and debug tooltips read `VisibleDust` so two
clients looking at the same chunk agree after a short delay. Exposure and
exact infection values sync only to the local player. The `crystal_coverage` payload sends only the player's UUID, visible stage and a transition flag to tracking players and the wearer. The transient `crystal_coverage` attachment interpolates over 48 ticks. Login, respawn, dimension change and new observers use immediate snapshots.

Instruments leave normal empty-hand clicks free. The core and filter accept
sneak-clicks to remove fuel and sieves. Look at a tank-fed bed to inspect its
tank through Create's `IProxyHoveringInformation`. The condenser, cooler, nozzle,
sieves, filter, reactor and meter contribute to the same goggle overlay.

The respirator registers a wearing predicate with Create's `GogglesItem`. The helmet
slot takes priority over an active Curios `head` slot. Holding a spare mask, wearing
two or filling a cosmetic slot does not add protection. Only the working mask
takes wear. Create provides the player slot and the mask joins `#curios:head`.
Run `./gradlew runGameTestServer -Penable_curios_local_runtime=true` to include Curios.

The respirator uses a head-specific item model. The client renders a shared harness and
one of two tank models on players and armour stands. The slot, protection tags and durability
still come from the equipped item. Neither piece gives armour points.

Protection gear (`originium_respirator` head, `originium_filter_canister` chest)
is tagged `originium_protection`. A full set is **2** pieces (`protection.protectionFullSetPieces`;
older configs that still have `4` from the M0 skeleton should retune). Broken gear
drops `originium_dust` back into the factory loop. Filters, process sieves
and harvested crystal beds also yield dust. Recycle it with `mixing/originium_dust_recycling` (heated
mix, 4 dust → 1 shard). Emission is datapack `80` only — not a
`dust_production.*` override — and stays below `FILTER_BYPRODUCT_DUST_PER_ITEM`
(100) so one recycle cannot mint a dust item even at full capture.

`originium_sealed_canister` is an alloy chest upgrade (same slot). It stays in
`originium_protection` and is also tagged `originium_reinforced_protection`, which
applies `alloy_parts.sealedProtectionBonus` (default 0.10) to whatever gain the
piece-count formula left. Iron canister behaviour is unchanged.

Infection stages (additive `infection` section) apply vanilla effects from stored
infection. `ori_dust_sickness` stays the exposure-layer effect.

| Stage | Default infection | Arts damage | Effects |
|---|---|---|---|
| none | below 200 | +0% | — |
| weakness | 200 | +10% | Weakness I |
| restricted | 800 | +20% | Weakness I + Mining Fatigue I |
| growth | 2500 | +30% | Mining Fatigue II + Slowness I + Hunger I |
| bargain | 6000 | +40% | Haste I + Strength I + Hunger II |

In Survival and Adventure, exposure above `infectionThreshold` (500) adds 1 infection per check, 2 in high risk or 3 in critical risk before the configured multiplier and protective equipment. The interval defaults to one second. Wounds add 5 exposure per lost HP in high or critical risk. Over threshold or already infected, wounds also add 2 infection per lost HP, including in clean air. These additions are capped at 10 lost HP per hit before multipliers and gear. Blocked and absorbed damage contribute nothing.

Damage types in `#create_originium_industry:originium_arts` gain the stage bonus once before mitigation when the causing entity is a player and the victim is someone else. The tag includes `minecraft:magic`, `minecraft:indirect_magic`, `create_originium_industry:watchlight` and `#neoforge:is_magic`. Turning off infection stages removes appearance, stage effects and the bonus.

`create_originium_industry:example/datapack_only` is a shipped mapping (amount
33) for GameTests / pack authors. It is **not** a real recipe.

### Purest line and Snow Golem Cooler

Clean route: **basin sieve** filters molten originium → heated mix with 培养液
(`originium_catalyst`, never renamed) → **supercooling** from a cooler below and
**no blaze heat** → `purest_originium`. Dust still emits on every step
(sieve converts captured emission to `originium_dust`).

`purest_molten_originium` is **not** that output. Superheating the cultured
fluid (or remelting the purest item) yields the accident / late intermediate
fluid. Feed the cooler blue ice and mix the fluid again to recover it. M3 meltdown dumps
this fluid and chunk dust — never explode blocks or spawn TNT
(`MeltdownPolicy.explodesBlocks()` is false). The power core follows the
same contract: meltdown dumps `meltdownDustBurst` into the chunk,
`MeltdownPolicy.leakMolten` places up to `meltdownMoltenSources` world
source blocks of `purest_molten_originium` (remaining `purest_originium`
remelts into that spray), and leftover coolant / water become hot water.

### Power core (M3)

A core fits directly onto an ordinary Create Fluid Tank. A valid reactor needs a connected group of two or more tanks without an active boiler. One core at a time can use a controller. The claim lives on the controller and is rechecked when tanks change or chunks reload. The old `reactor_housing` tag stays available to data packs. Old unmounted cores can be drained and collected.

A standard shaft two blocks along the core's outward normal becomes `originium_reactor_shaft`. Its axis must be perpendicular to that normal. Keep one block of air clear for the rod. Removing the core, splitting the tanks below minimum size or blocking the rod releases the shaft with its original axis and waterlogging. The shaft joins Create's kinetic network. Wrenching the mounted core changes the rotation direction.

One charged Snow Golem Cooler under any bottom tank is enough to start. The cooling contributions of all chambers under that footprint add up. Insert `purest_originium` by right-clicking. With no drive, cooling or suitable fluid, a cold reactor stays idle. A running reactor cuts power immediately on losing cooling or fluid, but its current charge can still overheat. Sneak and right-click empty-handed to remove intact fuel. The final click extinguishes any partially burned charge.

The core exposes an insert-only NeoForge item handler alongside its fluid handler.
A hopper, Create funnel or Deployer can load one `purest_originium` per transfer
up to a shared limit of 64. A shutdown rejects automation, including simulated
transfers and player interactions from fake players. Loading by hand resets the trip.

A redstone signal at the core inhibits ignition. The client shows `stopping` until
the current charge is spent and `held` while the loaded reactor waits for the
signal to drop. Cooling faults take precedence. A signal never quenches a burning
charge or changes the comparator's stability scale. No new persistent field is needed.

The client adds reactor data after Create's own fluid tooltip on each part of a
claimed tank group. The hook checks both the current controller and the core's
bounds. It never claims a tank or loads an adjacent chunk. The core includes
`BurnSeconds` in its regular update packet. The server rounds the remaining
time up using its configured period. The value is zero when cold and is never
written to the save. The reserve excludes the burning item.

The `Assembly` client field distinguishes a missing cooler (`install_cooler`) from a cooler with empty timers (`cooler`). `ReactorReadout` serves the core and the shared tank wall through Create's goggle overlay. The sign of S describes a burn only. A cold core can have positive capacity or zero balance with no heat. A burning core with `Driving` false still shows the thermal state and explicitly warns about stopped output. A shutdown shows the recovery instruction once.

The Create controller stores the working fluid. The core exposes its three product buffers for extraction and routes bucket and pipe input to the tank. A converted product stays in a separate buffer until the supply changes fluid type. Conversion pauses when there is no room. Dropped cores preserve these buffers in `minecraft:block_entity_data`. They never copy the controller inventory. Version 1 internal fluids remain available through the buffers.

Kinetic output knobs (COMMON `reactor` section):

| Key | Default | Role |
|---|---|---|
| `generatedRpm` | 32 | RPM magnitude while the core supplies the shaft. Same value for `getGeneratedSpeed` and Create's `BlockStressValues.RPM` / KineticStats tooltip. Create stores a `GeneratedRpm(int)` snapshot. The mod refreshes it and invalidates the provider cache on config load or reload. |
| `stressCapacity` | 256 | SU at 1 RPM. Live `BlockStressValues.CAPACITIES` `DoubleSupplier`. |

Do not hardcode a second RPM at registration. Existing worlds keep the 32 RPM feel unless `generatedRpm` is changed.

Stability: **S = C × M − H**.

- **H** = `coreHeatValue` × (`purestHeatCapacity` when fueled)
- **C** = Σ tank mB × per-mB heat capacity (`coolantHeatPerMb` / `waterHeatPerMb` / `hotWaterHeatPerMb`)
- **M** = `coolingMultiplier` × the sum of cooling under the tank (`normalChamberCooling` / `superChamberCooling`)
- **S > 0** stable: fluids convert toward coolant
- **S ≈ 0** (`|S| ≤ stabilityEpsilon`) borderline
- **S < 0** unstable: fluids convert toward hot water; dust leaks into the chunk
- Instability accumulates via `instabilityGainPerTick` / `instabilityDecayPerTick`. At `meltdownThreshold` (if `enableReactorMeltdown`) the core shuts down, dumps `meltdownDustBurst` dust, leaks remaining fuel as world `purest_molten_originium` (`meltdownMoltenSources` cap), and converts leftover tanks to hot water. Never explodes.

Each charged cooler contributes the multiplier for its active tier. The normal timer
stores 200 ticks per snowball, 1200 per ice or 4800 per packed ice. Blue ice adds
6000 ticks of supercooling and pauses the normal timer. Each timer holds 12000
ticks. NeoForge remaps old `originium_super_cooling_chamber` block and item IDs
to the regular cooler. Each stored timer is clamped to this limit on load.
Idle, cooling and supercooling give
comparator outputs of 0, 7 and 15. Manual use or item automation inserts one
whole charge if it fits. Breaking the cage resets its timers.

Create mixing JSON cannot express the sieve / chamber / no-heat gates. Extra
matching lives at `data/<namespace>/coi_basin_process/*.json`:

```json
{ "recipe": "create_originium_industry:mixing/filtered_molten_originium", "require_sieve": true }
{ "recipe": "create_originium_industry:mixing/purest_originium_supercooling", "cooling": "supercooling", "reject_heat": true }
```

`reject_heat` fails when the block under the Basin is a fading/kindled/seething
blaze burner. Use `"cooling": "cooling"` for a recipe that accepts either
active tier. Legacy `require_cooling_chamber: true` means the same. The mixer
rechecks before consuming inputs. Ice is fuel for the cooler, separate from
the mixer ingredients. Optional recipe-viewer sync version 2 sends a single byte for the tier (0, 1 or 2).

#### Condensate recovery

Fit an Originium Condenser directly on any top tank of a mounted reactor.
Pump from above. Goggles show the shared 2,400 mB header. While
driving with cooling, a supplied vessel and S ≥ 0, the core earns 24 batches
of 100 mB per charge. At the default 1,200 ticks that is one batch every 50
stable ticks. The header is separate from coolant and survives a normal
stop. Excess vents when full. Mining the core or a meltdown loses this
exhaust. Extra fittings only add connections to the same header.

#### Recovery mixing

`mixing/recovery/<output path>` recipes require the plain product as the
Basin recipe filter at both selection and completion. The filter is a ghost
item. The fluids are actual inputs. The seven built-in recipes each make
one item and use Create's standard processing time, which scales with RPM.
On older Create versions that cap mixing at 512 ticks, the mod removes that
cap only for its own recovery recipes. This keeps the near outlets from
draining the shared supply before it reaches the catalyst line.

| Product | Condensate (mB) | Water (mB) | `processing_time` |
|---|---:|---:|---:|
| `minecraft:sugar` | 25 | 0 | 130 |
| `minecraft:redstone` | 25 | 0 | 130 |
| `minecraft:lapis_lazuli` | 25 | 0 | 130 |
| `minecraft:coal_block` | 400 | 0 | 16000 |
| `create:blaze_cake` | 500 | 0 | 3600 |
| `create_originium_industry:originium_dust_sieve` | 500 | 0 | 18000 |
| `minecraft:blue_ice` | 300 | 1000 | 5800 |

#### Reactor example

`create_originium_industry:example/originium_reactor` is a vanilla structure template
under `data/create_originium_industry/structure/example/`. It has no world generation
entry. The file is also a Create schematic. Its 10 × 4 × 3 bounds contain ordinary
tanks and shafts and no stored fuel, fluid, cooling charge or entities. Only the
three Display Links have block entity data, with relative offsets and the
`reactor_rpm`, `reactor_burn_seconds` and `reactor_alarm` source paths.

When Create prints a schematic, `SchematicPrinterMixin` schedules links with a
`COIDisplaySources.Reading` for the printer's existing deferred pass. Otherwise the
bottom link can tick before its source exists and discard its label. On versions
without a native Display Link transformer (including 6.0.4), the same mixin
rotates and mirrors the relative target offset. Other display sources keep
Create's usual behavior.

Regenerate it alongside the Ponder scenes with `python3 scripts/gen_ponder_schematics.py`.
The `--check` mode compares the uncompressed template. `ReactorExampleGameTests` loads
the shipped template, waits for Create to form the tank group, charges the reactor
and checks the three Nixie rows in idle, running and interrupted states.
A second test supplies a real Schematicannon with the 55 parts, rotates the
blueprint 90 degrees and checks all three labelled rows after construction.

#### Exporting examples in game

`/coi blueprint factory`, `/coi blueprint dispatch`, `/coi blueprint station`,
`/coi blueprint twin`, `/coi blueprint fuel_line` and
`/coi blueprint reactor` are local client commands. `WorkshopBlueprint` reads six fixed mod resources and writes to the client's
`schematics` folder only on request. A matching file is reused. An edited copy
keeps its name, and the export uses the next numbered name. No server permissions,
downloads or automatic placement are involved. The cannon tests print all six exports.

In 1.1, running `/coi blueprint` without a name lists the entries with their size,
startup notes and default cannon costs. Hovering reads translated text. Clicking
suggests the existing command in chat. Only submitting the command exports a file.
Shift over a Schematic Table or Schematicannon for the shortcut. Tests compare
menu dimensions with the structures and material counts with the cannon bills.

#### Self-powered factory

`create_originium_industry:example/originium_factory` is the [608-part survival
build](FACTORY.zh-CN.md). The 22 × 14 × 18 template uses the same local coordinate
system as the fuel line. Its 18 recipe filters, two Mechanical Arm routes and
three Display Links store settings only. The player primes the three-block spring
with two water buckets and the reactor with 3,000 mB coolant, one blue ice and
16 Purest Originium. The tank roof feeds two pumps, distributing condensate to
11 additional mixers. Copper casings preserve branch and elbow directions while
the cannon places adjacent pipes. The return shaft and three gearboxes power
the shared drive. Default stress is 4,032 SU before external loads.
The return arm takes from the sieve Depot first and the harvest Depot second.
A hopper buffers sieve drops and a vertical Chute unloads the stationary
interface in batches. The intake test repeatedly removes four items from a
full stack and checks that both paths resume.

`FactoryGameTests` rotates the export, prints it with a Schematicannon and
checks the shaft, harvest rotor and press until after the entire starting charge
would have expired. There is no external drive or subsequent restocking.

#### Surplus fuel for a second reactor (1.1)

`create_originium_industry:example/originium_dispatch` is the [615-part variant](DISPATCH.zh-CN.md).
It reuses the 608-part design, including the ice interlock. A third Mechanical Arm takes
finished Purest Originium from the last Basin. Its two deposit points are inward-facing
Andesite Funnels, one on the original starter hopper and one on a new barrel. Normal
round-robin skips locked or full destinations. The core's input remains insert-only.
The extra arm draws 64 SU at 32 RPM.

The core's Threshold Switch uses `OffBelowAmount=16` and `OnAboveAmount=24`.
A wall torch inverts the signal. Since the cannon can print the torch before the
funnel, the exported funnel block state starts powered. The middle row, `SPARE`,
is driven by a Display Link on the north roof Condenser. Each read resolves the
current tank controller and attached core. The link cannot drain condensate or
retain a reference to a removed core.

`DispatchGameTests` prints the rotated design and runs it under load for 80,000 ticks
from the same starting supplies. A separate test checks both switching points,
alternating deliveries and the full-barrel fallback. `WorkshopDisplayGameTests`
checks the reserve reading across removal and replacement of the core.

#### Workshop power station (1.1)

`create_originium_industry:example/originium_station` is a [63-part workshop engine](STATION.zh-CN.md).
An inverted Threshold Switch below the core holds ignition at 64 seconds of remaining
cold, releasing at 128 seconds. A second switch sees the spare fuel count. Its 0/1
threshold and a torch lock the final ice hopper while the last charge burns. The
water source next to the hopper updates its initial powered state after a cannon
print. The 2 × 2 spring and the rooftop condenser feed a filtered Blue Ice Basin.
Three 2:1 speed increases give the mixer 256 RPM on the standard 32 RPM crank.

`StationGameTests` prints a rotated station, primes it once and processes copper on
three isolated deliveries. It checks for new ice before each charge runs out and waits 13,000 ticks between arrivals to outlast a fully charged cooler. A dry-spring test verifies that ignition stops while fuel
remains, then restores water and ice and uses the remaining charges.

The optional [press output](TWIN.zh-CN.md#让铜锭排队铜板自动入库) uses a horizontal vanilla hopper, a sheet-filtered Smart Chute and a barrel. The same test suite queues two orders of eight ingots. The first waits on an idle Depot. The second arrives after all cold expires and must drain into one free slot after the output backs up. The extra parts are outside the schematic.

#### Linked workshops (1.1)

`create_originium_industry:example/originium_twin` combines the [two plants](TWIN.zh-CN.md)
in a single 33 × 14 × 18 print. The export barrel feeds a nine-block horizontal
belt with an Andesite Funnel at each end. The main shaft turns the intermediate
pulley via a horizontal Gearbox and two small Cogwheels. A half-turn puts the
station inlet opposite the barrel. Only the station drives the press over the Depot.

`scripts/twin.py` reuses both layouts. Each belt segment carries length, index and
controller data so the Schematicannon can reconstruct it in print order.
The twin template seeds both core block entities with only their drive setting.
This makes the cores available when Create transforms the schematic. The core
checks the printed cross-shaft axis and accounts for reflections. Its safe writer
keeps the wrench direction and leaves out fuel, fluids and operating state.
Existing placed reactors retain their saved direction.

`TwinGameTests` checks both cores in all 12 rotation and mirror settings. A second
test supplies 689 parts and two gunpowder, rotates the build 180° and primes both
sites. Only the main reactor gets 16 starter charges.
Over 90,000 ticks it checks that the belt runs even with the press at rest, the
main network stays at 4,096 SU, and the second reactor starts repeatedly, makes
ice and drives the press through a copper ingot. The two shafts remain separate.

#### Automated fuel line

`create_originium_industry:example/originium_fuel_line` is the [399-part survival
example](FUEL_LINE.zh-CN.md). Its size is 21 × 14 × 16. The only block entity
data in the file is the Mechanical Arm's relative route, seven recipe filters,
eleven intake filters and three Display Link settings. All fluids, items, heat,
cold and rotation come from the player. The assembly uses a normal bearing
at half drive speed. The catalyst pump has three equal-length outlet runs so
a short 100 mB batch reaches all three destinations.

`scripts/fuel_line.py` defines local X/Z relative to the bearing at (4, 9, 10)
and Y relative to the floor. `scripts/gen_ponder_schematics.py --check` also
checks this example. `FuelLineGameTests` places the shipped template in a
running world so the scheduled bed ticks survive. A second test prints it
rotated with a real Schematicannon. Both use a single external drive and
supply the eleven filtered intakes, water and coolant. They verify repeated
fuel delivery, delayed sieve insertion, the redstone hold and the output shaft.

The cooler implements Create’s `ThresholdSwitchObservable`. The reading is
seconds left in the active tier, rounded up like the Display Link. The switch
ignores the ice input slot for its UI. Comparators still read the tier. The
fuel line uses the stock 128 and 64 second thresholds. A wall torch under the
core inverts this signal, so the next ignition stays locked when ice runs low.

### Alloy housing

`originium_alloy_ingot` crafts into factory parts, not a dead-end ingot:

- **Casing** — andesite casing + alloy (crafting table or Create item application).
  Adjacent faces cut process emission by 10% each (cap 50%).
- **Alloy sieve** — upgrade of `originium_dust_sieve`. 70% process capture / 75%
  kinetic-filter capture; 1500 durability. Same attachment rules; insertable
  into the existing filter (`SieveKind` is additive NBT).
- **Sealed canister** — alloy chest protection (see protection tags above).
- **Core housing** — 4 casings + empty cage. 20% seal per face. Tagged
  `reactor_housing` for pack compatibility.

Housing runs in `DustSubmission` on `MACHINE_PROCESSING` **before** purifiers.

## Tags

### Published (`c` namespace)

| Tag | Values | Status |
|---|---|---|
| `c:ingots/originium_alloy_ingot` | `originium_alloy_ingot` | Frozen (non-standard path, already used) |
| `c:ingots/originium_alloy` | `originium_alloy_ingot` | Conventional alias; keep both |
| `c:ores` / `c:ores/originium` | `raw_originium_ore`, `deepslate_raw_originium_ore` | Additive |
| `c:ores_in_ground/stone` | `raw_originium_ore` | Additive |
| `c:ores_in_ground/deepslate` | `deepslate_raw_originium_ore` | Additive |
| `c:ore_rates/singular` | both ore blocks | Additive |
| `c:raw_materials` / `c:raw_materials/originium` | `raw_originium` | Additive |
| `c:fluid/molten_originium` | `molten_originium` | Frozen |
| `c:fluid/purest_molten_originium` | `purest_molten_originium` | Frozen |
| `c:fluid/originium_catalyst` | `originium_catalyst` | Frozen |
| `c:fluid/originium_coolant` | `originium_coolant` | Additive |
| `c:fluid/hot_water` | `hot_water` | Additive |
| `c:fluid/filtered_molten_originium` | `filtered_molten_originium` | Additive |
| `c:fluid/cultured_originium` | `cultured_originium` | Additive |

### Declared in `COITags` (`create_originium_industry` namespace)

| Tag | Purpose | JSON |
|---|---|---|
| `item/originium_materials` | raw, shard, originium, dust, purest | present |
| `item/dust_producing` | items whose processing emits chunk dust | present (raw, shard, originium, dust, purest) |
| `entity_type/originium_infected` | Regeneration, hit exposure and death dust for hostile mobs | present (five infected variants) |
| `item/originium_protection` | protection gear that reduces exposure/infection | present (`originium_respirator`, `originium_filter_canister`, `originium_sealed_canister`) |
| `item/originium_reinforced_protection` | alloy-grade extra protection bonus | present (`originium_sealed_canister`) |
| `block/dust_sources` | blocks that emit dust | present (empty; future COI machines) |
| `block/dust_filters` | blocks that remove/modify dust | present (`originium_dust_filter`, `originium_dust_sieve`, `originium_alloy_sieve`, `originium_dust_nozzle`) |
| `block/pollution_resistant` | adjacent housing that seals process emission | present (`originium_alloy_casing`, `originium_core_housing`) |
| `block/reactor_housing` | Legacy casing group | present (same as pollution_resistant) |
| `block/reactor_cooling` | Cooling chambers beneath the tanks | present (Snow Golem Cooler) |
| `block/raw_originium_ores` | stone + deepslate raw originium ore | present |
| `fluid/originium_fluids` | all originium fluids | present (includes filtered + cultured + coolant; not hot water) |

Do not put `originium_debug_wand` in material tags. Alloy ingot is an ingot,
not an `originium_materials` member (see `COITags` comment).

## Lang key conventions

Pattern: `<category>.create_originium_industry.<path>`

| Category | Example |
|---|---|
| `item` | `item.create_originium_industry.originium` |
| `block` | `block.create_originium_industry.originium_dust_filter` |
| `fluid` | `fluid.create_originium_industry.molten_originium` |
| `effect` | `effect.create_originium_industry.ori_dust_sickness` |
| `itemGroup` | `itemGroup.create_originium_industry.main` |
| `commands` | `commands.coi_debug.dust.get` |
| `hud` | `hud.create_originium_industry.sickness` / `.high_dust` / `.reactor_unstable` |
| `infection_stage` | `infection_stage.create_originium_industry.weakness` |
| `advancements` | `advancements.create_originium_industry.obtain_raw_originium.title` |
| `ponder` | `create_originium_industry.ponder.<sceneId>.header` / `.text_N` and `.ponder.tag.<id>` |
| `subtitles` | `subtitles.create_originium_industry.filter_work` |
| `jei` | `jei.create_originium_industry.basin_process` / `.dust_emission` / `.reactor` / `.info.*` |

Keep `en_us` and `zh_cn` in lockstep. Ponder uses `Component.translatable`
with stable scene ids.

Create looks up `<description id>.tooltip.summary` for Shift. Most block
items use a `block.` key. Keep any existing `item.` alias in sync. The
Power Core and Dust Filter also use numbered `tooltip.controlN` and
`tooltip.actionN` pairs for Ctrl. Start at 1 without gaps. The cooler's goggle hint shows the active tier and time left. It checks for a Fluid Tank directly above the cage.

### Known missing keys (do not delete; still referenced in Java)

None at the moment. Filter / goggle / HUD / debug tooltip strings live in
`en_us.json` and `zh_cn.json`. If you add a `Component.translatable` call,
add both language keys in the same change.

## Additive ids (do not rename once shipped)

New ids are fine. Do not reuse a frozen id for a different object.

### Optional compat

| Mod | `mods.toml` | Behaviour |
|---|---|---|
| JEI (`jei`, 19.8+) | `optional`, client | Loads `compat.jei.COIJeiPlugin` when present. Categories: basin process gates, dust emission, reactor info, plus ingredient info pages. `compileOnly` API; the published jar does **not** package JEI. |
| EMI (`emi`, 1.1.13+) | `optional`, client | Discovers `compat.emi.COIEmiPlugin` through `@EmiEntrypoint`. Same categories, workstations and information as JEI. Only the API is on the compile classpath. |
| Create: Aeronautics / Sable (`aeronautics`, `sable`) | `optional`, both | `compat.WorldSpace` remaps plot-grid positions to the sublevel `logicalPose()` so dust is keyed by logical overworld chunks and does not travel with the ship. Identity mapping if Sable is absent or the bridge fails. Neither Sable nor Sable Companion is packaged in this jar. |

Both plugins consume the same records in `compat.recipeviewer`. The main mod,
GameTests and network payload have no dependency on viewer classes. EMI uses
synthetic recipe ids starting with `/` to distinguish reference pages from the
original Create recipes. Each id includes the category, rule kind where applicable,
source namespace and path. The reference pages disable recipe trees and do not
appear in the craftable menu. Attachments are catalysts.

To check a client build, run `./gradlew runClient` with the desired flags.

| Local viewers | Gradle flags |
|---|---|
| JEI only | Default |
| EMI only | `-Penable_jei_local_runtime=false -Penable_emi_local_runtime=true` |
| Both | `-Penable_emi_local_runtime=true` |
| Neither | `-Penable_jei_local_runtime=false` |

The CI matrix checks server startup, shared data and jar contents. On the client,
open uses for a sieve, dust and the power core. Look for a single set of categories,
a 60% extra shard on milling, and updated fuel values after a server sync.

With JEI 19.21.2.313 and EMI 1.1.24 together, EMI's development diagnostics
can flag duplicate JEI tag recipes. For example, JEI exposes block and item
tags for `c:ores/originium` under the same synthetic id `jei:/c/ores/originium`.
Both tags are needed by other mods. These warnings do not duplicate COI's
process pages. To use only one viewer, either plugin works independently.

The optional clientbound `create_originium_industry:viewer_sync` payload carries
basin requirements, effective recipe / item / tag emissions, fuel ticks and tank
capacity. It precedes the vanilla recipe update at login and on `/reload`.
Changing server settings requires a new sync to refresh the pages. Disabled dust
production retains entries with amount zero. These values describe emissions
before any filter capture.

The client replaces its entire snapshot on each sync and clears it on logout.
Viewer pages never mutate the gameplay indexes. Connections without this
channel have no custom mappings and use local reactor defaults. To keep login
available, mappings are omitted with a server warning if a map exceeds 16,384
entries, an id exceeds 32,767 characters, or the estimated payload exceeds 1 MiB.
The gameplay rules still apply.

The three categories share `ViewerPage` and `ViewerLayout`. Equipment alternatives
cycle in one attachment slot, and each fluid input preserves its matching stacks
and amounts. Only the actual processing products appear as outputs. A percentage
marks a chance result. Hovering the heading reveals the source id and full notes.
Oversized modpack recipes keep hidden ingredients searchable and display a count
in the header. Rules without any available inputs or results stay in the
server data but have no empty viewer page.

Both viewers use the existing JEI category and information keys.

| Key | Role |
|---|---|
| `jei.create_originium_industry.basin_process` | Basin sieve / cooling-chamber / no-heat gates |
| `jei.create_originium_industry.dust_emission` | `coi_dust_emission` recipe / item / tag amounts |
| `jei.create_originium_industry.reactor` | Power-core fuel duration, tank group, cooling and connecting rod |
| `jei.create_originium_industry.info.*` | Ingredient info pages (`display_link`, `power_core`, `purest_originium`, `originium_coolant`, `dust_filter`, `dust_sieve`, `originium_dust`, `originium_contaminated_grass_block`, `budding_originium`, `originium_crystal_bed`, `originium_crystal_cluster`) |

Ponder scene ids (additive; do not rename once shipped):

| Scene id | Schematic | Attached to |
|---|---|---|
| `dust_generation` | `ponder/dust_generation.nbt` | dust meter, raw originium, originium dust, millstone |
| `dust_filter` | `ponder/dust_filter.nbt` | kinetic filter, sieves, nozzle |
| `purest_supercooling` | `ponder/purest_supercooling.nbt` | empty cage, cooler, either sieve, purest originium |
| `power_core` | `ponder/power_core.nbt` | power core, cooler, core housing, Fluid Tank and Shaft |
| `originium_geode` | `ponder/originium_geode.nbt` | raw originium, matrix, budding originium, all three buds and the mature cluster |
| `crystal_clusters` | `ponder/crystal_clusters.nbt` | crystal bed, contaminated grass, crystal cluster, dust meter, dust, shard, respirator, either canister |
| `crystal_farming` | `ponder/crystal_farming.nbt` | crystal bed, alloy casing, matrix, mechanical harvester |
| `catalyst_supply` | `ponder/catalyst_supply.nbt` | crystal bed, originium dust, mechanical pump |
| `sieve_feeding` | `ponder/sieve_feeding.nbt` | either sieve, purest originium, deployer |
| `fuel_supply` | `ponder/fuel_supply.nbt` | power core, snow golem cooler, purest originium, threshold switch |
| `factory_recovery` | `ponder/factory_recovery.nbt` | condenser, power core, snow golem cooler, mechanical pump |
| `surplus_fuel` | `ponder/surplus_fuel.nbt` | purest originium, power core, condenser, threshold switch, mechanical arm, andesite funnel |
| `workshop_restart` | `ponder/workshop_restart.nbt` | power core, snow golem cooler, condenser, threshold switch, mechanical press |
| `powered_tools` | `ponder/powered_tools.nbt` | impact drill, flywheel saw, alloy ingot |
| `whalefall_forge` | `ponder/whalefall_forge.nbt` | Whalefall, Resonant Marrow, Pressure Scute |
| `daybreak_forge` | `ponder/daybreak_forge.nbt` | First Light of Dawn, Everlasting Wick, Winch Mainspring |

The other 18 [armaments](ARSENAL.zh-CN.md) each have a separate `<item_id>_forge`
lesson with six keyframes. They share the two regional stages above. Either
trophy in a recipe links to the same lesson as its output. In Ponder, page
through all uses of a trophy with the scroll wheel or the navigation arrows.
The twenty finished weapons each open a single page. There are forty links
from the six trophies, including both parts of the older anchor and mirror.

Tag id: `originium_industry`.

Schematics are gzip vanilla structure NBTs at
`assets/create_originium_industry/ponder/<schematic>.nbt`. Regenerate with
`python3 scripts/gen_ponder_schematics.py`. Pass `--check` to compare the
uncompressed structures against the generator without modifying any files.
All scenes use a 7 × 7 plate. Keep the indicator faces visible from the
northwest and put each sieve and nozzle support opposite its facing. A cooler stands directly below the Basin.

In each forge lesson the player faces south toward a north-facing 5 × 5
crafter wall. Ingredients come from the active mechanical recipe. Its first
column is at x = 5 and its top row is at y = 6. Both wings feed the middle
column and the bottom cell feeds the depot below. Ponder's virtual crafters
need an explicit result, so the server tests independently verify that real
walls accept the combat drops and craft each weapon.

The workshop lesson uses the station layout at (x − 1, y + 1, z) with a press and
a depot at the output. The camera turns to expose the ice hopper and the mixer.
The station test primes that same stage once. Each of two single-charge deliveries
13,000 ticks apart must make a sheet and leave replacement ice behind.

Each call to `IndustryScene.caption` adds one keyframe. Keep the count in
`COIPonderKeys` and both languages in sync. GameTests load each template,
check block states, attachment positions and caption keys. For a client
check, hold **W** on the item, jump between keyframes and replay. In the
purest line look for the burner disappearing before each ice input. The
core must stop when emptied. Meltdown is a separate outcome. In the field
lessons verify the two pickaxe drops, the heated recycling step, the
overdrive models and the repair material. The in-game index comes from
the same item lists as the shortcuts. The Millstone keeps its shortcut
and stays in Create's index.

### Advancements (additive)

The datapack path is the advancement id (`create_originium_industry:<path>`).
The 20-node tree uses parent links for display. Players can earn milestones
out of order. Retain the ids and the names of
existing criteria to keep saved progress. The three nearby events use the
block bounds expanded by 16 blocks on each axis in the same level.

| Advancement id | Trigger | Notes |
|---|---|---|
| `root` | `minecraft:tick` | Tab root |
| `find_iberia` | `minecraft:location` | Enter any Iberian ruin |
| `find_aegir` | `minecraft:location` | Enter any Aegir ruin |
| `coastal_survey` | `minecraft:location` | Visit all four outposts in any order for 100 XP |
| `meridian_voyage` | `minecraft:location` | Visit all eight landmarks in any order for 200 XP |
| `recover_sentry_part` | `minecraft:inventory_changed` | Obtain any item in `#create_originium_industry:sentry_parts` |
| `obtain_coastal_armament` | `minecraft:inventory_changed` | Obtain any item in `#create_originium_industry:coastal_armaments`, including the mirror |
| `stand_the_watch` | `counter_attack`, `turn_arrow`, `shelter_ally` | Complete all three defences in any order for 100 XP |
| `obtain_raw_originium` | `minecraft:inventory_changed` | Raw Originium item |
| `obtain_crystal_cluster` | `minecraft:inventory_changed` | Intact mature cluster from either growth path |
| `obtain_cooling_chamber` | `minecraft:inventory_changed` | Snow Golem Cooler. Empty cages do not count. |
| `obtain_purest_originium` | `minecraft:inventory_changed` | Solid Purest Originium |
| `dust_exposure` | `create_originium_industry:dust_exposure` | First exposure gain from dust fog or crystal contact |
| `dust_purified` | `create_originium_industry:dust_purified` | Nearby positive capture by a kinetic filter or sieve, including partial yields |
| `start_power_core` | `create_originium_industry:power_core_started` | Nearby assembled reactor starts powering the external shaft |
| `obtain_alloy` | `minecraft:inventory_changed` | First `originium_alloy_ingot` |
| `obtain_power_tool` | `minecraft:inventory_changed` | Obtain either powered tool |
| `obtain_protection` | `minecraft:inventory_changed` | Any item tagged `originium_protection` |
| `infection_stage` | `create_originium_industry:infection_stage` | First symptomatic infection stage (weakness+) |
| `power_core_meltdown` | `create_originium_industry:power_core_meltdown` | Nearby players when a core actually melts down |

Criterion trigger ids (`dust_exposure`, `dust_purified`, `power_core_started`, `infection_stage`, `power_core_meltdown`, `counter_attack`, `turn_arrow`, `shelter_ally`) are additive registry ids. Do not rename them.

The three criteria of `stand_the_watch` credit only the defending player. A
successful Riposte, Briar Crown or Nacre spends the counter stance and grants
`counter`. Leeward must actually reverse a hostile arrow for `deflect`.
Safe Harbour must catch lethal damage for another eligible player or the
caster's own tame animal for `rescue`. Starting a cast grants no progress.

### Sound events (additive)

`sounds.json` keys match registry paths. The two cooler events use mono, positional sounds with a shared interval for adjacent cages.

| Sound id | Role | Subtitle key |
|---|---|---|
| `cooler_snow` | Puff of snow during cooling | `subtitles.create_originium_industry.cooler_snow` |
| `cooler_frost` | Ice cracking during supercooling | `subtitles.create_originium_industry.cooler_frost` |
| `filter_work` | Kinetic filter loop + process-sieve capture one-shot | `subtitles.create_originium_industry.filter_work` |
| `high_dust` | Client ambience at HIGH / CRITICAL chunk dust | `subtitles.create_originium_industry.high_dust` |
| `reactor_steady` | Power core burning fuel with S≥0 and instability below warning | `subtitles.create_originium_industry.reactor_steady` |
| `reactor_alarm` | Power core burning fuel while S<0 or instability ≥ warning | `subtitles.create_originium_industry.reactor_alarm` |

High-dust volume follows `simplifyParticles` / `particleDensity`. `reduceFlicker` holds alarm volume steady instead of pulsing. `enableIndustrialSounds` / `soundDensity` mute or scale the set.

`nonColorAlerts` (default false) prefixes ASCII icons on meter goggles, reactor goggles, and the small HUD cues, and uses `high_dust` as a quiet exposure fallback so high dust / exposure / reactor-unstable stay readable without color. Subtitle keys stay the existing `sounds.json` entries. `highContrastIndicators` also restyles those goggle / HUD lines (brighter formatting, opaque plates). Options off keep the original color-coded tags.

### Field equipment sounds

The original field gear and first pair of relics use 37 positional events and 74 mono Vorbis files at 48 kHz.
The other 18 add 112 more events. Their ids use the short item name followed by the action, for example `marlin_silk_hook`. Each melee or support weapon has draw, swing, latch and three technique cues. A ranged weapon has draw, open, seat, latch and three shot cues. All equipment together uses 186 recorded-effect files. They share
the Players sound category and the subtitle key `subtitles.create_originium_industry.<event>`. An observer
plays draw and swing cues from the hand animation. The server sends the
impact, overdrive switch, reload, focus, shot and reveal cues.

| Equipment | Sound events |
|---|---|
| Impact drill | `drill_work`, `drill_overdrive` |
| Flywheel saw | `saw_work`, `saw_overdrive` |
| Probe and overdrive switch | `probe_tick`, `clutch_in`, `clutch_out` |
| Tide’s Lament | `tide_draw`, `tide_swing`, `tide_impact` |
| Whalefall | `anchor_draw`, `anchor_swing`, `anchor_latch`, `anchor_haul`, `anchor_plunge`, `anchor_sweep` |
| First Light of Dawn | `prism_draw`, `prism_swing`, `prism_latch`, `prism_ray`, `prism_beam`, `prism_vigil` |
| Law of the Golden Age | `rapier_draw`, `rapier_thrust`, `rapier_strike`, `rapier_mark` |
| Ember of Homecoming | `lantern_chain`, `lantern_reveal` |
| The First Toll | `watchlight_draw`, `watchlight_open`, `watchlight_eject`, `watchlight_eject_one`, `watchlight_seat`, `watchlight_close`, `watchlight_focus`, `watchlight_fire`, `watchlight_impact` |

Work cues start on contact, then follow the spindle. Industrial sound settings
control these repeated cues and `reduceFlicker` doubles their interval. The
lantern signals newly revealed targets once per pulse. Reload sounds fall on
ticks 5, 12, 23 and 31. A fresh cylinder skips ejection. A lone spent case
gets a single drop. Two or more cases use the longer spill.
A shot includes a catch as the next chamber comes into position.

Minecraft chooses an alternate take on repeated shots, strikes and tool work.
[Recording credits](../src/main/resources/COI-SOUND-CREDITS.txt) accompany
the shipped sounds. The [remixing guide](../scripts/art/README.md#recorded-effects)
covers source verification and offline checks.

## Debug surface

- Command: `/coi_debug` (OP 2, gated by `debug.enableDebugCommands`)
- Item: `originium_debug_wand`
- Reactor subcommands read a targeted power core (`reactor status`, `reactor stabilize`).
  Command names stay frozen.
- Perf subcommands (`perf`, `perf run`, `perf seed`, `perf clear`) are additive.
  They print `PerfProbe` timings and can seed a 10×10 dusty grid. See [PERF.md](PERF.md).
