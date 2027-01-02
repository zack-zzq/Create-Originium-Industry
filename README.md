<p align="center"><img src="./src/main/resources/logo.png" alt="Create: Originium Industry" width="200"></p>
<h1 align="center">Create: Originium Industry</h1>
<p align="center">机械动力：源石工业</p>

<div align="center">
    <a href="https://github.com/zack-zzq/Create-Originium-Industry/actions/workflows/build.yml"><img src="https://github.com/zack-zzq/Create-Originium-Industry/actions/workflows/build.yml/badge.svg" alt="Build"></a>
    <a href="https://github.com/zack-zzq/Create-Originium-Industry/releases"><img src="https://img.shields.io/github/v/tag/zack-zzq/Create-Originium-Industry?sort=date&label=Version" alt="Version"></a>
    <a href="LICENSE"><img src="https://img.shields.io/github/license/zack-zzq/Create-Originium-Industry" alt="License"></a>
    <a href="https://www.curseforge.com/minecraft/mc-mods/create-originium-industry"><img src="https://cf.way2muchnoise.eu/1247319.svg" alt="Curseforge"></a>
    <a href="https://modrinth.com/mod/create-originium-industry"><img src="https://img.shields.io/modrinth/dt/create-originium-industry?logo=modrinth&label=&suffix=%20&style=flat&color=242629&labelColor=5ca424&logoColor=1c1c1c" alt="Modrinth"></a>
</div>

