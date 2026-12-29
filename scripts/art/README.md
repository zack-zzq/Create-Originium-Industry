# Originium artwork

This directory contains the source for every PNG under
`assets/create_originium_industry/textures`, the animation metadata, and the
models and blockstates generated alongside them. Minecraft and Gradle use the
checked-in files directly. Editing art requires Node.js 22.2 or newer with
`node:zlib`. There are no npm dependencies.

## Preview a change

Run these commands at the project root. Pick an empty output directory.

```sh
node scripts/art/build.mjs --check
node scripts/art/build.mjs build/art-preview
```

The first command compares rendered files with the game resources without
writing anything. It lists missing or changed files and exits with a failure
status on differences. Text checks tolerate CRLF. If a PNG was re-encoded, the project JDK (Java 21 on
`PATH`) compares dimensions and decoded pixels so lossless image optimization
works. CI uses Node 24 on Linux.

The second command renders into a new or empty directory. The output has
the same paths as `src/main/resources/assets/create_originium_industry/`.
It contains only generated files. Keep the hand-authored transforms, references
and blockstates in the game resources. Copy just the changed files back, run
`--check` again, and include both the source and its output in the PR.

## Where to edit

| File | Artwork |
|---|---|
| `coast.mjs` | Aegir pressure tiles, hull ribs, current inlays and air grates. Iberian saltstone, sun carvings, rose windows and redstone signal lamps |
| `heraldry.mjs` | Coastal motifs with separate masks for banners and shields, plus the rolled pattern items |
| `sentinels.mjs` | Articulated skins and emissive masks for the six coastal sentinels |
| `pixel.mjs` | Seeded noise and pixel drawing primitives |
| `swatches.mjs` | The shared ore, metals, leather and glass palette and 16-pixel sprite grid |
| `workshop.mjs` | Shared casing materials, board grain and cuboid helpers |
| `machines.mjs` | Casings, vents, sampling tubes and sieves |
| `meter.mjs` | Dust dial, stepped bezel, five lamp states and pivoted needle |
| `cooler.mjs` | Snow golem head and body, empty cage, cooler item and three ice levels |
| `reactor.mjs` | Saddle, piston gland, crystal indicators, stability gauge, connecting rod and crank weights |
| `vessel.mjs` | Side and cap texture sheets. Each 64×64 sheet contains sixteen 16×16 connected panels |
| `models.mjs` | Machine and attachment templates, orientation and state variants |
| `materials.mjs` | Two sets of ore veins, processed materials, respirator and sickness indicator |
| `wear.mjs` | Worn respirator, shared fittings, 3D canisters and matching chest harnesses |
| `infection.mjs` | Fractured shale, amber fissures and mineral spikes worn by the five infected mobs |
| `crystal.mjs` | Geode lining, amber budding fissures and four sizes of solid, tilted crystal spires |
| `condenser.mjs` | Copper cooling fins, glass inspection tubes and tank outlet |
| `bed.mjs` | Vented crystal bed, brass clamps and inlaid matrix |
| `grass.mjs` | Biome-tinted turf, soil and branching mineral veins on contaminated grass |
| `tools.mjs` | 3D survey wand, stepped percussion bit and toothed flywheel, shared hand poses and overdrive variants |
| `held.mjs` | Complete inventory models and animated parts with matching first and third person grips |
| `armoury.mjs` | Shared tool metals, tinted sight glasses and composite models with moving cuboid parts |
| `rigging.mjs` | Grip-space part helpers, workshop rivets, toothed wheels, open rims and palette overrides |
| `abyss.mjs` | Split hook, sounding cage, squid brush, sextant and blue crystal hand bow |
| `tribunal.mjs` | Injector sabre, quicksilver glove, cane sword, sickle, hourglass, censer, scout optics and two opening umbrellas |
| `ordnance.mjs` | Bipod rifle, fan shield, transverse dart bow and pulse comb with independent cartridge carriers |
| `tidesplitter.mjs` | Blue steel greatsword, winding gear, twin copper pistons and three tide marks |
| `watchlight.mjs` | Steel jacket, yoke, six-shot cylinder, moving hammer, cartridges and bolt |
| `rapier.mjs` | A needle point, long hinged knuckle bow, short counterguard and rose bearing |
| `lantern.mjs` | Pivoted carrying handle, wrought cage, glowing rose glass and flickering wick |
| `whalefall.mjs` | Double-ended stock, separate flukes, geared drum, pressure piston and paired glass indicators |
| `daybreak.mjs` | Brass lighthouse optics, linked shutters, revolving iris, rack carriage and amber wick |
| `liquids.mjs` | Seven 32-texel liquid overlays on the vanilla bucket, seven world fluids and pipe-only reactor condensate |
| `assets.mjs` | Shared PNG and model writers, duplicate path checks |

