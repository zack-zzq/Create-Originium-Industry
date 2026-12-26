import { Tile, pal } from './pixel.mjs'
import { saveModel } from './assets.mjs'
import { block, box, face, write, path, item, iron, alloy, brass, copper } from './workshop.mjs'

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
// One model for all three states. A forged saddle meets the tank, four
// tension rods hold down a copper cylinder, and a bronze gland guides the rod.
// Local -Z faces the crank. Leave the centre open back to the piston seat.
const core = 'originium_power_core'
const amber = pal('39201e 5e2a1e 92391d c06623 e89027 ffb637 ffdd78 fff0bd')
const teal = pal('14282f 1d404c 256371 248d92 39bbb0 55e7df 90f6ed e1fff3')
const alarm = pal('3f100f 671414 8b2117 b52c20 e24828 ff6c35 ffa753 ffdfa5')
const variants = {}
const bands = ['industrial', 'stable', 'alarm']

// Stepped castings retain full-pixel front UVs even at the notches.
function casting(lo, cut, z, end, side, front, back = null) {
  const hi = 16 - lo
  const m = lo + cut
  const n = 16 - m
  const caps = { north: front, south: back }
  return [
    box([lo, m, z], [hi, n, end], side, caps),
    box([m, n, z], [n, hi, end], side, { ...caps, down: null }),
    box([m, lo, z], [n, m, end], side, { ...caps, up: null }),
  ]
}
// Half profile of a pressure ring. Adjacent rows share no overlaid faces.
// Each entry gives its inset from the edge and the height of that course.
function ring(profile, z, end, side, front, back = null) {
  const rows = []
  for (const [inset, start, stop] of profile) {
    const caps = { north: front, south: back }
    const base = start === 8 ? 16 - stop : start
    rows.push(box([inset, base, z], [16 - inset, stop, end], side, { ...caps, down: start === 8 ? side : null }))
    if (start !== 8) rows.push(box([inset, 16 - stop, z], [16 - inset, 16 - start, end], side, { ...caps, up: null }))
  }
  return rows
}
const lip = [[1, 8, 10], [2, 10, 12], [3, 12, 13], [4, 13, 14], [6, 14, 15]]
const pistonSeat = face('metal', [1, 15, 2, 16])
const jacket = face('jacket', [0, 10, 8, 16])
const slot = face('jacket', [10, 0, 16, 9], 90)
const parts = [
  ...casting(1, 1, 14, 16, graphite, 'plate', 'plate'),
  ...casting(2, 2, 12, 14, tube, 'plate'),
  ...casting(3, 2, 4, 12, jacket, null),
  ...ring(lip, 2, 4, collar, 'plate', 'plate'),
  ...ring([[4, 8, 10], [5, 10, 11], [6, 11, 12]], 1.4, 2, graphite, 'plate'),
  // A dark back wall and four iron lips around a real recessed piston seat.
  box([6, 6, 1.38], [10, 10, 1.4], graphite, { north: pistonSeat, south: null }),
]
for (const a of [5, 10]) {
  parts.push(
    box([a, 6, .5], [a + 1, 10, 1.4], ironBar, { north: 'plate', south: null }),
    box([6, a, .5], [10, a + 1, 1.4], ironBar, { north: 'plate', south: null }),
  )
}

// The exhaust slats sit above the barrel, out of the path of both tie-rod pairs.
for (const y of [2.5, 13]) {
  parts.push(box([5, y, 4.5], [11, y + .5, 11.5], tube, { up: slot, down: slot }))
}
const lock = face('metal', [10, 0, 12, 3])
for (const x of [1.5, 12.5]) for (const y of [1.5, 12.5]) {
  const u = x === 1.5 ? 3 : 11
  const v = y === 1.5 ? 3 : 11
  parts.push(
    box([x, y, 13], [x + 2, y + 2, 14], bolt, { north: lock, south: null }),
    box([u, v, 4], [u + 2, v + 2, 13], graphite, { north: null, south: null }),
    box([u - .25, v - .25, 10.6], [u + 2.25, v + 2.25, 12], collar),
    box([u - .125, v - .125, 1.65], [u + 2.125, v + 2.125, 2], graphite, { south: null }),
    box([u + .25, v + .25, 1], [u + 1.75, v + 1.75, 1.65], bolt, { north: lock, south: null }),
  )
}

// Enamelled sight glasses on both sides. The raised brass lips sandwich
// the black crystal setting. The insert has a unique silhouette in each mode.
const glass = face('jacket', [0, 0, 10, 10])
for (const x of [2, 13]) {
  const outside = x === 2 ? 'west' : 'east'
  parts.push(box([x, 4, 4], [x + 1, 12, 12], graphite, { [outside]: glass }))
  for (const y of [3.5, 11.5])
    parts.push(box([x - .125, y, 5], [x + 1.125, y + 1, 11], collar))
}
const rotations = { north: {}, south: { y: 180 }, west: { y: 270 }, east: { y: 90 }, up: { x: 270 }, down: { x: 90 } }