**[1.1.0 release notes](docs/releases/1.1.0.md)** · [Modrinth](https://modrinth.com/mod/create-originium-industry) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/create-originium-industry) · [中文指南与六套蓝图](docs/README.md)

Grow Originium in geodes, harvest it with [Create](https://github.com/Creators-of-Create/Create) contraptions and refine it into fuel. Mount a Power Core on Fluid Tanks, feed Blue Ice to the Snow Golem Coolers below and use the turning shaft to power the next harvest.

[![The main factory sends surplus fuel along a belt to a second workshop](docs/images/twin.png)](docs/TWIN.zh-CN.md)

[**Watch the gameplay demo on Bilibili**](https://www.bilibili.com/video/BV1Mg2Wz2EoL/) · [Chapter guide / 章节索引](docs/README.md#gameplay-demo) · 18:16 · Chinese captions

Follow the first harvest into the reactor, explore surplus fuel delivery at 10:13, or jump to the twin-propeller airship at 17:18. The footage uses the 1.1 development build. Some waits are shortened.

**[1.2 development preview · 海岸手册](docs/COAST.zh-CN.md)**

Find an Iberian beacon or a chapel on the shore. Ring the bell to interrupt the warden’s hammer, then search for a tide chart. Dive at the red X to explore a broken aqueduct or an Aegir tide court. Sidestep charging skimmers and breathe above the grates. Recover a [distinctive pattern](docs/COAST.zh-CN.md#把纹样带回去) at each site to decorate your banners and shields. All ruins generate in new chunks with structures enabled.

Eight [large landmarks](docs/COAST.zh-CN.md#大型遗迹) join the four outposts. Climb the Afterglow Cathedral, cross the Tidespan Viaduct, board the wreck in Brokenspar Harbor or ascend the Solar Citadel. Their Deep Sea Surveys lead to the Sunken Circuit, Leviathan Dock, Turbine Hall or Prism Observatory. Each site has its own reusable banner pattern.

Try the hand cranks at the smaller ruins. Switch the chart-room lamp, ring the chapel bell from behind its frame or reverse the impeller at the aqueduct. A submerged water wheel keeps the Tide Court’s two clock hands moving.

Follow the shafts to [working machinery](docs/COAST.zh-CN.md#还在运转的机器). Read the cathedral’s rose clock, lower supply barrels from the harbor cranes and crank open a submerged sluice. Aegir sealed switches disengage the clutches behind the great rotors.

Each landmark has four [sentries](docs/COAST.zh-CN.md#遗迹守卫) on patrol. On shore, dodge the Winch Hound’s leap and leave the Fog Lamplighter’s ring before it ignites. Ring a bell to interrupt both attacks. Underwater, wait for the Rivet Pincer to open its armored claws. A working air grate shields divers from the Bell Medusa’s electric pulse.

| [Afterglow Cathedral](docs/COAST.zh-CN.md#余晖大圣堂) | [Sunken Circuit](docs/COAST.zh-CN.md#沉降环城) |
| --- | --- |
| ![The cathedral’s rose clock and twin towers on the shore](docs/images/coast/cathedral.jpg) | ![The outer ring and pressure well seen with Night Vision and extended underwater visibility](docs/images/coast/circuit.jpg) |

Try the [twelve entrances in seed `615863`](docs/COAST.zh-CN.md#查找遗迹). Recover a rare component from each of the [six sentries](docs/COAST.zh-CN.md#遗迹守卫) or collect [all twelve patterns](docs/COAST.zh-CN.md#把纹样带回去) for your banners and shields.

### Coastal armaments in 1.2.0-dev

Bring two different parts from the same region to a powered **5 × 5 Mechanical Crafter** wall. At least one must come from a large landmark. Only player-credited kills of the original ruin guards yield these parts. Hold **W** over either recovered part and turn the pages in Ponder to see every weapon that uses it. Holding **W** over a finished weapon opens its own recipe directly.

[Explore the 19 armaments and 57 techniques](docs/ARSENAL.zh-CN.md). Pull a group together with Seamripper, turn arrows back with Petrel’s Verdict or open A Light in the Rain to save a teammate. The earlier First Light of Dawn mirror has its own [recipe and controls](docs/FIELDWORK.zh-CN.md#长夜将明--伊比利亚单手镜杖).

- **Melee and casting.** Tap Use, release after the latch, or crouch at full release. Attack still swings normally.
- **Rifles and bows.** Attack fires one shot. Hold Use to aim, then attack after the click. Crouch during the aimed shot for the third technique. Carry Originium Shards for automatic reloads, or press **R** to top up.

[![Eight Aegir armaments with their English and Chinese names](docs/images/armada/sea.jpg)](docs/ARSENAL.zh-CN.md#阿戈尔)
[![Eleven Iberian armaments with their English and Chinese names](docs/images/armada/shore.jpg)](docs/ARSENAL.zh-CN.md#伊比利亚)

### Where to start in 1.1.0

- **Build your first reactor.** Run `/coi blueprint` to browse six schematics. Use the [fuel line](#automated-originium-fuel-line) to make the first 16 Purest Originium for a [self-powered factory](#self-powered-originium-factory).
- **Supply another workshop.** Run `/coi blueprint twin` to export [two plants and their belt](#both-plants-on-one-schematic). The main plant keeps a fuel reserve. The second runs its press when a delivery arrives.
- **Head into the field.** The [respirator](#reading-the-machines) doubles as Engineer’s Goggles. Read the dust dial, spot [infected mobs](#infected-mobs) by their crystal growths and forge [four pieces of field equipment](#field-weapons) from workshop products.

**Upgrading from 1.0.x?** Back up the world, then replace the JAR on both sides. Old ore remains mineable. New terrain generates Originium only in [geodes](#originium-geodes). Older upgraded coolers load as standard Snow Golem Coolers. Feed them Blue Ice for supercooling. The 608-part factory from 1.0.1 can keep running. See the [surplus retrofit](docs/DISPATCH.zh-CN.md) to add a second plant.

## Requirements

- Minecraft **1.21.1** with **Java 21**
- NeoForge **21.1.147 or later in 21.1.x**
- Create **6.0.4 or later in 6.0.x**

For a new installation, use **Create 6.0.10 with NeoForge 21.1.219**.
Install the mod on both the client and server. Create 6.0.10 and 6.0.11 require at least that NeoForge version.
See the [tested combinations](docs/REGISTRY.md#create-compatibility) for older packs.

Optional (the game loads without them):

- **Curios** 9.x — wear the Originium Respirator in the head accessory slot alongside a helmet
- **JEI** 19.8+ or **EMI** 1.1.13+ — extra pages for basin attachments, dust emission, and the power core
- **Create Aeronautics and Sable** — shipboard machines release and measure dust in the Overworld chunks beneath the moving ship

## Building an Originium workshop

Crushing and refining release dust into nearby chunks. Capture it at the machine with sieves, filter the air and wear protective gear before servicing a busy line. Prolonged exposure can lead to [Oripathy](#living-with-oripathy).

Choose what to make from your harvest.

1. **Alloy route** — molten originium + iron → originium alloy ingot (safer structural material).
2. **Purest route** — filter molten originium in a Basin with a sieve, then mix in Originium Catalyst (培养液) over heat. Replace the burner with a Snow Golem Cooler and feed it blue ice. Mix 100 mB of Cultured Originium into one Purest Originium. Superheating the culture produces Purest Molten Originium, which the same cooler can recover.

### Choosing a schematic

Run `/coi blueprint` and reopen chat. Hover over a [plan in the list](docs/images/blueprints.png) to check the space, materials, gunpowder and startup supplies. Click a row to fill in the command, then press **Enter** to save that one schematic. At a Schematic Table, choose the filename shown in chat.

For a first build, try the [single reactor](#originium-reactor). If you already have a factory, the [workshop station](docs/STATION.zh-CN.md) accepts individual fuel deliveries. Choose [linked workshops](docs/TWIN.zh-CN.md) to print both plants and their connecting belt together.

## Machines, materials and field equipment

[中文野外指南 · 晶洞采集、防护、感染生物和武器用法](docs/FIELDWORK.zh-CN.md)

### Items

See the [in-game material chart](docs/images/materials.png) for the materials, processing stages and protective gear.
Craft an **Originium Respirator** from Engineer's Goggles, three leather, two andesite alloy and an Originium Dust Sieve. It enables Create's instrument readouts. Wear it in the helmet slot or the [Curios head slot beside a helmet](docs/images/curios.png). Only one active mask counts, even with both slots filled. Both [canisters](docs/images/canisters.png) work in the chest slot. A spare in either hand stays intact and gives no protection. The valve, copper pipe and dial are visible in your inventory and [on your back](docs/images/protection.png).
Look for a copper body and steel bands on the standard canister. The sealed upgrade has a dark alloy body, brass bands and a locking clasp.

| Id | English | 中文 |
|---|---|---|
| `raw_originium` | Raw Originium | 粗制源石 |
| `originium_shard` | Originium Shard | 源石碎片 |
| `originium` | Originium | 源石 |
| `originium_dust` | Originium Dust | 源石尘 |
| `originium_alloy_ingot` | Originium Alloy Ingot | 源石合金锭 |
| `purest_originium` | Purest Originium | 至纯源石 |
| `originium_dust_sieve` | Originium Dust Sieve | 源石尘滤网 (Basin/process attachment; also kinetic-filter insert) |
| `originium_dust_nozzle` | Originium Dust Nozzle | 源石尘分散滤网 (Encased Fan attachment) |
| `empty_snow_golem_cage` | Empty Snow Golem Cage | 空的雪傀儡冷却室 |
| `originium_cooling_chamber` | Snow Golem Cooler | 雪傀儡冷却室 |
| `originium_respirator` | Originium Respirator | 源石防护面罩 (head slot) |
| `originium_filter_canister` | Originium Filter Canister | 源石滤毒罐 (chest slot) |
| `originium_sealed_canister` | Originium Sealed Canister | 源石密封滤毒罐 (alloy chest upgrade) |
| `originium_flywheel_saw` | Originium Flywheel Saw | 源石飞轮锯 |
| `originium_impact_drill` | Originium Impact Drill | 源石冲击钻 |
| `aegir_tidesplitter` | Tide’s Lament | 涌潮悲歌 |
| `iberian_watchlight` | The First Toll | 破寂钟声 |
| `inquisition_rapier` | Law of the Golden Age | 黄金遗律 |
| `inquisition_lantern` | Ember of Homecoming | 归航余火 |
| `originium_debug_wand` | Originium Debug Wand | 源石调试棒 (creative / OP) |

### Blocks

| Id | English | 中文 |
|---|---|---|
| `originium_dust_filter` | Originium Dust Filter | 源石尘滤网机 |
| `originium_dust_sieve` | Originium Dust Sieve | 源石尘滤网 |
| `originium_dust_nozzle` | Originium Dust Nozzle | 源石尘分散滤网 |
| `originium_dust_meter` | Originium Dust Meter | 源石尘计 |
| `empty_snow_golem_cage` | Empty Snow Golem Cage | 空的雪傀儡冷却室 |
| `originium_cooling_chamber` | Snow Golem Cooler | 雪傀儡冷却室 |
| `originium_power_core` | Originium Power Core | 源石动力核心 |
| `originium_alloy_casing` | Originium Alloy Casing | 源石合金壳体 |
| `originium_alloy_sieve` | Originium Alloy Sieve | 源石合金滤网 |
| `originium_core_housing` | Originium Core Housing | 源石核心外壳 |
| `raw_originium_ore` | Raw Originium Ore | 粗制源石矿 |
| `deepslate_raw_originium_ore` | Deepslate Raw Originium Ore | 深板岩粗制源石矿 |
| `originium_matrix` | Originium Matrix | 源石晶岩 |
| `originium_crystal_bed` | Originium Crystal Bed | 源石培晶床 |
| `budding_originium` | Budding Originium | 源石母岩 |
| `small_originium_bud` | Small Originium Bud | 小型源石晶芽 |
| `medium_originium_bud` | Medium Originium Bud | 中型源石晶芽 |
| `large_originium_bud` | Large Originium Bud | 大型源石晶芽 |
| `originium_contaminated_grass_block` | Originium-Contaminated Grass Block | 受源石污染的草方块 |
| `originium_crystal_cluster` | Originium Crystal Cluster | 源石结晶簇 |

### Reading the machines

![Dust meter in the middle, flanked by Create’s stress and speed gauges](docs/images/dust-meter.png)

Compare the two [sieves and the nozzle](docs/images/machines.png) on their machines. The alloy sieve has a finer weave and brass rails. The copper frame on the nozzle leaves the moving fan visible through the mesh.

The dust meter divides the scale into five risk bands. Its hand moves within each band.
Count the lit windows to read risk without relying on colour. Look through
Engineer's Goggles or a Respirator for the exact reading. Sneak to see your
own exposure reduction. Comparators still use the measured amount.

| Front panel | What to check |
|---|---|
| Amber bar | Idle or near equilibrium. Check fuel, tanks and stored instability through Engineer's Goggles. |
| Cyan crystal with a bright centre | Generating with positive stability. Keep the cooler fed and the tanks supplied. |
| Red exclamation mark | Unstable burn, high instability during a burn, or shutdown. Check coolant and cooling before refuelling. |

The filter shaft turns inside a recessed bearing and connects at both ends. The thin sieves sit flush against their support. Mount the hollow nozzle on the
airflow face of an Encased Fan. The indicator shapes stay visible with particles off.

### Remote readings with Create Display Links

| Stable rotation | Cooling lost mid-burn |
|---|---|
| [![32 RPM, 44 seconds and no alarm](docs/images/reactor-display.png)](docs/images/reactor-display.png) | [![Stopped shaft, 38 seconds left and an active alarm](docs/images/reactor-display-alarm.png)](docs/images/reactor-display-alarm.png) |

Right-click a sign, a row of Nixie Tubes or a powered Display Board with a Display Link. Place the link on the machine, choose a reading and add an optional label. Keep the connecting rod clear. Use a separate link for each reading.

| Link placement | Reading |
|---|---|
| Power Core | Signed output RPM, total fuel including the current charge, spare fuel, seconds left on that charge, or alarm (1 for a red warning or shutdown, 0 otherwise) |
| Originium Condenser | Spare fuel in the core attached to the same tank group |
| Snow Golem Cooler | Seconds left on the active tier. Supercooling pauses ordinary cooling. |
| Dust Meter | Dust in the measured chunk |
| Dust Filter or a sieve mounted on a Basin | Remaining uses, down to 0 with an empty filter |

This panel uses three links and three rows of four Nixie Tubes. The labels are **RPM**, **BURN** and **ALARM**. A stopped shaft can still have a hot charge. Check the remaining burn time before disconnecting the coolers. Readings refresh every 20 game ticks while both ends are loaded and the link is unpowered. A disconnected display can retain the last value.

### Keeping a fuel reserve

Run `/coi blueprint dispatch` to build a factory that can supply a second reactor. Use the same [startup supplies and water sources](#self-powered-originium-factory) as the standard factory. The new design needs 615 parts, two gunpowder and a 22 × 14 × 18 space. At 32 RPM the plant uses 4,096 of the available 8,192 SU before external loads. The 608-part `factory` design is still available.

[Download the surplus factory](src/main/resources/data/create_originium_industry/structure/example/originium_dispatch.nbt?raw=1) · [中文开机、外接物流和改造指南](docs/DISPATCH.zh-CN.md)

| Startup | Ready to share |
|---|---|
| [![15 spare charges and a lit torch](docs/images/dispatch-locked.png)](docs/images/dispatch-locked.png) | [![24 spare charges and the export funnel unlocked](docs/images/dispatch-open.png)](docs/images/dispatch-open.png) |

- **Read SPARE.** The middle row counts fresh charges in the core. With 16 fuel inside and one burning, it reads 15. A partly burned item stays out of the count if the shaft or cooling fails. The [link on the roof Condenser](docs/images/dispatch-link.png) leaves the side of the core free for a Threshold Switch.
- **Watch the two funnels.** At first, the lit torch locks the export funnel. Every batch returns through the starter hopper. At 24 spares the torch goes out. The arm alternates between the hopper and the export barrel. At 16 spares the torch lights again. Between these values the switch keeps its previous state.
- **Collect from the barrel** beside the starter hopper. Its east face is free. A full barrel still lets the arm refuel the reactor in normal round-robin mode. Leave the separate low-ice lockout connected. Keep power and conveyors away from the connecting rod.

### A second workshop on intermittent deliveries

Run `/coi blueprint station` to export a **7 × 6 × 7** power station. Hold Shift over a Power Core for the shortcut. The [63-part schematic](src/main/resources/data/create_originium_industry/structure/example/originium_station.nbt?raw=1) uses one gunpowder. The press, Depot and room in the picture are examples of how to use it.

Hold **W** over a Mechanical Press and choose **Restarting a workshop between deliveries**. Follow the water and ice supplies, then watch what the two Threshold Switches do when the workshop runs out of fuel. [See the workshop during a restart](docs/images/station-lesson.png).

[![An independent workshop press powered by the station](docs/images/station.png)](docs/images/station.png)

1. Face the square [spring](docs/images/station-spring.png) from the glass side with the pump at the back left. Pour water into the back right and front left corners. The water must renew. Fill the tank bank with three buckets of Originium Coolant. Leave the lever off.
2. Put one Blue Ice into the [hopper under the lit torch](docs/images/station-ice.png) next to the Snow Golem Cooler. It waits there until the first delivery.
3. Send one Purest Originium to the [upper hopper above the Brass Casing](docs/images/station-feed.png). Attach a load to the 32 RPM shaft at the same end of the station. With default settings the two pumps and the 256 RPM mixer use 1,664 of 8,192 SU. That leaves 6,528 SU for the workshop.
4. The last burning charge locks the ice hopper. The next delivery unlocks it, so the little reactor can start even after the cooler has gone completely cold. If the spring dries up, restore water and replace the missing ice before restarting.

A regular cooler holds up to ten minutes of cold. On Create 6.0.4 the mixer can finish a pending batch after the shaft stops, so the next start can take two ice blocks. Allow one fresh charge per minute for continuous operation. Expect pauses when relying on surplus from a single factory. Power the delivery belt from the main plant so it keeps moving between charges. [中文开机指南、接口坐标和材料表](docs/STATION.zh-CN.md)

### Both plants on one schematic

Run `/coi blueprint twin` or hold Shift over an Originium Crystal Bed to see the command. The [33 × 14 × 18 schematic](src/main/resources/data/create_originium_industry/structure/example/originium_twin.nbt?raw=1) includes the dispatch plant, the smaller workshop, a delivery belt, a Mechanical Press and a Depot. Supply 689 parts and two gunpowder. [中文开机指南、改造步骤和材料表](docs/TWIN.zh-CN.md)

[![The main plant sends fuel along a moving belt to a separate workshop](docs/images/twin.png)](docs/TWIN.zh-CN.md)

Prime **each** plant with two water sources, three buckets of Originium Coolant and one Blue Ice. Use the barrel below the main reactor and the hopper underneath the lit torch at the smaller one. Leave both levers off. Place a copper ingot on the Depot and feed **only the main plant** 16 Purest Originium.

- **Watch the first delivery.** Allow about 50 minutes at 20 TPS for the main plant to reach 24 spares and send [fuel across the belt](docs/images/twin-belt.png). To try the workshop sooner, put one extra charge in the export barrel.
- **Collect the [copper sheet](docs/images/twin-press.png).** The main shaft drives the belt even while the smaller shaft is idle. The workshop makes ice for later starts. With the press attached it has about 6,272 SU left at 32 RPM when running. Keep both sites within simulation distance.

#### Queue copper between fuel deliveries

The twin schematic provides the press and Depot. To run a batch unattended, press one sheet by hand for the filter, then add three parts.

1. Place a [barrel two blocks below the Depot](docs/images/press-output.png) and a Smart Chute between them. Set its filter to Copper Sheet and use **Up to** so a single sheet can pass. Keep the chute clear of redstone power.
2. Point a [vanilla hopper into the side of the Depot](docs/images/press-queue.png). Add copper ingots. The first waits on the Depot while the workshop is idle.
3. Each delivery powers the press. If the barrel fills, clear a slot. Waiting sheets will drop into storage and subsequent ingots can be pressed when power returns.

The workshop supplies power. Feed the metal from a separate source. [中文改造图和坐标](docs/TWIN.zh-CN.md#让铜锭排队铜板自动入库)

### Self-powered Originium factory

[![The reactor shaft powers the harvesters, refinery and recovery mixers](docs/images/factory.png)](docs/FACTORY.zh-CN.md)

[Download the factory](src/main/resources/data/create_originium_industry/structure/example/originium_factory.nbt?raw=1) · [中文开机指南、端口与材料清单](docs/FACTORY.zh-CN.md)

Run `/coi blueprint factory` in 1.0.1 or later. At a Schematic Table, select the filename shown in chat. The 22 × 14 × 18 build uses 608 parts and two gunpowder with default Schematicannon settings. If you need your first fuel, start with the [externally driven line](#automated-originium-fuel-line).

**Upgrading from 1.0.0** — Export again. A different file already on disk stays intact, so the new name may be `originium_factory-2.nbt`. If you printed the 608-part download, the design is identical. The 606-part original can be [updated in place](#retrofit-the-original-factory).

1. Put one water source at each end of the three-block trough. Check for a source under the pump. Fill the reactor's 2 × 2 × 3 tank with **three buckets of Originium Coolant**.
2. Put **one blue ice** in the barrel beside the cooler under the tank. Once the ICE gauge lights up, leave the lever off and put **16 Purest Originium** into the hopper above the core.
3. The shaft now powers the entire plant. The first return takes about 13 minutes at 20 TPS. Use the far right shaft to power other equipment. The factory uses about 4,032 of the available 8,192 SU at 32 RPM with default settings.

[Two roof condensers](docs/images/factory-condenser.png) share a 2,400 mB header. Wear Engineer’s Goggles or an Originium Respirator and look at either condenser to [read the shared fluid level](docs/images/condenser-goggles.png). Set each recovery Basin's filter to the desired output before mixing. The plant supplies its own sugar, redstone, lapis, coal blocks, Blaze Cakes and dust sieves. Water from the [three-block trough](docs/images/factory-water.png) feeds two [blue ice mixers](docs/images/factory-ice.png), one for each cooler. A second Mechanical Arm shares the first heated Basin between the harvest and sieve returns.

#### Retrofit the original factory

Hold the next charge with the lever and keep the reactor cool until the shaft stops. Replace the hopper below the fixed Portable Storage Interface with a vertical Chute and a new Depot below it. Move the sieve's Depot down one block and put the old hopper above it, pointing down. Reinstall the return arm with the sieve Depot first and the harvest Depot second as inputs, and the first heated Basin as its only output. Leave the arm in round-robin mode. This prevents harvested dust from taking every free slot while the sieve spills its returns.

Keep the whole build loaded and leave water source conversion enabled. Coolers keep consuming ice during shutdown, so check the gauge before restarting.

### Automated Originium fuel line

[![Rotary crystal harvest, six processing stages and a running reactor](docs/images/fuel-line.png)](docs/FUEL_LINE.zh-CN.md)

[Download the Create schematic](src/main/resources/data/create_originium_industry/structure/example/originium_fuel_line.nbt?raw=1) · [开机步骤、接口坐标与材料清单](docs/FUEL_LINE.zh-CN.md)

Run `/coi blueprint fuel_line` in game to save a local copy, then use a [Schematic Table](docs/images/fuel-table.png) and a blank schematic. Scroll over the filename to select a design and click the check mark. The **21 × 14 × 16** build takes 399 parts and one gunpowder at default Schematicannon settings. Leave the sweep of the arm clear. Its front is the side with the three Nixie rows.

1. Attach a **32 RPM** source with **2,048 SU** available to the front input cog on the left. The rotor runs at half speed. The shaft by the reactor on the right is a separate output.
2. Fill the tall water column with four buckets of water and the reactor with three buckets of Originium Coolant. Feed one blue ice to **each** cooler. Check the reactor's cold timer on the top row.
3. Feed the labelled brass funnels. Start with 32 each of sugar, redstone and lapis, one coal block per ordinary burner (four total), two Blaze Cakes for melting and one Originium Dust Sieve. Keep supplies coming for continuous operation.

A Mechanical Arm batches the catalyst ingredients. One pump sends catalyst to both tank roofs and the culture Basin. Two rows of blades harvest ripe clusters into a moving barrel. The dock unloads into six descending Basins for shards, Originium, melting, filtration, culture and supercooling. A Chute and hopper stock the core. The lever holds the **next** ignition. Keep the current burn cooled.

A Threshold Switch reads the active cooling tier in seconds. A redstone torch under the core prevents another ignition at 64 seconds. Restocking to 128 seconds releases the hold if the lever is off. If you change the burn period, leave several seconds above a full burn at the lower threshold.

### Automated dust recovery

[![Dust meter, hopper-fed filter, barrel, comparator and lamp](docs/images/filter-line.png)](docs/images/filter-line.png)

Drive a Dust Filter from either end of its shaft. Point a hopper of ordinary or alloy sieves into the filter and put a barrel underneath. A comparator reads 15 with a fresh sieve, drops to 1 for the last few uses, and reads 0 when the slot is empty. The hopper fits one replacement when the old sieve breaks.

For automatic replacement, place **Basin → sieve → air → Deployer** in a straight line. Point the Deployer at the Basin and feed it spare sieves of the same grade through a hopper. It fits the next sieve after the old one breaks. The Basin holds any waiting molten Originium until then.

A sieve on the side of a Basin can feed a barrel directly below it. Excess dust drops if the container fills up. When moving a filter, collect both the machine and its insert. The machine keeps the partial batch. A sieve keeps its remaining uses even when moved between a Basin and a filter.

### Snow Golem Cooler

Right-click a snow golem with an empty cage, or craft a cooler with the cage, two snow blocks and a carved pumpkin. Place the cooler directly below a Basin or Fluid Tank. Feed it by hand or through a hopper. Aim the ice at the cage. Ice in the Basin will occupy an ingredient slot.

| Feed | Effect | Time per item | Comparator |
|---|---|---|---|
| Snowball | Cooling | 10 seconds | 7 |
| Ice | Cooling | 1 minute | 7 |
| Packed ice | Cooling | 4 minutes | 7 |
| Blue ice | Supercooling | 5 minutes | 15 |

Cold runs down even when the Basin is idle. Blue ice takes priority and pauses the normal timer. Each timer stores up to 10 minutes. An item that would overfill its timer stays in your hand or hopper. The ice melts away when the charge runs out and the comparator returns to zero. The golem responds when the active tier changes. Listen for snow puffs during cooling and a sharp ice crackle during supercooling. Older reinforced coolers and items convert to the standard cooler with up to 10 minutes in each timer.

Both tiers turn 200 mB of water and 50 mB of catalyst into 250 mB of coolant. Supercooling also crystallizes cultured or purest molten originium. If the supply stops during mixing, the ingredients stay in the Basin.

### Originium Reactor

Use `/coi blueprint reactor` to export the standalone reactor, or open the [reactor schematic](src/main/resources/data/create_originium_industry/structure/example/originium_reactor.nbt?raw=1) with a Create Schematic Table. The [illustrated Chinese guide](docs/REACTOR.zh-CN.md) includes the parts list and a command for test worlds. The assembled example starts empty. Add three buckets of Originium Coolant, feed one blue ice to each of the four coolers and insert one Purest Originium in the core.

| Connected tanks | Core fitted | Power delivered |
| --- | --- | --- |
| [![Connected copper tanks](docs/images/tanks.png)](docs/images/tanks.png) | [![Copper hoops, iron panels and a resting gauge](docs/images/idle-vessel.png)](docs/images/idle-vessel.png) | [![The crank driving a shaft and cogwheel](docs/images/reactor.png)](docs/images/reactor.png) |

1. Connect at least two ordinary Create Fluid Tanks. Leave room below the bottom layer for a Snow Golem Cooler. A group with an active boiler cannot run a reactor.
2. Attach one Originium Power Core to an exposed tank face. Right-click the core with a Shaft. The crank reaches two blocks out, across one block of air. An existing plain shaft works if it runs perpendicular to the rod.
3. Feed the cooler and fill the group with three buckets of Originium Coolant. Use the tanks or a bucket or pipe on the core. Water and hot water also work, with less heat capacity per bucket.
4. Right-click the core with Purest Originium. At the default settings this example drives the shaft at **32 RPM**. Connect machinery to either end of the shaft. Right-click the core with a Wrench to reverse it.
5. Check assembly and stability with Engineer's Goggles or an Originium Respirator. Sneak and right-click empty-handed to take out unused fuel one at a time. The last click quenches the burning charge.

The core fits the entire tank group with a copper-banded iron casing before you add fuel or a shaft. Each clear wall has a stability gauge. A pipe or another fitting takes priority over the dial. Removing the core restores the original tank windows and leaves the stored fluid in place.

The needle hangs down at rest. During a burn it points right toward teal when stable and left toward red when cooling falls short. The crystal window on the core changes from an amber shard to a cyan gem or a [red warning mark](docs/images/reactor-alarm.png). A tripped core stays on red until reset.

With Engineer's Goggles, aim at [any tank in the reactor](docs/images/reactor-wall.png) to see the core's status below the original fluid details. During a burn the countdown covers the current charge. The reserve counts only unused fuel. The same timer appears when you look directly at the core.

Both readouts distinguish a missing cooler from one that needs feeding. An [idle core](docs/images/idle-core.png) shows the fuel count and stored instability. During a burn, the readout shows the stability margin and warns if the [shaft has lost power while the fuel is still hot](docs/images/hot-core.png).

Charging more coolers anywhere under the tank footprint increases the cooling margin. Losing cooling or draining the tank cuts power immediately. The current charge still gives off heat and may cause a dust leak or meltdown. Restore cooling or quench the fuel. Removing the core releases the original shaft. A recovered core carries its small product buffers with it.

#### Fuel and redstone control

A [hopper on the core](docs/images/reactor-hopper.png) or an inward-facing Create funnel can load Purest Originium from a free face of the core. Leave the connecting rod clear. The core holds up to 64 charges, including the one in use. Automated inputs accept one charge at a time. A hopper below the core cannot withdraw fuel.

Power the **core** with redstone to prevent the next ignition. You can stock a cold reactor while the signal is high. An active charge [finishes its burn](docs/images/reactor-stopping.png), so **keep cooling until the shaft stops and the crystal turns amber**. Loss of cooling can also stop the shaft while the core is still hot. Remove the signal to resume. After a meltdown, restore cooling and insert a charge by hand to enable automatic feeding again.

Older freestanding cores stay accessible for recovery. Empty them or collect them with a wrench and refit them to a tank. The casing and core housing still seal adjacent processing machines.

### Fluids

The [seven liquids and their buckets](docs/images/fluids.png) are shown together in the workshop.
Dark flecks mark the raw melt. The filtered melt has a single long drip and the purest melt has two shorter drips. Hot water gives off a wisp of steam on its bucket icon.

| Id | English | 中文 |
|---|---|---|
| `molten_originium` | Molten Originium | 熔融源石 |
| `filtered_molten_originium` | Filtered Molten Originium | 过滤熔融源石 |
| `cultured_originium` | Cultured Originium | 培养源石液 |
| `purest_molten_originium` | Purest Molten Originium | 至纯熔融源石 (accident / late remelt, not the clean output) |
| `originium_catalyst` | Originium Catalyst | **培养液** (id stays `originium_catalyst`) |
| `originium_coolant` | Originium Coolant | 源石冷却液 (reactor C; mix water + 培养液 over a fed cooler) |
| `hot_water` | Hot Water | 热水 (unstable conversion / meltdown heat dump) |

### Processing (Create)

```
raw originium (mine mature clusters on budding rock inside an Overworld geode)
  ├─ milling / crushing → originium shards
  └─ (heated mix 4 shards) → originium
        └─ superheated mix → molten originium
              ├─ mix with iron → originium alloy ingot
              └─ basin sieve mix → filtered molten originium
                    └─ heated mix + 培养液 → cultured originium
                          ├─ mix over a cooler fed blue ice → purest originium
                          └─ superheated mix (accident) → purest molten originium
                                └─ mix over a cooler fed blue ice → purest originium

purest originium (superheated mix) → purest molten originium (late reactor intermediate)

redstone + sugar + lapis + water (heated mix) → originium catalyst (培养液)

originium dust (filter / sieve / spent protection / crystal beds)
  └─ heated mix 4 dust → originium shard (recovery; still emits dust)

4 iron bars + 2 originium alloy ingots + copper casing → empty snow golem cage
empty cage + 2 snow blocks + carved pumpkin → snow golem cooler
andesite casing + originium alloy → originium alloy casing
originium dust sieve + originium alloy → originium alloy sieve
filter canister + alloy casing + alloy ingot → originium sealed canister
4 alloy casings + empty cage → originium core housing
3 core housing + purest originium + shaft → originium power core
water + 培养液 (mix over a fed cooler) → originium coolant
```

### Originium geodes

![Inside a naturally generated Originium Geode](docs/images/geode.png)

In newly explored Overworld terrain, look for a shell of smooth basalt and a pale calcite band around a hollow of dark **Originium Matrix**. The amber fissures mark **Budding Originium**. Leave those blocks in place. Their exposed faces sprout small, medium and large buds, then full clusters. Buds grow in air or source water and regrow after harvest even in clean air.

A pickaxe or Mechanical Harvester recovers one **Raw Originium** from a mature cluster attached to Budding Originium. Feed it into a Millstone or Crushing Wheels for shards. New terrain generates Originium only in geodes. Stone and deepslate ores in previously explored terrain remain mineable. Silk Touch preserves a bud or cluster at its present size. Mining the budding wall destroys it even with Silk Touch. Ordinary matrix blocks can be collected for building. Crystal contact still adds exposure underground.

### Infected mobs

![Five infected hostiles with different mineral growths](docs/images/infected.png)

Look for black crystal spines with amber seams. In the Overworld, an infected variant can appear wherever its host already spawns. They are uncommon in clear air. At **medium risk** or higher the spawn weight triples and a pair can appear. All five recover half a heart every five seconds when wounded, unless they are reacting to a hit.

| Host | Health | What to watch for |
|---|---:|---|
| Zombie | 28 | A mineral plate on the raised arm |
| Skeleton | 26 | Spikes through the ribs and bow arm |
| Creeper | 26 | A crystal vent on its flank |
| Stray | 26 | A jagged crown and slowness arrows |
| Spider | 22 | A ridge across the abdomen |

At **high risk** (4,000 dust by default), each ordinary member of these five species has a **6% chance every ten seconds** to begin crystallizing. At **critical risk** (8,000 dust) the chance rises to **18%**. Watch the dark plates form and the amber spines grow over **12 seconds**. Move the mob into cleaner air or use a filter in time and the growth recedes twice as fast. A fully transformed mob stays infected.

A damaging bite, strike, arrow or blast adds **40 exposure**. A respirator with a sealed canister lowers this to **18**. Killing an infected mob adds **80 airborne dust** at the site and drops **one Originium Shard and one Originium Dust** alongside its usual loot. A creeper that finishes its fuse spreads dust and leaves no loot. Keep a filter handy near a farm.

### Living with Oripathy

![Stage four crystallization on a player's shoulder, temple, limbs and torso](docs/images/oripathy.png)

A short trip through dust raises exposure. Staying above **500 exposure** starts lasting infection. With default settings, standing unprotected in 8,000 dust for **3 minutes 12 seconds** brings a healthy player to the first visible stage. Filters and protective gear buy time. Clean air drains exposure. Infection remains after the dust clears.

Open wounds in high or critical dust add exposure. Once infection has started, a damaging hit can also advance it in clean air. Shields and absorption hearts help. Only lost health counts.

| Infection | Visible changes | Magic damage | Ongoing stage effects |
|---:|---|---:|---|
| 200 | Wrist and hand | +10% | Weakness I |
| 800 | Forearm and shin | +20% | Weakness I, Mining Fatigue I |
| 2,500 | Shoulder and ribs | +30% | Mining Fatigue II, Slowness I, Hunger I |
| 6,000 | Temple, flank and hip | +40% | Hunger II, Haste I, Strength I |

This bonus applies to magic attributed to the player, including splash potions of Harming. Melee hits, ordinary arrows and self-damage receive no magic bonus. Exposure sickness can add further slowness and weakness. By default, death clears exposure and keeps a quarter of the infection. The crystals shrink as stages recede.

### Crystal clusters

Dark seams and amber cracks on exposed **Grass Blocks** mark areas of sustained pollution. Cracks persist after the air clears. Dig for dirt or use Silk Touch to recover ordinary grass. Grass, stone and cave floors no longer grow wild crystals. Existing buds and clusters stay where they are.

By default, the server checks loaded chunks in a 3×3 area around Overworld players every 10 seconds. Each chunk with at least 4,000 dust has a 20% chance of a check at one of four sites. Staining the grass costs no dust. A dry **Crystal Bed** spends 100 dust when a cluster matures. See the [growth settings](docs/REGISTRY.md#crystal-cluster-growth).

### Crystal farming

1. Bring ordinary **Originium Matrix** home from a geode. Apply one to an **Originium Alloy Casing** by hand or with a Deployer. The result is a movable **Originium Crystal Bed**.
2. Lay beds on top of a Create **Fluid Tank** and pump in **Originium Catalyst**. A shared tank feeds every bed on its roof. By default a supplied bed grows one stage every 10 seconds, spending 25 mB only when a cluster matures. A dry bed can still draw from a dusty chunk. Keep the space above each bed dry and clear.
3. Look at a tank-fed bed through Engineer's Goggles to check its supply. A comparator reads **0 → 3 → 7 → 11 → 15**. A **Mechanical Harvester** at bud height leaves immature buds in place and takes one Originium Dust from each ripe cluster.
4. Use a gantry for rows or a Mechanical Bearing for a circular sweep. Put outward-facing blades on both sides of the rotating arm, attach a barrel and dock a pair of Portable Storage Interfaces to unload. Pipe the dust into a heated Basin. Four dust make one shard.

With Create's default collection settings a full carriage leaves ripe clusters on beds for the next pass. Bare harvesters still drop items. The harvester can also collect Raw Originium on any face of Budding Originium. Crystals placed for decoration on ordinary building blocks stay put.

### Handheld tools

Fit a Create Mechanical Saw or Mechanical Drill to a drive made from **2 Originium Alloy Ingots, 1 Purest Originium, 1 Shaft and 1 Cogwheel**. Both tools have 900 durability and take alloy ingots for anvil repairs. **Sneak and use** to switch the tool in your hand. The three motor vents switch from [teal in standard gear](docs/images/tools.png) to [amber in overdrive](docs/images/tools-overdrive.png).

| Tool | Standard | Overdrive | Overdrive cost before enchantments |
|---|---|---|---|
| Flywheel Saw | 7 attack damage | 10 attack damage | 2 durability and 20 dust per melee hit |
| Impact Drill | Diamond-tier pickaxe, speed 8 | Speed 16 on suitable blocks | 2 durability and 10 dust per drilled block |

Watch the moving head to see when a tool is working. The drill bit turns and strikes twice per revolution. The saw blade spins between fixed guards and coasts after the cut. Overdrive keeps the head turning slowly at rest. Drilling scatters chips from the block and successful saw strikes throw sparks. The creative debug wand extends its probe during a scan.

Standard gear produces no exhaust. A nearby sieve or kinetic filter can recover overdrive exhaust at the operator's position. The drill mines one block at a time and keeps the usual Silk Touch and Fortune rules.

### Field weapons

**Tide’s Lament**, a two-handed Aegir greatsword, rewards a patient opening. Watch the guard wind up and three blue tide marks light along the spine as the sword recovers. Swing with all three lit to deal 13 damage to an unwounded hostile mob, before armor or critical hits. A full swing normally deals 9. Finish a hostile mob with a fully recovered blow to gain Resistance I for three seconds. The bonus requires a hostile target. The sword takes one second to recover at base attack speed and lasts 900 uses. Repair it with Originium Alloy Ingots.

Hold the greatsword in your main hand to grip it with both hands. The supporting hand comes free while you eat or raise a shield. The two copper pistons next to the gear compress during each cut.

[Assemble the blade in a 3 × 5 array of Create Mechanical Crafters](docs/images/tidesplitter.png). The pattern uses three alloy ingots, Prismarine Crystals, a Diamond Sword, two Brass Ingots, Purest Originium and Leather. Cover the empty slots or trigger the array with a redstone pulse.

**The First Toll**, an Iberian hand cannon, takes up to six Originium Shards. Hold **Use** (right mouse) to aim. Press **Attack** (left mouse) once per shot. You can fire from the hip, or let the sights settle for 0.3 seconds to tighten the spread. Keep aiming between shots. Releasing Use lowers the weapon safely.

An empty cylinder reloads automatically when shards are available. Press **R** to top up a partial load. You can rebind Reload The First Toll under Controls → Gameplay. The free hand opens the cylinder, ejects spent cases and seats the missing rounds in 1.8 seconds. Only missing rounds cost shards, taken from the offhand first. Switching away cancels the reload and preserves live ammunition.

A bolt deals 8 damage before armor and gains your Oripathy magic bonus. A hostile mob that survives rises for half a second and glows for three. Shots stop at walls and shields. Your allies are safe.

After firing, wait 0.7 seconds before starting the next shot. Each shot in survival costs one durability and releases 12 dust. Spare rounds stay in the cylinder when you put the weapon away. Repair it with Originium Alloy Ingots.

[Assemble the gun in a 5 × 3 array of Create Mechanical Crafters](docs/images/watchlight.png). Use a Sea Lantern, a Precision Mechanism, Purest Originium, two alloy ingots, two Brass Ingots and Dark Oak Planks.

**Law of the Golden Age** is an Iberian rapier that delivers two thrusts per second. A hit deals 5 damage. Let the rose lens on the guard brighten before striking a glowing hostile mob to deal 7. Try following a shot from The First Toll with a thrust while the outline is visible. The point only hits one target, so you can use it near friendly mobs.

[Assemble the rapier in a 3 × 5 array of Create Mechanical Crafters](docs/images/rapier.png). Put Purest Originium above two alloy ingots. Flank a Precision Mechanism with Iron Sheets and fit Leather below it.

**Ember of Homecoming** reveals infected monsters and monsters with crystals growing on their skin. Carry the lantern in either hand. Every two seconds it outlines these targets within ten blocks, even through walls. The effect lingers for up to three seconds after a pulse. The 1.2 development build also reveals Tide Skimmers and Bell Wardens. Other uninfected monsters stay hidden.

Carry the light opposite the rapier to see your next target and strike for the full 7 damage. The lantern stays on its own side with any one-handed weapon, even while aiming or firing. During a hand cannon reload the bail slips over your wrist to free that hand. The lamp returns to your palm when the cylinder locks. A two-handed greatsword stows the lantern.

[Assemble the lantern in a 3 × 4 array of Create Mechanical Crafters](docs/images/lantern.png). Hang a core of Purest Originium and a Sea Lantern below a Chain. Fit Iron Sheets around the core and Pink Stained Glass around the light. Finish the base with an Originium Alloy Ingot.

The [field equipment sounds](docs/REGISTRY.md#field-equipment-sounds) use the **Players** volume slider. Listen for the click at full aim, the cylinder latch, and a brighter ring when the rapier hits a marked enemy. Enable Minecraft subtitles for the same cues in text. [Recording credits and licenses](src/main/resources/COI-SOUND-CREDITS.txt) are also included in the JAR.

### Systems

- Per-chunk originium dust, diffusion, and decay (overworld)
- Overworld [geodes](#originium-geodes) on fresh terrain and [contaminated grass](#crystal-clusters) where dust stays high, including in existing chunks
- Create mill / crush / mix hooks that emit dust via `IOridustProducer` (datapack `coi_dust_emission` JSON; config overrides frozen recipe ids). Heated shard mix and superheated melt emit more than cold milling; `catalyst_mixing` is heated but ships amount 0 (no originium feedstock). No furnace/fan recipes.
- Player exposure, Originium Exposure Sickness, and a 4-stage infection course (weakness → restricted → growth → bargain)
- Protection gear (`originium_respirator` + `originium_filter_canister`) tagged `originium_protection`; wearing a full set halves exposure gain. Spent gear drops `originium_dust`. `originium_sealed_canister` is an alloy chest upgrade with extra durability and a 10% residual-gain bonus.
- Death handling is configurable: singleplayer defaults clear exposure and keep 25% infection (no death spiral)
- Kinetic dust filter implements shared `IDustPurifier` (chunk absorb, nearby emission capture, `originium_dust` byproduct with remainder buffer — no dup/void). Accepts the iron sieve or the alloy sieve upgrade.
- Basin / process sieve (`originium_dust_sieve`) attaches to a Basin, mill, mixer, or crushing controller and captures process emission as byproduct (no GUI, no RPM). Alloy sieve is the same attachment with higher capture/durability.
- Encased Fan nozzle (`originium_dust_nozzle`) redirects chunk dust downwind without voiding it
- Dust meter (`originium_dust_meter`) shows local risk on its dial. Engineer's Goggles show the concentration, risk and protection. A comparator reads the concentration.
- A Snow Golem Cooler supplies the block directly above it. Feed snowballs, ice or packed ice for cooling and blue ice for supercooling.
- The [Originium Reactor](#originium-reactor) uses a Create tank group, a fed cooler, a mounted core and a cross-shaft. Stability follows `S = C × M − H`. At `S >= 0` fluids convert toward coolant. Below zero the reactor warms the fluids and leaks dust. Meltdown shuts it down, releases dust and molten fuel and converts the coolant to hot water without an explosion. Default stress capacity is 256 SU per RPM.
- Originium alloy casing / core housing placed beside a processing machine cut process emission (10% / 20% per face, cap 50%) before filters run. Both retain the `reactor_housing` tag for data packs.
- Nearby chunk dust and local-player exposure/infection sync to clients at low frequency (dirty set / on-demand window — not the full map)
- Hold **W** over an item to open its Ponder lessons. Select a mark on the timeline to replay a step.
- The optional JEI and EMI plugins share the same process diagrams, ingredient descriptions and server data. Neither viewer is bundled.
- Optional Create: Aeronautics / Sable (`compat.WorldSpace`): when `sable` is loaded, plot-grid positions remap to the ship's logical overworld chunk so dust does not travel with the ship. Without Sable the mapping is identity. Neither Sable nor Aeronautics is packaged in this jar.
- Fluid world blocks ship `level=0..15` blockstates, particle models, still/flow textures, and `assets/minecraft/atlases/blocks.json` entries so leaked / piped fluids render.
- Common + client config (`create_originium_industry-common.toml` / `-client.toml`): dust, exposure, infection stages, filter, crystal clusters, protection gear, alloy parts, reactor (heat / cooling / stability / meltdown), dedicated-server spread policy, accessibility, industrial SFX
- `/coi_debug` and the debug wand for inspection
- The [advancement tree](#advancements) covers crystal harvesting, clean production, tools, early symptoms and the full cooler-to-shaft path.
- Industrial SFX (`sounds.json`): filter work, high-dust ambience, reactor steady / alarm. Subtitles in `en_us` / `zh_cn`. Client `enableIndustrialSounds` / `soundDensity` plus `reduceFlicker` / particle knobs.
- Accessibility (CLIENT, defaults preserve current feel): `reduceFlicker` steadies HUD / reactor-alarm pulse; `highContrastIndicators` brightens HUD, dust-meter goggles, and reactor warn lines; `simplifyParticles` / `particleDensity` thin the dust fog; `nonColorAlerts` adds ASCII icons and reuses `high_dust` / `reactor_alarm` subtitles so high dust, exposure, and reactor-unstable are not color-only.

The dust Java API is stable: `OriginiumDustManager`, `IOridustProducer` /
`IDustPurifier`, `PlayerExposure`, and `VisibleDust`. Tick engines and client
caches live in `core.oridust.internal` and are not a compatibility contract.
**Do not rename registry ids** — see [docs/REGISTRY.md](docs/REGISTRY.md).

### Advancements

Open **Advancements** (default **L**) and select the [Originium Industry tab](docs/images/advancements.png). The 1.2 preview has 20 milestones. Four cover finding both coastal regions, visiting the four outposts and exploring all eight landmarks. Three more follow sentry parts from the ruins to the workshop and into combat. You can earn them in any order.

- Collect an intact crystal cluster with Silk Touch. Leave budding rock in place for a second harvest.
- After harvesting Raw Originium, pick up a respirator or either canister. Capture dust with a filter or sieve. Even a partial capture counts.
- Make alloy and pick up a powered drill or saw.
- Obtain a snow golem cooler, crystallize Purest Originium and start a tank reactor. The start milestone fires once the core supplies the external shaft.

Pick up any of the six sentry parts for **What the Tide Brought In**. Hold **W** over the part to browse its Ponder lessons, then take any of the 20 assembled weapons, including the mirror, into your inventory for **Gears of the Tide**. Crew members can share equipment.

[**No One Left Adrift**](docs/images/armada/watch.png) awards 100 XP for three successful defences, in any order. Counter an attack with Riposte, Briar Crown or Nacre, turn an enemy arrow with Leeward, and prevent a lethal hit on another friendly player or your own pet with Safe Harbour. Each defence counts once per player. The challenge works in single player with a tame wolf.

Exposure, infection and meltdown have their own milestones. You can unlock all production goals while staying safe. Existing worlds keep completed advancements.

### In-game tutorials

Hover over an item in your inventory. Hold **Shift** for its role in the
production line, including the [seven filled buckets](docs/images/buckets.png). On the Power Core or
Dust Filter, hold **Ctrl** to see the controls for loading, reading gauges
and removing fuel or a sieve. These hints work with Create alone.

Compare the [supercooled, cooled, idle and empty cages](docs/images/coolers.png) from left to right. Wear Engineer's Goggles or an Originium Respirator to read the tier and remaining time on a cooler. Sneak while looking to [check both timers](docs/images/cooler-queued.png) when some ordinary cooling remains.

| Hold W over | What to look for |
|---|---|
| Raw Originium or a Dust Meter | The mill produces shards and releases airborne dust. Look at the meter through the respirator to read the local risk. |
| Dust Filter, sieve or Dust Nozzle | Feed sieves with a hopper, collect dust in a barrel, check wear, or move dust downwind with a fan. |
| [Purest Originium](docs/images/ponder-purest.png) | Replace the burner below the Basin with a cooler. Feed the cooler blue ice to crystallize cultured fluid or recover molten fuel. |
| [Budding Originium](docs/images/ponder-geode.png), matrix or any bud | Find the amber fissures, watch all four stages of growth and harvest without breaking the wall. |
| Crystal Bed, Contaminated Grass, Crystal Cluster, protective gear or Originium Dust | Recognize contaminated turf and recover dust from beds. Heat and mix four dust into one shard. |
| Crystal Bed, Alloy Casing, Originium Matrix or Mechanical Harvester | Fit a bed, check its comparator and run a gantry across the row. |
| [Crystal Bed or Mechanical Pump](docs/images/ponder-catalyst.png) | Set a Catalyst Bucket filter. Pump the output into a tank under a bed. |
| [Sieve or Deployer](docs/images/ponder-sieve.png) | Leave two spaces between the arm and Basin. Feed replacements from above and catch recovered dust below. |
| [Purest Originium, Power Core or Threshold Switch](docs/images/ponder-fuel.png) | Connect the fuel and ice hoppers and stop ignition when cold runs low. |
| Alloy Ingot, Impact Drill or Flywheel Saw | Switch into overdrive, compare the wear and dust costs, then repair a worn tool at an anvil. |
| [Originium Condenser or Mechanical Pump](docs/images/ponder-recovery.png) | Power a mixer from the core and return Blue Ice to its cooler. |
| [Mechanical Arm, Andesite Funnel or Threshold Switch](docs/images/ponder-dispatch.png) | Watch the arm refuel the reactor, share new batches at 24 spare charges and stop exports at 16. |
| [Mechanical Press](docs/images/station-lesson.png) | Follow one fuel delivery, save Blue Ice and restart the workshop when the next charge arrives. |
| [Power Core](docs/images/ponder-reactor.png) | Fit the core to a Fluid Tank group. Set the cross-shaft, feed a cooler, add three buckets of coolant and start the drive. Try reversing the drive, loading fuel with a hopper and stopping at a fuel boundary with redstone. |

### Reading JEI and EMI pages

Check the uses of a process sieve or cooling chamber for [basin restrictions in JEI](docs/images/jei.png).
When two pieces of equipment alternate in one slot, either one works.
Check the uses of Originium Dust for emissions **before filtration**. Only
actual products appear to the right of the arrow. A percentage marks a
chance result. Hover over the heading to see the full id and notes.
For example, the millstone gives three shards and a 60% chance of a fourth.
See the [millstone example in EMI](docs/images/emi.png).

The power core's uses show fuel duration, the tank and drive assembly and coolant
conversion. EMI treats these pages as references and excludes them from the
recipe tree and craftable menu. With neither viewer installed you can still
hold **W** on supported items to play the Ponder scenes.

## Roadmap

| Phase | Name | Status |
|---|---|---|
| **M0** | Tech cleanup: freeze ids, docs, metadata, config skeleton | Done |
| **M1** | Dust loop, data-driven emission, filters, dust meter and geodes | Shipped. Dust Java API stabilized (`#59`) |
| **M2** | Purest / alloy: filter + 培养液 + supercooling, housing / sieve / sealed canister | Shipped |
| **M3** | Reactor: heat, cooling, instability / meltdown | Shipped with Fluid Tanks, fed coolers, a crank and independent shaft |
| **M4** | Ponder, GameTests, optional compat | Shipped for this pillar: Ponder, JEI and EMI pages, Aeronautics/Sable soft-dep, advancement tree, industrial SFX, dust/reactor perf baseline |
| **1.0.0** | [Self-powered production](#self-powered-originium-factory) | Shipped with a printable factory, two automatic cooling lines, sieve replacement and a spare shaft for other machines |
| **1.0.1** | [Balanced factory intake](docs/releases/1.0.1.md) | The built-in schematic shares the first Basin between harvested and recovered dust |
| **1.1.0** | [Infected mobs](#infected-mobs) | Hunt five variants for shards and dust. Check the [local dust level](#reading-the-machines) before approaching a group. |
| **1.1.0** | [Field weapons](#field-weapons) | Forge an Aegir greatsword or pair an Iberian lantern with a rapier or six-shot hand cannon. |
| **1.1.0** | [Surplus fuel](#keeping-a-fuel-reserve) | Keep a restart reserve and send the surplus to a [second workshop](#a-second-workshop-on-intermittent-deliveries) or [print both together](#both-plants-on-one-schematic) |
| **1.2.0-dev** | [Coastal ruins](docs/COAST.zh-CN.md) | Explore four outposts and eight large landmarks. Recover parts from six types of sentry. |
| **1.2.0-dev** | [Coastal armaments](docs/ARSENAL.zh-CN.md) | Follow either part to the powered crafting wall in Ponder. Build the mirror or one of the 19 weapons with 57 new techniques. |

Version [1.1.0](docs/releases/1.1.0.md) includes 14 Ponder lessons. The two newest show how to share surplus fuel and how to restart a workshop after a gap between deliveries.

## Documentation for contributors

- [Pixel artwork and model sources](scripts/art/README.md) — edit the palette, rerender into an empty folder and verify the results
- [Registry, lang keys, and save compatibility](docs/REGISTRY.md) — frozen ids and the `core/oridust` Java API boundary
- [Dust / reactor performance baseline](docs/PERF.md) — F3+L / Spark / GameTest timing, 100-machine load, 2 ms/tick budget
- Issues: [github.com/zack-zzq/Create-Originium-Industry/issues](https://github.com/zack-zzq/Create-Originium-Industry/issues)

## Inspiration and copyright

This project is **inspired by** Arknights (Hypergryph / Gryphline) and is **not** affiliated with or endorsed by them.

We do **not** distribute:

- Official character art, logos, or UI
- Long passages of official story text
- Official audio, models, or other copyrighted assets

Item names such as Originium are used as original gameplay terms in a Create industrial setting. The MIT license covers this project’s code and original textures. The [sound credits](src/main/resources/COI-SOUND-CREDITS.txt) list public-domain and CC0 recordings. Third-party rights remain with their owners.

If you contribute art or text, keep it original.

## License

[MIT](LICENSE). Authors: Zack Zhu, Mimei.
