import { sprite } from './swatches.mjs'
import { saveJSON, saveModel } from './assets.mjs'

const ns = 'create_originium_industry:item/'
// Four strips, a pressure gauge, a grille, and two copper breathing valves.
// No face samples transparent parts of an inventory silhouette.
sprite([
  'hkjh4652cfdcCEEC',
  'aedb5873egfdEFGD',
  'ajhb4652dfecDFEC',
  'abbh4652dfdcDEDC',
  'hljh4552deccDEDC',
  'hkjh3452cecbCEDB',
  'hkih2341bcbaBDCB',
  'hjih1221abbaABBA',
  '11deed1123333332',
  '1efggfe134343432',
  'dggggDgd25252522',
  'efggDgfe24242422',
  'efg21gfeDEFEDEFE',
  'deeffeedC2D2C2D2',
  '1ccddcc1C2D2C2D2',
  '11aaaa11BCCBBCCB',
]).save('item/equipment_fittings')
const uv = (name, u1, v1, u2, v2) => ({ uv: [u1, v1, u2, v2], texture: '#' + name })
const fitting = (u, v, U, V) => uv('fittings', u, v, U, V)
const strap = fitting(0, 0, 4, 8)
const steel = fitting(4, 0, 8, 8)
const gold = fitting(8, 0, 12, 8)
const copper = fitting(12, 0, 16, 8)
const gauge = fitting(0, 8, 8, 16)
const grille = fitting(8, 8, 16, 12)
const valve = fitting(8, 12, 12, 16)
const rot = (f) => ({ ...f, rotation: 90 })
function box(from, to, side, north = side, south = side, cap = side) {
  return { from, to, faces: { north, south, west: side, east: side, up: cap, down: cap } }
}
function save(name, model) {
  const path = 'models/item/worn/' + name
  saveModel(path, model)
}
function respirator() {
  let part = (...uvs) => uv('mask', ...uvs)
  let el = [
    // Elastic headband wraps round beneath the hat layer.
    box([0.35, 7.05, 0.9], [1.1, 9.65, 15.25], rot(strap)),
    box([14.9, 7.05, 0.9], [15.65, 9.65, 15.25], rot(strap)),
    box([0.35, 7.05, 15.25], [15.65, 9.65, 15.8], rot(steel), rot(steel), rot(strap)),
    box([0.85, 5.15, -0.25], [15.15, 11.25, 1.3], steel, part(1, 5, 15, 10), steel),
    box([1.05, 5.3, -1.2], [7.85, 11.55, -0.25], gold, part(0, 6, 7, 9)),
    box([8.15, 5.3, -1.2], [14.95, 11.55, -0.25], gold, part(9, 6, 16, 9)),
    box([2, 1, -1.4], [14, 5.8, 1.25], steel, grille),
    box([5.4, 0.3, -2.4], [10.6, 6.5, -1.4], steel, part(7, 10, 9, 14)),
    box([0.7, 0.8, -3.35], [6.2, 5.9, -1.4], copper, valve),
    box([9.8, 0.8, -3.35], [15.3, 5.9, -1.4], copper, valve),
  ]
  save('respirator', {
    textures: { particle: '#mask', mask: ns + 'originium_respirator', fittings: ns + 'equipment_fittings' },
    elements: el,
  })
  saveJSON('models/item/originium_respirator', {
    loader: 'neoforge:separate_transforms',
    gui_light: 'front',
    textures: { particle: ns + 'originium_respirator' },
    base: { parent: 'minecraft:item/generated', textures: { layer0: ns + 'originium_respirator' } },
    perspectives: { head: { parent: ns + 'worn/respirator' } },
  })
}
// The chest gauge hangs from a pair of leather straps.
// The carrier is separate from the cartridge so the same part can be
// drawn full size in the inventory or fitted to the player's back.
function harness() {
  const parts = []
  for (const x of [4.5, 10]) {
    parts.push(
      box([x, 2.5, 5.15], [x + 1.5, 14.4, 5.65], steel, strap),
      box([x, 13.85, 5.65], [x + 1.5, 14.4, 10.85], rot(strap), strap, strap, strap),
      box([x, 2.5, 10.35], [x + 1.5, 13.85, 10.85], steel, strap, strap),
    )
  }
  parts.push(
    box([3.94, 5, 4.95], [12.06, 6.7, 5.18], rot(steel), rot(strap)),
    box([6.25, 5.25, 4.55], [9.75, 8.75, 5.5], steel, gauge),
    box([4.45, 3.5, 10.8], [11.55, 12.6, 11.1], steel, grille, grille),
  )
  return parts
}

function onBack({ from: a, to: b, faces: f }) {
  const mount = (x, y, z) => [
    8 - (x - 8) * .625,
    3.25 + y * .6875,
    11.05 + (12 - z) * .5,
  ].map(n => Math.round(n * 1000) / 1000)
  return {
    from: mount(b[0], a[1], b[2]), to: mount(a[0], b[1], a[2]),
    faces: { north: f.south, south: f.north, west: f.east, east: f.west, up: f.up, down: f.down },
  }
}

