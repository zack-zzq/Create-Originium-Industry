// A stamped scale under glass. The five equal arcs correspond to DustLevel.deflection.
// Coordinates match the north face in block units. The pivot is at (8,6).
import { pal, Tile } from './pixel.mjs'
import { alloy, iron, brass, casing, block, path, box, face, write, item, horizontal } from './workshop.mjs'

const name = 'originium_dust_meter'
const bands = ['safe', 'low', 'medium', 'high', 'critical']
const paper = pal('503d31 847052 b49a74 cdb693 e2cd9f f4e0b6 fceec8 fff6d7')
const ink = pal('2e2523 524135 815e41')
const bandsDark = pal('247062 699542 c88926 c95321 9c2220')
const bandsLight = pal('53b799 a9c451 f5bc37 f27f26 e23f27')
const red = pal('361617 6e1418 b12820 e84327 ff8651')
const scale = new Tile(32).map((x, y) => {
  const dx = x + .5 - 16, dy = 20 - y - .5
  const r = Math.hypot(dx, dy)
  const a = Math.atan2(dx, dy) * 180 / Math.PI
  const wall = Math.min(dx + 13, 13 - dx, 15 - dy, 5 + dy, 23 - Math.abs(dx) - dy)
  if (wall < 0) return brass[1]
  if (wall < 1) return ink[0]
  if (wall < 2) return paper[2]
  const sector = Math.max(0, Math.min(4, Math.floor((a + 72) / 28.8)))
  if (Math.abs(a) < 74 && r >= 9 && r < 12.2) {
    if (r >= 11.6) return paper[2]
    return (r > 10.2 ? bandsLight : bandsDark)[sector]
  }
  if (wall < 3 || r < 3.6) return paper[4]
  if (wall < 4 || r < 5) return paper[5]
  return paper[6]
})
// Unequal-length graduations are still readable in monochrome.
for (const other of [false, true]) {
  // Mirror by hand to keep the strokes of a 32-pixel scale even on the centre seam.
  const mark = (x, y, color = ink[0]) => scale.dot(other ? 31 - x : x, y, color)
  mark(5, 16)
  mark(6, 17)
  mark(7, 17)
  mark(8, 17)
  mark(9, 15, ink[1])
  mark(8, 11)
  mark(9, 12)
  mark(10, 13)
  mark(11, 14)
  mark(12, 12, ink[1])
  mark(13, 8)
  mark(13, 9)
  mark(13, 10)
  mark(14, 11)
  mark(14, 12)
  mark(15, 11, ink[2])
}
scale.rect(6, 21, 5, 1, paper[3]).rect(21, 21, 5, 1, paper[3])
  .rect(7, 20, 3, 1, paper[7]).rect(22, 20, 3, 1, paper[7])
block('meter/scale', scale)

// Only the five small windows change between states. The arc and pointer
// use a single texture each and never get replaced at risk boundaries.
for (const [i, band] of bands.entries()) {
  const t = casing(iron)
  t.rect(1, 1, 14, 14, brass[1]).rect(2, 1, 12, 1, brass[6])
    .rect(1, 2, 1, 11, brass[4]).rect(14, 2, 1, 11, brass[3])
    .rect(2, 2, 12, 1, brass[4]).rect(2, 12, 12, 1, brass[3])
    .rect(2, 13, 12, 2, alloy[0]).rect(3, 14, 10, 1, iron[1])
    .rect(3, 1, 3, 1, brass[7]).rect(11, 1, 1, 1, brass[7])
  for (const x of [1, 13]) for (const y of [1, 13]) {
    t.rect(x, y, 2, 2, brass[2]).rect(x, y, 2, 1, brass[5])
      .dot(x, y, brass[7]).dot(x, y + 1, brass[3])
  }
  for (let j = 0; j < 5; j++) {
    t.dot(3 + j * 2, 13, j <= i ? bandsLight[j] : iron[3])
      .dot(3 + j * 2, 14, j <= i ? bandsDark[j] : iron[1])
  }
  block(i ? name + '_' + band : name, t)
}

