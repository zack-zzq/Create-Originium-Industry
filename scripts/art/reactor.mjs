import { Tile, pal } from './pixel.mjs'
import { saveModel } from './assets.mjs'
import { block, box, face, write, path, item, iron, alloy, brass, copper, frost } from './workshop.mjs'

// Shared hardware atlas. Four forged strips, a locknut and a copper saddle.
const metal = new Tile(16, 16, alloy[1])
for (const [row, ramp] of [iron, brass, copper, alloy].entries()) {
  const y = 4 * row
  for (let x = 0; x < 16; x++) {
    const mark = x === 3 || x === 12
    const shade = x % 5 === 1 ? 1 : 0
    metal.dot(x, y, ramp[5 + shade]).dot(x, y + 1, ramp[3 + shade])
      .dot(x, y + 2, ramp[mark ? 6 : 3]).dot(x, y + 3, ramp[mark ? 1 : 2])
  }
}
block('reactor/hardware', metal)
const ironBar = face('metal', [0, 0, 14, 4])
const collar = face('metal', [0, 4, 11, 8])
const tube = face('metal', [1, 8, 13, 12])
const graphite = face('metal', [0, 12, 12, 16])
const bolt = face('metal', [2, 0, 5, 4])
const brassPin = face('metal', [2, 4, 5, 8])
const dark = face('metal', [2, 15, 4, 16])
const core = 'originium_power_core'
const alarm = pal('470f0a 651610 8b2117 ac3020 d34525 e8683c ff9c53 fdd9a3')
const variants = {}
const bands = ['industrial', 'stable', 'alarm']

// The annular lamp leaves a real piston bore. The visible side windows have
// distinct symbols for a cold start, stable operation and loss of cooling.
const parts = [
  box([1, 1, 13], [15, 15, 16], graphite, { north: 'plate', south: 'plate' }),
  box([2, 2, 11], [14, 14, 13], tube, { north: 'plate', south: null }),
  box([3, 3, 4], [13, 13, 11], 'jacket', { south: null, north: null }),
  box([2, 2, 2], [14, 14, 4], collar, { north: 'plate', south: 'plate' }),
  box([5, 5, 1], [11, 11, 2], graphite, { north: 'plate', south: null }),
  box([6, 6, .5], [10, 10, 1], ironBar, { north: bolt, south: null }),
]
for (const x of [1, 13]) for (const y of [1, 13]) {
  parts.push(box([x, y, 12.35], [x + 2, y + 2, 13], bolt))
  const u = x === 1 ? 2.5 : 12
  const v = y === 1 ? 2.5 : 12
  parts.push(
    box([u, v, 3.96], [u + 1.5, v + 1.5, 11.1], tube),
    box([u, v, 1.4], [u + 1.5, v + 1.5, 2], bolt),
  )
}
for (const x of [2.4, 12.95]) {
  parts.push(box([x, 4, 4.45], [x + .65, 12, 10.55], graphite, {
    west: face('jacket', [4, 4, 11, 12]),
    east: face('jacket', [4, 4, 11, 12]),
  }))
}
const rotations = { north: {}, south: { y: 180 }, west: { y: 270 }, east: { y: 90 }, up: { x: 270 }, down: { x: 90 } }
for (const [i, mode] of bands.entries()) {
  const suffix = i === 0 ? '' : '_' + mode
  const p = [brass, frost, alarm][i]
  const plate = new Tile(16).map((x, y) => {
    const a = Math.abs(7.5 - x)
    const b = Math.abs(7.5 - y)
    const radius = Math.max(a, b, .71 * (a + b))
    const light = (x + y < 13) ? 1 : (x + y > 17) ? -1 : 0
    if (radius < 1.7) return iron[4 + light]
    if (radius < 2.8) return iron[1]
    if (radius < 3.6) return brass[5 + light]
    if (radius < 4.6) return p[5 + light]
    if (radius < 5.5) return alloy[2]
    if (radius < 6.5) return brass[4 + light]
    return copper[2 + light]
  })
  const jacket = new Tile(16).map((x, y) => {
    const u = Math.min(15 - x, x)
    const v = Math.min(15 - y, y)
    if (u < 4 || v < 4) return brass[2]
    if (u === 4 || v === 4) return copper[y < 8 ? 6 : 2]
    if (u === 5 || v === 5) return alloy[1]
    return p[y < 8 ? 6 : 3]
  })
  for (const x of [3, 11]) for (const y of [3, 11]) {
    plate.rect(x, y, 2, 2, alloy[2]).dot(x, y, iron[6]).dot(x + 1, y, iron[4])
  }
  if (i === 0) jacket.rect(6, 6, 4, 4, alloy[1]).rect(6, 7, 4, 2, p[4])
  if (i === 1) jacket.rect(7, 5, 2, 6, p[6]).rect(7, 6, 2, 2, p[7])
  if (i === 2) {
    jacket.rect(7, 5, 2, 4, p[6]).rect(6, 9, 4, 2, alloy[1]).rect(7, 10, 2, 1, p[6])
    plate.rect(7, 3, 2, 2, alarm[6]).rect(7, 11, 2, 2, alarm[6])
  }
  block(core + suffix, plate)
  block('core_vents' + suffix, jacket)
  const textures = { plate: path(core + suffix), jacket: path('core_vents' + suffix) }
  write(core + suffix, i ? { parent: path(core), textures } : {
    parent: 'minecraft:block/block',
    textures: { ...textures, metal: path('reactor/hardware'), particle: '#plate' },
    elements: parts,
  })
  for (const [facing, rotation] of Object.entries(rotations))
    variants['facing=' + facing + ',indicator=' + mode] = { model: path(core + suffix), ...rotation }
}
item(core, { display: { gui: { rotation: [26, 212, 0], translation: [0, .25, 0], scale: [.7, .7, .7] } } })
saveModel('blockstates/' + core, { variants })

