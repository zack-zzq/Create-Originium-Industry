import { Tile, pal } from './pixel.mjs'
import { block, frame, casing, iron, alloy, brass, copper, canvas, wood, frost } from './workshop.mjs'

// The alloy sleeve surrounds timber. A housing has a forged inner panel and
// two full-width copper hoops. The two casing types remain legible in a wall.
block('originium_alloy_casing', casing(alloy))
block('casing_lid', casing(alloy, wood, true))
const housing = casing(alloy, iron, true)
for (const y of [2, 12]) {
  housing.rect(0, y, 16, 2, copper[2]).rect(0, y, 16, 1, copper[5])
  for (const x of [0, 14]) housing.rect(x, y, 2, 2, copper[3]).dot(x, y, copper[6])
}
block('originium_core_housing', housing)
const hatch = casing(alloy, iron)
hatch.rect(4, 4, 8, 8, alloy[1]).rect(5, 5, 6, 6, iron[3]).rect(5, 5, 6, 1, iron[6])
hatch.rect(6, 7, 4, 2, iron[1]).rect(6, 9, 4, 1, iron[4])
block('core_hatch', hatch)

// Four-pixel through-shaft in a six-pixel opening. The shadow at the
// bottom of the recess is only visible around the actual moving shaft.
function bearing(band) {
  const t = casing(iron)
  t.rect(3, 3, 10, 10, alloy[1]).rect(4, 4, 8, 8, band[4])
    .rect(4, 4, 8, 1, band[6]).rect(4, 11, 8, 1, band[2])
    .rect(5, 5, 6, 6, alloy[0])
  for (const x of [3, 11]) for (const y of [3, 11])
    t.rect(x, y, 2, 2, iron[2]).dot(x, y, iron[5])
  return t
}
block('originium_dust_filter', bearing(copper))
block('shaft_port', bearing(iron))

// Slanted louvres and a set of pleated panels above the filter bed.
const grille = casing(iron, alloy)
const intake = casing(iron, wood, true)
for (let i = 0; i < 3; i++) {
  const x = 3 + 4 * i
  grille.rect(2, x - 1, 12, 3, iron[0]).rect(3, x, 10, 2, iron[2]).rect(3, x, 10, 1, iron[4])
  intake.rect(x - 1, 2, 3, 12, wood[0]).rect(x, 3, 2, 10, canvas[2])
    .rect(x, 4, 1, 9, canvas[5]).dot(x + 1, 12, canvas[1])
}
block('filter_grille', grille)
block('air_intake', intake)

// Dust indicator. Five angular positions and a row of discrete brass studs
// show the same reading without requiring colour vision or particles.
const dial = pal('4f3b2e 7e634b b09772 d6c399 e6d7b6 f5ebcd 7c241a b53423 de5a33')
function meter(i) {
  const t = casing(iron)
  t.rect(2, 2, 12, 11, brass[0]).rect(3, 3, 10, 9, dial[3])
    .rect(3, 4, 10, 7, dial[4]).rect(4, 4, 8, 5, dial[5])
    .rect(2, 2, 12, 1, brass[6]).rect(2, 3, 1, 9, brass[4])
    .rect(13, 3, 1, 9, brass[3]).rect(3, 11, 10, 1, dial[2])
    .rect(3, 12, 10, 1, brass[3])
  for (const [x, y] of [[3, 8], [4, 6], [5, 5], [7, 4], [9, 5], [11, 6], [12, 8]])
    t.dot(x, y, x > 9 ? dial[7] : dial[1])
  // The long needle crosses the face, the counterweight stays below the pivot.
  const [x, y] = [[3, 9], [4, 6], [7, 4], [11, 6], [12, 9]][i]
  t.line(7, 10, x, y, dial[6]).line(8, 10, x, y, dial[7])
    .rect(6, 9, 4, 3, iron[1]).rect(7, 10, 2, 1, brass[4]).dot(7, 10, brass[7])
  t.rect(2, 12, 12, 2, wood[0])
  for (let j = 0; j < 5; j++) {
    const lit = j <= i
    const lamp = i >= 3 ? dial : brass
    t.dot(3 + 2 * j, 12, lit ? lamp[7] : iron[2])
      .dot(3 + 2 * j, 13, lit ? (i >= 3 ? lamp[8] : lamp[4]) : iron[1])
  }
  if (i >= 3) {
    t.rect(3, 4, 1, 3, dial[7]).dot(3, 8, dial[7])
    if (i === 4) t.rect(5, 4, 1, 3, dial[7]).dot(5, 8, dial[7])
  }
  block('originium_dust_meter' + ['', '_low', '_medium', '_high', '_critical'][i], t)
}
for (let i = 0; i < 5; i++) meter(i)
const pipe = casing(iron)
pipe.rect(6, 0, 4, 16, copper[2]).rect(6, 0, 1, 16, copper[3])
  .rect(7, 0, 1, 16, copper[6]).rect(8, 0, 1, 16, copper[4])