// A separate strip atlas for the machined edges, bolt heads and counterweight.
const stock = new Tile(16, 16, iron[0])
for (const [j, ramp] of [brass, iron, alloy, red].entries()) {
  ramp.forEach((color, i) => stock.rect(i * 2, j * 4, 2, 4, color))
}
block('meter/stock', stock)
const metal = (j, i) => face('stock', [2 * i, 4 * j, 2 * i + 2, 4 * j + 4])
const gold = i => metal(0, i)
const steel = i => metal(1, i)
const enamel = i => metal(3, i)
const casingParts = [
  box([1, 0, 3], [15, 16, 16], 'side', { north: 'front', south: 'panel', up: 'panel', down: 'panel' }),
  box([0, 0, 1.5], [16, 16, 3], 'panel', { north: 'front', south: null }),
  // The dial is one layer behind the cast lip. Its upper corners are clipped.
  box([1.5, 3.5, 1.25], [14.5, 13.5, 1.5], gold(1), { north: 'scale', south: null }),
]
for (const x of [0, 15]) {
  for (const y of [0, 14])
    casingParts.push(box([x, y, 3], [x + 1, y + 2, 16], 'panel'))
  casingParts.push(box([x, 2, 5], [x + 1, 14, 11], 'side'))
}
function casting(x, y, w, h, z = .125) {
  casingParts.push(box([x, y, z], [x + w, y + h, 1.25], gold(2),
    { up: gold(5), down: gold(1), north: 'front', south: null }))
}
casting(2, 13.5, 12, 1.5)
casting(2, 3, 12, .75)
casting(1, 3, 1, 10.5)
casting(14, 3, 1, 10.5)
for (const x of [1, 13]) {
  casting(x, 13, 2, 1, 0)
  casting(x, 1, 2, 2, 0)
  casting(x === 1 ? 2 : 13.5, 12, .5, 1)
}
for (const x of [1.375, 13.375]) for (const y of [1.5, 13.375]) {
  casingParts.push(box([x, y, -.1875], [x + 1, y + 1, .125], steel(1), {
    north: steel(5), up: steel(7), south: null,
  }))
}
// A raised dark bar protects the five sight windows.
casingParts.push(
  box([3, .625, .625], [13, 3, 1.5], steel(1), { north: steel(0), up: steel(4), south: null }),
  box([3, .625, .25], [13, 1, .625], gold(2), { up: gold(4), south: null }),
)
for (let i = 0; i < 5; i++) {
  const x = 3.375 + i * 2
  casingParts.push(box([x, 1.25, .375], [x + 1.25, 2.625, .625], steel(1), {
    north: face('front', [3 + (4 - i) * 2, 13, 4 + (4 - i) * 2, 15]), south: null,
  }))
}
// Axle and slotted brass nut remain stationary above the moving hand.
casingParts.push(
  box([7, 5, .1875], [9, 7, .4375], steel(0), { up: steel(3), north: steel(1) }),
  box([7.3125, 5.3125, 0], [8.6875, 6.6875, .1875], gold(2), { north: gold(5), up: gold(7) }),
  box([7.5, 5.875, -.03125], [8.5, 6.125, 0], gold(0)),
)
const hand = [
  box([7.625, 5.625, .5], [8.375, 9.25, .9375], enamel(0), { north: enamel(2) }),
  box([7.75, 9.25, .5], [8.25, 11.125, .9375], enamel(0), { north: enamel(3) }),
  box([7.75, 11.125, .5], [8.25, 11.5, .9375], gold(1), { north: gold(7) }),
  box([7.8125, 11.5, .5], [8.1875, 12, .9375], enamel(0)),
  box([7.4375, 4.1875, .5], [8.5625, 5.625, .9375], steel(0), { north: steel(2) }),
]
const parent = 'minecraft:block/block'
write(name, {
  parent,
  textures: {
    front: path(name), scale: path('meter/scale'), stock: path('meter/stock'),
    side: path('meter_pipes'), panel: path('enamel_panel'), particle: '#panel',
  },
  elements: casingParts,
})
write('meter/needle', { parent, textures: { stock: path('meter/stock'), particle: '#stock' }, elements: hand })
for (const band of bands.slice(1)) {
  const id = name + '_' + band
  write(id, { parent: path(name), textures: { front: path(id) } })
}
horizontal(name, 'risk', bands)
item(name, { elements: [
  ...casingParts,
  ...hand.map(part => ({ ...part, rotation: { origin: [8, 6, 0], axis: 'z', angle: -45 } })),
] })
