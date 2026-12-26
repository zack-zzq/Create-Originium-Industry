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
function harness() {
  let el = []
  for (let x of [4.5, 10]) {
    el.push(
      box([x, 2.5, 5.15], [x + 1.5, 14.4, 5.65], steel, strap),
      box([x, 13.85, 5.65], [x + 1.5, 14.4, 10.85], rot(strap), strap, strap, strap),
      box([x, 2.5, 10.35], [x + 1.5, 13.85, 10.85], steel, strap, strap),
    )
  }
  el.push(
    box([3.94, 5, 4.95], [12.06, 6.7, 5.18], rot(steel), rot(strap)),
    box([6.25, 5.25, 4.55], [9.75, 8.75, 5.5], steel, gauge),
    box([4.45, 3.5, 10.8], [11.55, 12.6, 11.55], steel, grille, grille),
    box([4.75, 3.45, 11.55], [11.25, 12.1, 14.85], grille, steel, uv('tank', 3, 5, 10, 13), steel),
    box([6.45, 12.1, 12.25], [9.55, 13.15, 14.15], gold),
    box([4.48, 4.2, 11.5], [11.52, 5.45, 14.98], rot(gold), rot(gold), rot(gold)),
    box([4.48, 10.3, 11.5], [11.52, 11.55, 14.98], rot(gold), rot(gold), rot(gold)),
  )
  save('harness', { textures: { particle: '#tank', fittings: ns + 'equipment_fittings' }, elements: el })
  for (let k of ['filter', 'sealed']) {
    let name = 'originium_' + k + '_canister'
    save(name, { parent: ns + 'worn/harness', textures: { tank: ns + name } })
  }
}
respirator()
harness()