function gland(p) {
  return new Tile(16).map((x, y) => {
    const u = Math.abs(7.5 - x)
    const v = Math.abs(7.5 - y)
    const r = Math.hypot(u, v)
    const light = x + y < 13 ? 1 : x + y > 17 ? -1 : 0
    if (Math.max(u, v) < 2) return alloy[0]
    if (r < 3.05) return iron[5 + light]
    if (r < 3.85) return alloy[1]
    if (r < 4.45) return brass[3 + light]
    if (r < 5.1) return p[5 + light]
    if (r < 5.6) return copper[1 + light]
    if (r < 6.35) return brass[5 + light]
    if (r < 7) return brass[4 + 2 * light]
    if (r < 7.5) return copper[2 + light]
    return alloy[3 + light]
  })
}

function window(i, p) {
  const t = new Tile(16, 16, alloy[0])
  // The texture also contains the deck grate and the curved copper barrel.
  for (let x = 0; x < 16; x++) {
    const shade = [5, 3, 4, 4, 4, 5, 3, 2][x % 8]
    for (let y = 0; y < 6; y++)
      t.dot(x, y + 10, copper[shade + [0, 1, 0, 0, -1, -2][y]])
  }
  t.rect(10, 0, 6, 9, copper[3]).rect(11, 0, 4, 9, brass[4])
  for (const y of [1, 3, 5, 7]) t.rect(11, y, 4, 1, alloy[0]).rect(11, y + 1, 4, 1, copper[5])
  t.rect(1, 0, 8, 10, brass[2]).rect(0, 1, 10, 8, brass[3])
    .rect(1, 1, 8, 8, alloy[0]).rect(2, 2, 6, 6, p[0])
    .rect(1, 0, 8, 1, brass[6]).rect(0, 1, 1, 5, brass[5])
    .dot(1, 1, iron[6]).dot(8, 1, iron[4]).dot(1, 8, iron[4]).dot(8, 8, iron[2])
  t.sprite(2, 2, [
    ['...61.', '..765.', '.7664.', '.5543.', '.342..', '.21...'],
    ['..76..', '.7654.', '756543', '456532', '.3542.', '..32..'],
    ['.6776.', '.5665.', '..65..', '..22..', '..76..', '..54..'],
  ][i], p)
  return t
}

for (const [i, mode] of bands.entries()) {
  const suffix = i === 0 ? '' : '_' + mode
  const ramp = [amber, teal, alarm][i]
  block(core + suffix, gland(ramp))
  block('core_vents' + suffix, window(i, ramp))
  const textures = { plate: path(core + suffix), jacket: path('core_vents' + suffix) }
  write(core + suffix, i ? { parent: path(core), textures } : {
    parent: 'minecraft:block/block',
    textures: { ...textures, metal: path('reactor/hardware'), particle: '#plate' },
    elements: parts,
  })
  for (const [facing, rotation] of Object.entries(rotations))
    variants['facing=' + facing + ',indicator=' + mode] = { model: path(core + suffix), ...rotation }
}
item(core, { display: { gui: { rotation: [25, 218, 0], translation: [0, .25, 0], scale: [.76, .76, .76] } } })
saveModel('blockstates/' + core, { variants })

// The dial is centred on the bank rather than repeated on every tank. One
// texture covers the face and stepped rim. The needle rotates about (8,8).
// A large dial spans almost two blocks. Draw the two-pixel graduations on
// a 32-pixel face, the same apparent density as the adjacent 16-pixel panels.
const ivory = pal('766654 a68e70 c6ad8a d9c29f e8d5b1 f7e6c2 fff0cf fff6d9')
const dial = new Tile(32).map((x, y) => {
  const dx = x - 15.5
  const dy = y - 15.5
  const r = Math.hypot(dx, dy)
  const light = dx + dy < -5 ? 1 : dx + dy > 6 ? -1 : 0
  if (r >= 14) return alloy[2 + light]
  if (r >= 13) return brass[3 + 2 * light]
  if (r >= 12) return brass[5 + 2 * light]
  if (r >= 11) return brass[3 + light]
  if (r >= 10) return alloy[1]
  if (r > 7.1 && y <= 13) {
    const ink = x < 14 ? alarm : x > 17 ? teal : amber
    return ink[r > 9 ? 3 : r < 8 ? 5 : 4]
  }
  if (r > 9) return ivory[3 - light]
  if (r > 8) return ivory[4 - light]
  return ivory[y < 15 ? 6 : 5]
})
// Five major and six minor scale marks, with a stamped diamond below the pivot.
for (const x of [0, 1]) {
  const u = i => x ? 31 - i : i
  for (const [i, j] of [[6, 12], [7, 12], [8, 10], [9, 8], [10, 9], [12, 7], [15, 6], [15, 7]])
    dial.dot(u(i), j, alloy[1])
  for (const y of [8, 22]) {
    dial.dot(u(5), y, alloy[1]).dot(u(6), y, iron[6]).dot(u(6), y + 1, iron[3]).dot(u(5), y + 1, brass[1])
  }
  dial.rect(u(10) - x * 2, 20, 3, 1, ivory[2]).dot(u(14), 20, brass[3])
    .rect(u(15), 19, 1, 3, brass[2]).dot(u(15), 19, brass[5])
}
for (const y of [0, 1, 2, 3]) dial.rect(0, y, 16, 1, brass[[6, 5, 3, 1][y]])
block('reactor/gauge', dial)
const rim = face('dial', [0, 0, 8, 2])
write('reactor/gauge', {
  parent: 'minecraft:block/block',
  textures: { dial: path('reactor/gauge'), particle: '#dial' },
  elements: [
    ...casting(1.5, 2, 6.4, 8, face('dial', [0, 1.5, 8, 2]), 'dial'),
    ...ring(lip, 5.2, 6.4, rim, 'dial'),
  ],
})
write('reactor/needle', {
  parent: 'minecraft:block/block',
  textures: { metal: path('reactor/hardware'), particle: '#metal' },
  elements: [
    box([7.63, 6.8, 4.76], [8.37, 11.9, 5.1], pistonSeat),
    box([7.8, 11.9, 4.76], [8.2, 12.8, 5.1], pistonSeat),
    box([7, 7, 4.55], [9, 9, 5.1], graphite, { north: graphite }),
    box([7.36, 7.36, 4.25], [8.64, 8.64, 4.55], collar, { north: brassPin }),
  ],
})

