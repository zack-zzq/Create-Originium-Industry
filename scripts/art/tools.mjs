import { sprite, workshop, crystal } from './swatches.mjs'
import { saveModel } from './assets.mjs'
import { held, motion } from './held.mjs'
import { box, face } from './workshop.mjs'

const ns = 'create_originium_industry:'
const path = name => ns + 'item/' + name
const pose = (rotation, translation, scale) => ({ rotation, translation, scale: [scale, scale, scale] })

// The grip runs along the local Y axis. The knuckles meet the leather at y=3,
// the drive and cutting head point away from the player's body.
const display = {
  gui: pose([17, 199, 44], [-.4, -1.15, 0], .83),
  ground: pose([0, 0, 0], [0, 2.75, 0], .4),
  fixed: pose([0, 180, 0], [0, -1.5, 0], .78),
  firstperson_righthand: pose([-28, 155, -17], [0, 3.375, -1.625], .6),
  firstperson_lefthand: pose([-28, -25, 17], [0, 3.375, -1.625], .6),
  thirdperson_righthand: pose([16, 180, 0], [0, 1.94, 1.125], .82),
  thirdperson_lefthand: pose([16, 0, 0], [0, 1.94, 1.125], .82),
}
saveModel('models/item/powered_tool', { parent: 'minecraft:block/block', display })

// Four vertical strips of leather, brass, copper and gunmetal. The lower half
// holds the sharpened metal, fluted bearing, inspection port and bolt faces.
function atlas(name, on) {
  const palette = {
    ...workshop,
    ...(on
      ? { w: crystal.e, x: crystal.f, y: crystal.g, z: crystal.f, v: crystal.b }
      : { w: workshop.p, x: workshop.s, y: workshop.u, z: workshop.r, v: workshop.q }),
  }
  sprite([
    'hklhbeeaBFEC1573',
    'iljhdgfCEGED3674',
    'klihcefbCFDC2573',
    'hkjibdecDFCB1342',
    'hklhceebCEDB2463',
    'jkihbddbBDCB2562',
    'ljihbccaBCCB1342',
    'hjihabbaABBA1221',
    '6689887665341bb1',
    '789998768765bdca',
    '677876545432aced',
    '4556433334231aa1',
    '1111wvwwvvwv1341',
    '1xy1xy1xy1xy4762',
    '1zw1zw1zw1zw3562',
    '11v1vv1vv1vv1221',
  ], palette).save('item/' + name)
}

const swatch = (u, v, w = 4, h = 8) => face('skin', [u, v, u + w, v + h])
const across = part => ({ ...part, rotation: 90 })
const grip = swatch(0, 0), brass = swatch(4, 0), copper = swatch(8, 0), iron = swatch(12, 0)
const ring = across(brass), sleeve = across(copper), gunmetal = across(iron)
const edge = swatch(0, 8, 8, 4), barb = swatch(8, 8, 4, 4)
const nut = swatch(12, 8, 4, 4), pin = swatch(12, 12, 4, 4)
const lens = swatch(0, 12, 4, 4), slots = swatch(4, 12, 8, 4)
const collar = (a, b, r, material, cap = pin) =>
  box([8 - r, a, 8 - r], [8 + r, b, 8 + r], material, { up: cap, down: cap })

function handle() {
  return [
    collar(0, .875, 1.375, gunmetal, nut),
    collar(.875, 5.375, 1.0625, grip),
    collar(1, 1.5, 1.1875, ring),
    collar(5, 5.625, 1.3125, ring),
    // Trigger with enough clearance for the gloved palm.
    box([7.5, 4.125, 6.25], [8.5, 5.5, 6.9375], copper),
  ]
}

const vents = [
  box([5.375, 7.125, 4.625], [10.625, 9.125, 5], gunmetal, { north: slots }),
  box([5.375, 7.125, 11], [10.625, 9.125, 11.375], gunmetal, { south: slots }),
]

function motor() {
  return [
    ...handle(),
    collar(5.625, 6.75, 2.75, gunmetal),
    collar(6.75, 9.5, 3, copper),
    collar(9.5, 10.25, 2.875, ring),
    // Two replaceable bearing caps.
    box([4.625, 7, 6.75], [5, 9.25, 9.25], brass, { west: nut }),
    box([11, 7, 6.75], [11.375, 9.25, 9.25], brass, { east: nut }),
  ]
}

function drill() {
  const body = [
    ...motor(),
    // Side handle behind the chuck.
    box([10.5, 5.625, 7.125], [12.375, 6.75, 8.875], gunmetal),
    box([12.375, 5.125, 7], [16.125, 6.875, 9], across(grip)),
    box([16.125, 5, 6.875], [16.875, 7, 9.125], gunmetal, { east: nut }),
    collar(10.25, 11.375, 2.5, iron, edge),
    collar(11.375, 12.25, 2, gunmetal),
  ]
  // The shaft overlaps the chuck through the whole percussion stroke.
  const rotor = [collar(10.875, 12.25, 1.375, iron)]
  // Alternating square flights reveal the shadowed core even at inventory scale.
  let y = 12.25
  for (const [i, r] of [2.25, 1.875, 1.5, 1.125, .75].entries()) {
    const flight = collar(y, y + .875, r, edge, barb)
    flight.rotation = { origin: [8, y, 8], axis: 'y', angle: i % 2 ? 22.5 : -22.5 }
    if (i === 1) flight.faces.north = copper
    rotor.push(flight, collar(y + .875, y + 1.5, r * .67, iron))
    y += 1.5
  }
  rotor.push(collar(y, y + .875, .375, barb, pin))
  return { body, rotor }
}