## Visual checks

Draw at one texel per Minecraft pixel. Compare new materials at inventory scale
with common items such as raw iron, gunpowder, an ingot and a bucket. Use
broad light and shadow planes, a few highlights and an outline in the darkest
local colour. Ore pockets follow the stone, with a dark upper lip and a light
lower edge. Save copper for pipework and brass for straps and moving parts.

The panel index is a sum of four edge flags in face UV space. Left adds 1, right adds 2, top adds 4 and bottom adds 8. Check the corners, top and underside of a single column and both wider banks. A [bare tank](../../docs/images/tanks.png) should regain its windows when the core comes off.

Still fluids are 16 pixels wide. Each flowing frame repeats the same 16-pixel
period in both directions to cover a 32-pixel square. Check for seams between
flowing and still faces in a channel.

For moving materials, check the loop boundary and both flow directions.
The purest crystal sheet has 20 frames. Each liquid has 16 still frames and
16 flowing frames. Verify the result in `./gradlew runClient` after a resource
reload with F3 + T. The [coolers](../../docs/images/coolers.png), [workshop](../../docs/images/workshop.png),
[reactor](../../docs/images/reactor.png), [material chart](../../docs/images/materials.png) and
[attachments](../../docs/images/machines.png) give examples at in-game scale.

## Weapon and tool acceptance checks

Make the model, animation, particles and sound together. Each new weapon or
tool needs an audible action that belongs to its moving parts. Keep a resting
item quiet. Listen for the first short tap, sustained work and deceleration.
If it can overload, make the clutch and the change in cadence audible.

1. Check the inventory silhouette and the grip in first and third person,
   with both handedness settings and both skin widths. Pair each one-handed
   weapon with the lantern. Keep the hands apart during idle, aim and attack.
   Verify any second-hand contact during a reload and the return to the grip.
2. Play the action at normal speed, then inspect contact frames. Test a miss,
   a hit, a canceled use and a tool or weapon swap. Check particles and
   moving parts against the actual game event. Replacing a stack to sync
   durability must preserve the animation and sound clocks.
3. Check first use, rapid repeats, reduced effects, mute, and an observer in
   multiplayer. One client should hear one copy of each event. Check English
   and Chinese subtitles and make sure a canceled action stays canceled.
4. Include a short in-game recording with sound when changing the timing.

### Recorded effects

The [equipment mixer](../equipment_sounds.py) uses Python 3, NumPy, SciPy
and FFmpeg with libvorbis. Gradle uses the committed Ogg files directly.
The [credits](../../src/main/resources/COI-SOUND-CREDITS.txt) also ship in
the mod. The [take list](../foley_sources.json) identifies the original
recordings, licenses, page URLs, file names and SHA-256 hashes.

* Run `python3 scripts/equipment_sounds.py --check` offline to decode all
  74 takes and verify levels, timing, channel layout, event lists and credits.
* To remix, download the individual audio files and archives from the listed
  pages and unpack them in a separate directory. Keep only sound effects in
  that directory. Matching uses the original bytes, so the directory layout
  does not matter. Run `python3 scripts/equipment_sounds.py --recordings DIR`.
  Add `--check` to compare a fresh mix with the shipped waveforms without
  changing anything. Raw libraries stay outside the project.

Place each cut in milliseconds and trim the recording before balancing
its level. Check the cadence with the actual contact timings in the game.
For the saw and drill, listen through several consecutive strokes. Keep a
little motor sound across the join. A thrust into air, steel hitting a
marked target, and steel hitting an ordinary target should be distinguishable
with the screen hidden.
