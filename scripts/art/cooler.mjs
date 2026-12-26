import { pal, Tile } from './pixel.mjs'
import { sprite, workshop, ramp } from './swatches.mjs'
import { block, box, face, iron, copper, brass, alloy, frost, write, path, item } from './workshop.mjs'
import { saveModel } from './assets.mjs'

// A snow mechanic with coal eyes, a carrot nose, a red scarf and goggles resting
// on its forehead. The model uses a single opaque atlas, one pixel per voxel.
sprite([
  'wwwwwvvvwwwwwwwv',
  'wwwwwwvvwwwwwvwv',
  'w0wwww0vwwwwwwvv',
  'w1wwww1vwwvwwwwv',
  'vv1ww1wvvvwwwwvu',
  'vvw11wvvvvvvvuut',
  'www0wwwvww0wwvvv',
  'vwv1wwvvwv1wwvuu',
  'www0wwvvvwwwwvvu',
  'vvv1vvuvvvvvvuuu',
  'GRRRSRRSSHHJDECD',
  'SRSSSSSTTIHGCCBA',
  'feeffeeddkjiueee',
  'guutguutclkjgfff',
  'dtsrdtsrbkjhdeed',
  'aabaaabaajihcddc',
], {
  ...workshop,
  ...ramp('tuvw', '93afc6 b8d1e1 dfebf3 fffefa'),
  ...ramp('HIJ', 'f58c2c c45014 ffbd51'),
  ...ramp('RST', 'bc412f 923023 69251e'),
}).save('block/cooler/snow')
const patch = (a, b, c, d) => face('snow', [a, b, c, d])
const white = patch(8, 0, 16, 6)
const twig = patch(9, 12, 12, 16)
const scarf = patch(0, 10, 8, 12)
const band = patch(9, 13, 12, 15)
const head = [
  box([4, 8.25, 4], [12, 14.25, 12], white, { north: patch(0, 0, 8, 6) }),
  box([3.85, 12.8, 3.85], [12.15, 14.08, 12.15], band),
  // Two raised brass eye cups on the headband.
  ...[4.5, 8.5].map(x => box([x, 12.33, 3.25], [x + 3, 14.34, 4], patch(12, 12, 16, 16),
    { north: patch(0, 12, 4, 16) })),
  box([7, 10.15, 2.6], [9, 11.35, 4], patch(10, 10, 13, 12)),
  box([7.35, 10.27, 1.72], [8.65, 11.23, 2.6], patch(9, 10, 12, 11)),
]
const body = [
  box([4, 3.15, 4], [12, 6, 12], white, { north: patch(0, 8, 8, 10) }),
  box([5, 6, 5], [11, 8.25, 11], white, { north: patch(0, 6, 7, 8) }),
  box([4.4, 7.4, 4.4], [11.6, 8.6, 11.6], scarf),
  box([5, 5.25, 3.79], [6.45, 8.5, 4.5], scarf),
  box([1.8, 6.15, 7.4], [5.3, 7.25, 8.6], twig, {}, { origin: [5, 6.7, 8], axis: 'z', angle: -22.5 }),
  box([10.7, 6.15, 7.4], [14.2, 7.25, 8.6], twig, {}, { origin: [11, 6.7, 8], axis: 'z', angle: 22.5 }),
]
const snow = path('cooler/snow')
for (const [shape, elements] of Object.entries({ head, body }))
  write('cooler/' + shape, {
    parent: 'minecraft:block/block',
    textures: { snow, particle: '#snow' },
    elements,
  })

// A cast iron tray, corner posts and two iron hoops leave the face visible.
const steel = face('cage', [0, 0, 3, 9])
const strap = face('cage', [3, 0, 15, 1])
const hoop = face('cage', [3, 1, 15, 3])
const rivet = face('cage', [4, 4, 6, 6])
const bed = face('cage', [3, 3, 15, 12])
const shell = [
  box([0, 0, 0], [16, 2, 16], 'cage', { up: bed, down: bed }),
  box([1, 2, 1], [15, 3, 15], hoop, { up: bed, down: null }),
]
for (const x of [1, 13]) for (const z of [1, 13]) {
  shell.push(
    box([x, 2, z], [x + 2, 6, z + 2], steel),
    box([x + .5, 6, z + .5], [x + 1.5, 16, z + 1.5], steel),
    box([x, 14, z], [x + 2, 16, z + 2], rivet),
  )
}
for (const y of [5, 14.95]) for (const p of [1.5, 13.5]) {
  shell.push(
    box([2, y, p], [14, y + 1, p + 1], strap),
    box([p, y, 2], [p + 1, y + 1, 14], strap),
  )
}
for (const p of [4, 11]) for (const f of [1.75, 13.75]) {
  shell.push(
    box([p, 3, f], [p + 1, 7.4, f + .5], steel),
    box([f, 3, p], [f + .5, 7.4, p + 1], steel),
  )
}