function saw() {
  const body = [
    ...motor(),
    // The blade runs between the two halves of the guard.
    box([5.5, 10.25, 5.5], [10.5, 11.75, 7.125], sleeve),
    box([5.5, 10.25, 8.875], [10.5, 11.75, 10.5], sleeve),
    box([6.75, 11.75, 5.8125], [9.25, 14.75, 7.125], iron),
    box([6.75, 11.75, 8.875], [9.25, 14.75, 10.1875], iron),
  ]
  const rotor = []
  const cy = 15
  for (const [a, b, r] of [[-4.75, -3.375, 2.25], [-3.375, -2.25, 3.375],
    [-2.25, 2.25, 4.75], [2.25, 3.375, 3.375], [3.375, 4.75, 2.25]]) {
    rotor.push(box([8 - r, cy + a, 7.375], [8 + r, cy + b, 8.625], iron, { north: edge, south: edge }))
  }
  // The guard hides the bottom of the rotating blade. A brass index on each
  // face makes motion readable even at frame rates close to the tooth rate.
  rotor.push(box([7.5, cy + 2, 7.25], [8.5, cy + 4.25, 8.75], brass))
  for (let i = -8; i < 8; i++) {
    const angle = i * 22.5
    const q = Math.round(angle / 90)
    const side = (q + 4) % 4
    const tip = [
      [[7.3125, cy + 4.25], [8.6875, cy + 6.25]],
      [[1.75, cy - .6875], [3.75, cy + .6875]],
      [[7.3125, cy - 6.25], [8.6875, cy - 4.25]],
      [[12.25, cy - .6875], [14.25, cy + .6875]],
    ][side]
    const tooth = box([...tip[0], 7.5], [...tip[1], 8.5], edge, { north: barb, south: barb })
    tooth.rotation = { origin: [8, cy, 8], axis: 'z', angle: angle - 90 * q }
    rotor.push(tooth)
  }
  body.push(
    box([5.875, 12.875, 5.625], [10.125, 17.125, 7.375], brass, { north: nut }),
    box([5.875, 12.875, 8.625], [10.125, 17.125, 10.375], brass, { south: nut }),
    box([6.75, 13.75, 5.25], [9.25, 16.25, 5.625], iron, { north: pin }),
    box([6.75, 13.75, 10.375], [9.25, 16.25, 10.75], iron, { south: pin }),
  )
  return { body, rotor }
}

function probe() {
  const body = [
    ...handle().slice(0, 4),
    collar(5.625, 11, .8125, iron),
    collar(7, 7.625, 1, sleeve),
    collar(10.5, 11.5, 1.625, ring, nut),
    collar(11.5, 13.5, 2.125, gunmetal, nut),
    box([6.5, 11.875, 5.5], [9.5, 13.125, 5.875], brass, { north: slots }),
    ...[5.875, 9.25].flatMap(x => [
      box([x, 13.5, 7], [x + .875, 17.25, 9], brass),
      box([x - .125, 17.25, 6.875], [x + 1, 18, 9.125], gunmetal),
    ]),
  ]
  const rotor = [
    collar(12.5, 16.875, 1, lens, slots),
    collar(16.875, 17.75, .5625, brass, nut),
  ]
  return { body, rotor }
}

motion('vents', 'originium_impact_drill', vents)
motion('vents_hot', 'originium_impact_drill_overdrive', vents)
for (const [kind, parts] of Object.entries({ impact_drill: drill(), flywheel_saw: saw(), debug_wand: probe() })) {
  const name = 'originium_' + kind
  const powered = kind !== 'debug_wand'
  const active = name + '_overdrive'
  atlas(name, !powered)
  motion(kind + '_body', name, parts.body)
  motion(kind + '_head', name, parts.rotor)
  const model = {
    parent: path('powered_tool'),
    textures: { skin: path(name), particle: '#skin' },
    elements: [...parts.body, ...parts.rotor, ...(powered ? vents : [])],
  }
  if (kind === 'flywheel_saw') model.display = {
    gui: pose([13, 198, 43], [-1.8, -2, 0], .75),
    firstperson_righthand: pose([-34, 129, -15], [0, 3.125, -1.625], .60),
    firstperson_lefthand: pose([-34, 129, -15], [0, 3.125, -1.625], .60),
    thirdperson_righthand: pose([16, 97, 0], [0, 1.94, 1.125], .82),
    thirdperson_lefthand: pose([16, 97, 0], [0, 1.94, 1.125], .82),
  }
  if (kind === 'debug_wand') model.display = { gui: pose([11, 201, 47], [-.8, -.8, 0], .957) }
  const poses = { ...display, ...model.display }
  let overrides
  if (powered) {
    atlas(active, true)
    held(active, { ...model, textures: { skin: path(active), particle: '#skin' } }, poses)
    overrides = [{ predicate: { [ns + 'overdrive']: 1 }, model: path(active) }]
  }
  held(name, model, poses, overrides)
}