// Local +Z is the stroke, +X the cross-shaft. Wrist pin to crank pin = 18 pixels.
const moving = (name, elements) => write('reactor/' + name, {
  parent: 'minecraft:block/block',
  textures: { metal: path('reactor/hardware'), particle: '#metal' },
  elements,
})
moving('plunger', [
  box([6.5, 6.5, -3.75], [9.5, 9.5, 8], ironBar),
  box([5.5, 6, 5.3], [10.5, 10, 7.8], collar),
  box([4.5, 6, 6], [6, 10, 10], graphite, { west: brassPin }),
  box([10, 6, 6], [11.5, 10, 10], graphite, { east: brassPin }),
])
moving('rod', [
  box([6.5, 6.5, 6.5], [9.5, 9.5, 9.5], collar),
  box([7, 6.75, 9.5], [9, 9.25, 24.5], ironBar),
  box([6.9, 7.5, 10], [9.1, 8.5, 24], graphite),
  box([6.5, 6.5, 24.5], [9.5, 9.5, 27.5], collar),
])
const crank = [
  box([4.25, 7, 11], [11.75, 9, 13], ironBar),
  box([5.1, 6, 6], [10.9, 10, 10], graphite),
]
for (const x of [3.5, 9.75]) {
  crank.push(
    box([x, 4, 4], [x + 2.75, 12, 12], graphite, { west: collar, east: collar }),
    box([x + .12, 5, 3], [x + 2.63, 11, 13], collar),
    box([x + .21, 3, 5], [x + 2.54, 13, 11], collar),
    box([x - .2, 6, 10], [x + 2.95, 10, 14], tube, { west: brassPin, east: brassPin }),
  )
}
moving('crank', crank)
const shaft = 'originium_reactor_shaft'
write(shaft, { parent: 'minecraft:block/block', textures: { particle: path('reactor/hardware') } })
saveModel('blockstates/' + shaft, { variants: { '': { model: path(shaft) } } })
