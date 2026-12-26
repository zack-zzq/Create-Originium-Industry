import { crystal, workshop, sprite } from './swatches.mjs'

// Iron cutters, brass coupling, copper motor, leather-wrapped grip. Under load
// a second row of lit slots opens in the engine and the cutting edge warms up.
const drill = [
  '..............00',
  '..........000063',
  '........00763840',
  '.......086438520',
  '......0544385210',
  '.....00a4385210.',
  '....0GFa385210..',
  '...0GExda5210...',
  '..0FExyBda10....',
  '..0DwyCBCa0.....',
  '...aDDBA01h.....',
  '..hldAA0.hkh....',
  '.hljh....hkjh...',
  'hljh......hjh...',
  'hjh........h....',
  '.h..............',
]
const saw = [
  '.......00..0....',
  '.....00760080.0.',
  '.....07657874060',
  '...0854678887640',
  '...06874aeea6420',
  '....057ae45da300',
  '...0867ac43ca760',
  '...0a665acc3570.',
  '...0Ea457653430.',
  '..0FxEaa5452060.',
  '..0DyxECaa0.00..',
  '...awycCC0......',
  '..hlja000.......',
  '.hljh...........',
  'hjkh............',
  '.hh.............',
]
for (const [tool, rows] of [['impact_drill', drill], ['flywheel_saw', saw]]) {
  for (const on of [false, true]) {
    const slots = on
      ? { w: crystal.e, x: crystal.f, y: crystal.g, 8: crystal.f, 7: crystal.e }
      : { w: workshop[1], x: workshop[4], y: workshop[2] }
    sprite(rows, { ...workshop, ...slots })
      .save('item/originium_' + tool + (on ? '_overdrive' : ''))
  }
}