// Local +Z is the stroke, +X the cross-shaft. Wrist pin to crank pin = 18 pixels.
const moving = (name, elements, textures = {}) => write('reactor/' + name, {
  parent: 'minecraft:block/block',
  textures: { metal: path('reactor/hardware'), particle: '#metal', ...textures },
  elements,
})
moving('plunger', [
  box([6.5, 6.5, -5.5], [9.5, 9.5, 8], ironBar),
  box([5.5, 6, 5.3], [10.5, 10, 7.8], collar),
  box([4.5, 6, 6], [6, 10, 10], graphite, { west: collar }),
  box([10, 6, 6], [11.5, 10, 10], graphite, { east: collar }),
  box([4.2, 7, 7], [5, 9, 9], graphite, { west: lock }),
  box([11, 7, 7], [11.8, 9, 9], graphite, { east: lock }),
])
moving('rod', [
  box([6.5, 6.5, 6.5], [9.5, 9.5, 9.5], collar),
  box([7, 6.75, 9.5], [9, 9.25, 24.5], ironBar),
  box([6.9, 7.5, 10], [9.1, 8.5, 24], graphite),
  box([6.5, 6.5, 24.5], [9.5, 9.5, 27.5], collar),
])
// Two fly cheeks carry the crank pin around the live Create shaft. Their
// offset copper counterweights face away from the rod to balance its stroke.
const wheel = new Tile(16).map((x, y) => {
  const a = Math.abs(7.5 - x)
  const b = Math.abs(7.5 - y)
  const r = Math.hypot(a, b)
  const lit = y < 7 ? 1 : y > 9 ? -1 : 0
  if (Math.max(a, b) < 2) return iron[3]
  if (r < 3) return iron[4 + lit]
  if (r < 3.8) return alloy[1]
  if (r < 4.5) return brass[5 + lit]
  if (r < 5.3) return brass[3 + lit]
  return alloy[2]
})
const pin = face('web', [0, 0, 4, 4])
wheel.sprite(0, 0, ['.66.', '6553', '5332', '.22.'], iron)
block('reactor/web', wheel)
const crank = [
  box([4.25, 7, 11], [11.75, 9, 13], ironBar),
  box([5.1, 6, 6], [10.9, 10, 10], graphite),
]
const cheek = { west: 'web', east: 'web' }
for (const x of [3.5, 9.75]) {
  const edge = x + 2.75
  crank.push(
    box([x, 5, 3], [edge, 11, 13], collar, cheek),
    box([x, 4, 4], [edge, 5, 12], collar, { ...cheek, up: null }),
    box([x, 11, 4], [edge, 12, 12], collar, { ...cheek, down: null }),
    box([x, 3, 5], [edge, 4, 11], collar, { ...cheek, up: null }),
    box([x, 12, 5], [edge, 13, 11], collar, { ...cheek, down: null }),
    box([x + .125, 5, 2], [edge - .125, 11, 3], tube, { south: null }),
    box([x - .2, 6, 10.5], [edge + .2, 10, 13.5], graphite),
    box([x - .35, 6.75, 10.75], [edge + .35, 9.25, 13.25], collar, { west: pin, east: pin }),
  )
}
moving('crank', crank, { web: path('reactor/web') })
const shaft = 'originium_reactor_shaft'
write(shaft, { parent: 'minecraft:block/block', textures: { particle: path('reactor/hardware') } })
saveModel('blockstates/' + shaft, { variants: { '': { model: path(shaft) } } })
