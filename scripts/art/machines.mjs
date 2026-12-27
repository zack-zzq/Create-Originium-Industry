import { Tile } from './pixel.mjs'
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

// Side intake and the timber lid of the workshop instruments.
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