function canister(sealed) {
  const name = sealed ? 'originium_sealed_canister' : 'originium_filter_canister'
  // Formed metal shell, pleated media, inspection slit, corner posts and two lid plates.
  const skin = [
    'CDFGGFED' + '13443421',
    'CEFFFEDC' + '14554531',
    'CEFEEDDC' + '14554531',
    'CEEDECCB' + '13443421',
    'BDDDCCBB' + '13553521',
    'BDDCBBBA' + '13443421',
    'BCCBBBAA' + '13443421',
    'ABBBBAAA' + '12222211',
    '12deed21' + '35835853',
    '2dgggfdb' + '45845854',
    'dfggAggd' + '35835853',
    'efggAggd' + '24724742',
    'efg11ffd' + '1cdeedc1',
    'dfggefed' + 'cgffeedb',
    'bcdeedcb' + 'bdeeddcb',
    '11aaaa11' + 'abbccbba',
  ]
  const wrap = sealed
    ? { A: '0', B: '2', C: '3', D: '4', E: '5', F: '7', G: '8' }
    : {}
  sprite(skin.map((row, i) => i < 8 ? row.replace(/[A-G]/g, c => wrap[c] || c) : row)).save('item/' + name)
  const body = uv('tank', 0, 0, 8, 8)
  const pleat = uv('tank', 8, 0, 16, 8)
  const window = uv('tank', 0, 8, 8, 16)
  const post = uv('tank', 8, 8, 12, 12)
  const lid = uv('tank', 8, 12, 16, 16)
  const rim = sealed ? gold : steel
  const band = rot(rim)
  const el = [
    // Stepped footprint instead of a square box, including a real gap under the cap.
    box([4.25, 3, 4], [11.75, 10, 12], body, pleat, grille, body),
    box([3, 3, 5.25], [4.25, 10, 10.75], body),
    box([11.75, 3, 5.25], [13, 10, 10.75], body),
    box([4.5, .625, 4.5], [11.5, 1.5, 11.5], band),
    box([4.5, 11.5, 4.5], [11.5, 12.5, 11.5], body, body, body, lid),
    box([6, 12.5, 6], [10, 13.5, 10], gold, rot(gold), rot(gold), lid),
    box([7.25, 13.5, 7.25], [8.75, 14.375, 8.75], steel),
    box([5.375, 14.375, 7], [10.625, 15.375, 9], rot(copper), rot(copper), rot(copper), valve),
    box([7.375, 15.375, 7.375], [8.625, 15.75, 8.625], steel),
  ]
  for (const y of [1.5, 10]) {
    el.push(
      box([4, y, 3.75], [12, y + 1.5, 12.25], band),
      box([2.75, y, 5], [4, y + 1.5, 11], band),
      box([12, y, 5], [13.25, y + 1.5, 11], band),
    )
  }
  // A knurled threaded outlet and a short copper riser on the outside.
  el.push(
    box([2, 4.25, 6.5], [3, 7.25, 9.5], rot(gold), rot(gold), rot(gold), lid),
    box([1.5, 5.25, 7], [2.875, 11.75, 9], copper),
    box([1.5, 11.75, 7], [4, 12.875, 9], rot(copper)),
    box([4, 11.5, 6.5], [5.5, 13, 9.5], gold),
    box([1.25, 8.25, 6.75], [3.25, 9.25, 9.25], band),
  )
  if (sealed) {
    for (const x of [4.125, 10.625]) {
      el.push(box([x, 3, 3.5], [x + 1.25, 10, 4.25], post))
    }
    el.push(
      box([5.375, 3, 3.75], [10.625, 10, 4], rot(steel), grille),
      box([5.25, 4.25, 3.25], [10.75, 9.75, 3.75], gold, window),
      box([6, 9.75, 3.25], [10, 10.625, 3.75], rot(gold)),
      box([7.25, 3, 3], [8.75, 4.625, 3.5], rot(copper), valve),
      box([13, 5, 6], [14, 9, 10], gold),
      box([14, 5.375, 6.375], [14.625, 8.625, 9.625], grille),
    )
  } else {
    el.push(
      box([5.75, 5.25, 3.5], [10.25, 9.75, 4], copper, gauge),
      box([13, 4, 5.375], [13.375, 9, 10.625], grille),
    )
  }
  const textures = { particle: '#tank', tank: ns + name, fittings: ns + 'equipment_fittings' }
  const pose = (rotation, translation, scale) => ({ rotation, translation, scale: [scale, scale, scale] })
  saveModel('models/item/' + name, {
    parent: 'minecraft:block/block', textures, elements: el,
    display: {
      gui: pose([24, 146, 0], [0, .62, 0], .87),
      ground: pose([0, 0, 0], [0, 3, 0], .42),
      fixed: pose([0, 180, 0], [0, 0, 0], .85),
      firstperson_righthand: pose([5, 150, 0], [1.5, 1, -.5], .53),
      firstperson_lefthand: pose([5, 210, 0], [1.5, 1, -.5], .53),
      thirdperson_righthand: pose([70, 155, 5], [0, 3, 1], .48),
      thirdperson_lefthand: pose([70, 205, 5], [0, 3, 1], .48),
    },
  })
  save(name, { textures, elements: [...harness(), ...el.map(onBack)] })
}

respirator()
canister(false)
canister(true)
