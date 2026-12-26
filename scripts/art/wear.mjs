import {
  Tile,
  ink,
  iron as I,
  brass as B,
  copper as C,
  teal as T,
  porcelain as P,
  amber as A,
} from './pixel.mjs'
import { saveJSON, saveModel } from './assets.mjs'
const ns = 'create_originium_industry:item/'
const t = new Tile(32, 32, ink)
// Reusable leather, gunmetal, brass, copper and grille strips.
for (let [k, p] of [T, I, B, C].entries()) {
  let x = k * 8
  for (let [i, c] of [0, 2, 4, 5, 4, 3, 2, 0].entries()) t.rect(x + i, 0, 1, 16, p[c])
  if (k === 0) {
    t.rect(1, 2, 6, 5, I[1]).rect(2, 3, 4, 3, B[5]).rect(2, 3, 4, 1, B[7]).rect(3, 4, 2, 1, I[1])
    t.rect(3, 11, 2, 2, T[2]).dot(3, 11, T[6])
  } else {
    t.rect(x + 1, 0, 6, 1, p[3])
      .rect(x + 1, 1, 6, 1, p[6])
      .rect(x + 1, 14, 6, 1, p[1])
  }
}
t.rect(1, 17, 14, 14, I[3])
  .rect(1, 17, 14, 1, I[6])
  .rect(2, 18, 12, 12, T[1])
  .disk(7.5, 23.5, 6.2, B[2])
  .disk(7.5, 23.5, 5.6, B[5])
  .disk(7.5, 23.5, 4.5, I[1])
  .disk(7.5, 23.5, 3.6, P[6])
  .line(8, 25, 10, 21, A[3])
  .rect(7, 24, 2, 2, I[2])
  .rect(4, 26, 8, 1, B[3])
  .rect(5, 27, 6, 1, B[4])
t.rect(17, 17, 14, 14, I[2]).rect(17, 17, 14, 1, I[5]).rect(18, 19, 12, 10, I[1])
for (let x = 19; x <= 28; x += 3) t.rect(x, 20, 2, 8, I[3]).rect(x, 20, 1, 7, I[5]).rect(x, 20, 1, 2, I[6])
for (let x of [17, 29]) for (let y of [17, 29]) t.rect(x, y, 2, 2, B[4]).dot(x, y, B[7])
t.save('item/equipment_fittings')
const uv = (name, u1, v1, u2, v2) => ({ uv: [u1, v1, u2, v2].map((v) => v / 2), texture: '#' + name })
const fitting = (u, v, U, V) => uv('fittings', u, v, U, V)
const strap = fitting(0, 0, 8, 16),
  steel = fitting(8, 0, 16, 16),
  gold = fitting(16, 0, 24, 16),
  copper = fitting(24, 0, 32, 16)
const gauge = fitting(0, 16, 16, 32),
  grille = fitting(16, 16, 32, 32)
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
    box([0.85, 5.15, -0.25], [15.15, 11.25, 1.3], steel, part(2, 6, 30, 17), steel),
    box([1.05, 5.3, -1.2], [7.85, 11.55, -0.25], copper, part(3, 5, 16, 17)),
    box([8.15, 5.3, -1.2], [14.95, 11.55, -0.25], copper, part(16, 5, 29, 17)),
    box([2, 1, -1.4], [14, 5.8, 1.25], steel, part(6, 17, 26, 26)),
    box([5.4, 0.3, -2.4], [10.6, 6.5, -1.4], steel, part(11, 16, 21, 29)),
    box([0.7, 0.8, -3.35], [6.2, 5.9, -1.4], gold, part(1, 16, 13, 27)),
    box([9.8, 0.8, -3.35], [15.3, 5.9, -1.4], gold, part(19, 16, 31, 27)),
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
    box([4.75, 3.45, 11.55], [11.25, 12.1, 14.85], grille, steel, uv('tank', 6, 5, 26, 28), steel),
    box([6.45, 12.1, 12.25], [9.55, 13.15, 14.15], gold),
    box([4.48, 4.2, 11.5], [11.52, 5.45, 14.98], rot(copper), rot(copper), rot(copper)),
    box([4.48, 10.3, 11.5], [11.52, 11.55, 14.98], rot(copper), rot(copper), rot(copper)),
  )
  save('harness', { textures: { particle: '#tank', fittings: ns + 'equipment_fittings' }, elements: el })
  for (let k of ['filter', 'sealed']) {
    let name = 'originium_' + k + '_canister'
    save(name, { parent: ns + 'worn/harness', textures: { tank: ns + name } })
  }
}
respirator()
harness()