// The inset trough is dark when empty. An ice collar and growing banks of
// ice on each side make the operating tiers distinguishable without particles.
const blue = pal('173156 234275 2764b7 3583d2 54acf4 74c6fe a6e5ff edffff')
const states = ['idle', 'cooling', 'supercooling']
for (const [n, stage] of states.entries()) {
  const t = new Tile(16, 16, iron[1])
  for (let z = 0; z < 16; z++) {
    const stripe = (z + 1) % 4
    const p = [iron, frost, blue][n]
    const value = [1, 3, 5][n]
    t.rect(z, 0, 1, 16, p[value - (stripe === 0 ? 1 : 0)])
      .rect(z, 0, 1, 1, p[value + 1])
      .rect(z, 2, 1, 1, p[value - 1])
      .rect(z, 3, 1, 1, p[value + (stripe === 0 ? 0 : 1)])
    if (n && stripe === 2) t.rect(z, 1, 1, 2, p[value + 1])
  }
  if (n === 2) t.rect(0, 0, 16, 1, blue[7]).rect(0, 4, 16, 3, blue[4])
  block('cooler/' + stage, t)
}
const channel = face('cold', [0, 0, 12, 4])
const snowCap = face('cold', [0, 0, 8, 1])
const tray = [box([.5, 2.2, .5], [15.5, 3.45, 15.5], channel, { up: 'cold', down: null })]
const rim = []
for (const z of [1, 14]) rim.push(
  box([2, 3.45, z], [14, 4.4, z + 1], channel, { up: snowCap }),
  box([z, 3.45, 2], [z + 1, 4.4, 14], channel, { up: snowCap }),
)
const fins = []
for (const z of [1.36, 13.46]) fins.push(
  box([2.4, 5, z], [13.6, 6.1, z + 1.18], channel, { up: snowCap }),
  box([z, 5, 2.4], [z + 1.18, 6.1, 13.6], channel, { up: snowCap }),
)
for (const x of [2, 12]) for (const z of [2, 12]) {
  fins.push(box([x, 3.5, z], [x + 2, 10.5, z + 2], channel, { up: snowCap },
    { origin: [x + 1, 4, z + 1], axis: 'z', angle: x === 2 ? 22.5 : -22.5 }))
}
const plain = 'originium_cooling_chamber'
const reinforced = 'originium_super_cooling_chamber'
for (const name of [plain, reinforced]) {
  const trim = name === plain ? copper : brass
  const t = new Tile(16, 16, alloy[2])
  for (const [x, shade] of [4, 2, 1].entries()) t.rect(x, 0, 1, 10, iron[shade])
  t.rect(3, 0, 13, 1, iron[1]).rect(3, 1, 13, 1, trim[5]).rect(3, 2, 13, 1, trim[2])
    .rect(3, 3, 13, 11, iron[2]).rect(4, 4, 2, 2, trim[3]).dot(4, 4, trim[6])
    .rect(0, 14, 16, 1, iron[3]).rect(0, 15, 16, 1, iron[1])
  for (const x of [1, 4, 11, 14]) t.dot(x, 14, iron[5])
  t.rect(6, 14, 4, 2, trim[1]).rect(6, 14, 4, 1, trim[4])
  if (name === reinforced) t.rect(0, 14, 16, 1, brass[4]).rect(4, 14, 8, 1, brass[6])
  block(name, t)
  const variants = {}
  for (const [i, state] of states.entries()) {
    const id = i ? name + '_' + state : name
    const elements = [...shell, ...tray, ...(i ? rim : []), ...(i === 2 ? fins : [])]
    const textures = { particle: '#cage', cage: path(name), cold: path('cooler/' + state) }
    // Both housings use the same geometry, including the raised ice in supercooling.
    write(id, name === plain
      ? { parent: 'minecraft:block/block', textures, elements }
      : { parent: path(id.replace(reinforced, plain)), textures: { cage: path(name) } })
    variants['cooling=' + state] = { model: path(id) }
    if (!i) item(name, {
      textures: { ...textures, snow },
      display: { gui: { rotation: [10, 200, 0], translation: [0, 0, 0], scale: [.75, .75, .75] } },
      elements: [...elements, ...head, ...body],
    })
  }
  saveModel('blockstates/' + name, { variants })
}
const empty = 'empty_snow_golem_cage'
write(empty, {
  parent: 'minecraft:block/block',
  textures: { particle: '#cage', cage: path(plain) },
  elements: shell,
})
item(empty)
saveModel('blockstates/' + empty, { variants: { '': { model: path(empty) } } })