for (const y of [2, 11]) pipe.rect(5, y, 6, 3, brass[2])
  .rect(5, y, 6, 1, brass[5]).rect(6, y + 1, 4, 1, brass[4]).dot(6, y, brass[7])
block('meter_pipes', pipe)
block('enamel_panel', casing(iron, wood, true))

// Crossed fibres with actual cut-outs. A tighter weave and two bands
// distinguish the alloy screen when it is installed on a basin.
function weave(rim, thread, spacing) {
  const t = frame(new Tile(16), rim, 1)
  for (let y = 3; y < 13; y++) for (let x = 3; x < 13; x++) {
    if ((x - 3) % spacing === 0 || (y - 3) % spacing === 0)
      t.dot(x, y, thread[(x + y) % 2 ? 4 : 6])
  }
  return t
}
const sieve = weave(iron, canvas, 3)
for (const x of [1, 13]) {
  sieve.rect(x, 5, 2, 6, wood[2]).rect(x, 5, 1, 6, wood[4])
    .rect(x, 5, 2, 1, wood[5]).rect(x, 10, 2, 1, wood[1])
}
block('originium_dust_sieve', sieve)
const reinforced = weave(alloy, iron, 2)
for (const y of [2, 12]) reinforced.rect(1, y, 14, 2, brass[2])
  .rect(1, y, 14, 1, brass[5]).dot(2, y, brass[7]).dot(12, y, brass[7])
block('originium_alloy_sieve', reinforced)

const barrel = new Tile(16).map((x, y) => {
  if (x < 4 || x >= 14) return iron[[2, 4, 6, 3][x % 4]]
  if (y < 3 || y >= 13) return copper[(y === 2 ? 5 : 3)]
  if ((x - 3) % 3 && (y - 3) % 3) return
  return canvas[(x + y) % 2 ? 3 : 5]
})
const nozzle = weave(copper, canvas, 3)
for (const x of [1, 12]) for (const y of [1, 12])
  nozzle.rect(x, y, 3, 3, iron[2]).rect(x, y, 2, 2, iron[4]).dot(x, y, iron[6])
block('nozzle_barrel', barrel)
block('originium_dust_nozzle', nozzle)
block('nozzle_rim', casing(copper, copper))
block('attachment_edge', casing(iron, iron))

// Copper piping on the two existing cooling plates.
for (const boosted of [false, true]) {
  const t = casing(boosted ? brass : iron, alloy)
  for (const x of [3, 7, 11]) {
    t.rect(x, 2, 2, 12, frost[boosted ? 3 : 1]).rect(x, 3, 1, 10, frost[boosted ? 6 : 4])
    t.rect(x, 4, 1, 2, frost[7])
  }
  for (const y of [3, 11]) t.rect(2, y, 12, 2, copper[2]).rect(2, y, 12, 1, copper[5])
  block('originium_' + (boosted ? 'super_' : '') + 'cooling_chamber', t)
}

const alarm = pal('470f0a 651610 8b2117 ac3020 d34525 e8683c ff9c53 fdd9a3')
for (const [i, suffix] of ['', '_stable', '_alarm'].entries()) {
  const t = casing(alloy, copper)
  const p = [brass, frost, alarm][i]
  t.rect(3, 3, 10, 10, copper[1]).rect(4, 4, 8, 8, p[2]).rect(5, 5, 6, 6, p[4])
    .rect(6, 6, 4, 4, p[6]).rect(6, 6, 2, 2, p[7])
  if (i === 2) t.rect(7, 5, 2, 4, p[0]).rect(7, 10, 2, 1, p[0])
  block('originium_power_core' + suffix, t)
  const vents = casing(alloy)
  for (const y of [3, 9]) for (let x = 3; x < 13; x += 2)
    vents.rect(x, y, 1, 4, p[3]).dot(x, y, p[5])
  if (i === 2) for (const x of [3, 6, 9, 12]) vents.line(x - 1, 8, x + 1, 6, p[6])
  block('core_vents' + suffix, vents)
}
