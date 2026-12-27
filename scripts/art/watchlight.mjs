import { armoury, pose } from './armoury.mjs'
import { motion } from './held.mjs'
import { box, face } from './workshop.mjs'

// A mechanical hand cannon. The long cut steel jacket, brass cross and
// blue-black heel sit on the same bearing caps and straps as the power tools.
const name = 'iberian_watchlight'
const { block, bake, leather, brass, copper, iron, edge, blue, nut, slot, pin, glass, lens } =
  armoury(name, [5.375, .625, 0], '93142c ce2533 ff5340 ffad4d fff8bd')
const sides = value => ({ north: value, south: value })
const cap = value => ({ west: value, east: value })
const gold = face('skin', [4, 0, 8, 4])
const dark = face('skin', [8, 11, 12, 12])
const sleeve = { ...iron, rotation: 90 }
const grip = (l, y, r, end, d, skin, face) =>
  block([l, y, -d], [r, end, d], skin, face, [0, 0, 0], -22.5)
const steel = [
  // The leather core is sandwiched between blued gunmetal scales.
  grip(-1.375, -2.625, 1.25, 1.875, 1, leather),
  grip(-1.125, -2.125, 1, 1.375, 1.125, blue),
  grip(-.625, -1.875, .375, -.875, 1.1875, iron, sides(pin)),
  grip(-1.625, -2.875, 1.5, -2.25, 1.25, edge),
  grip(-1.375, -3.125, 1.25, -2.875, 1.125, blue, { down: nut }),
  // Open trigger guard and the two straps enclosing the cylinder.
  block([.875, -.625, -.3125], [3.125, -.25, .3125], iron),
  block([2.75, -.375, -.3125], [3.125, 1, .3125], iron),
  block([-.875, 1, -1], [1.375, 4.25, 1], iron),
  block([-.875, 1.375, -1.0625], [1, 2.875, 1.0625], edge, sides(pin)),
  block([.875, 1.125, -1.125], [1.5, 4.25, 1.125], edge),
  block([.5, .75, -.875], [4.875, 1.25, .875], iron),
  block([4, .125, -.5], [4.625, .875, .5], blue),
  block([3.875, -.1875, -.3125], [4.75, .4375, .3125], brass, cap(nut)),
  block([1, 4, -.875], [5.25, 4.5, .875], edge),
  block([0, 4.125, -.875], [1.25, 4.625, .875], blue, cap(slot)),
  // The two cheeks frame a narrow red post when the bore is on the camera axis.
  ...[-.625, .25].map(z => block([.25, 4.625, z], [.875, 5.125, z + .375], blue,
    { west: gold, up: iron })),
  block([4.625, 1.25, -1.25], [5.25, 4.375, 1.25], iron, sides(pin)),
  block([5.25, 1.375, -1.125], [5.625, 4.375, 1.125], brass),
]

const barrel = [
  block([5.375, 2, -1], [13.375, 4.25, 1], edge),
  block([5.375, 1.375, -.875], [12.875, 2, .875], sleeve),
  block([5.625, 2, -1.0625], [9.375, 3.875, 1.0625], edge),
  block([5.5, 4.25, -.625], [12.75, 4.5, .625], sleeve),
  // Relief inlay and three vent notches in the lower return rail.
  block([6.625, 2.125, -1.125], [7.125, 3.75, 1.125], gold),
  block([6.125, 3, -1.15625], [7.625, 3.375, 1.15625], gold),
  ...[10.125, 10.875, 11.625].map(x =>
    block([x, 1.4375, -.9375], [x + .375, 2.0625, .9375], dark, {}, [x, 1.5, 0], 22.5)),
  block([12.125, 4.25, -.3125], [13, 4.75, .3125], blue, sides(glass)),
  block([12.25, 4.75, -.1875], [12.875, 5.125, .1875], glass, { west: lens }),
  block([13.25, 2.25, -.9375], [13.75, 4.25, .9375], iron, cap(pin)),
  block([13.75, 2.625, -.625], [13.875, 3.875, .625], iron, cap(dark)),
]
const hammer = [
  block([-1.25, 2.5, -.5], [.25, 3.375, .5], iron, {}, [0, 2.75, 0], -45),
  block([-1.625, 3.375, -.5625], [-.625, 3.875, .5625], sleeve),
]
const trigger = [
  block([1.625, .125, -.25], [2.0625, 1.125, .25], copper, {}, [2, .875, 0], -22.5),
]

// Swing the spindle and a dark yoke around the lower hinge. The angled
// outer flats turn with the indexed brass lug on the rear flange.
const crane = [
  block([4.0625, 0, -.375], [4.5625, 2.5, .375], sleeve),
  block([4.0625, 2, -.5625], [4.6875, 3, .5625], brass, cap(nut)),
]
const bearing = (a, b, r, skin, angle = 0) =>
  block([a, 2.5 - r, -r], [b, 2.5 + r, r], skin, cap(nut), [0, 2.5, 0], angle, 'x')
const cylinder = [
  bearing(1.75, 4.0625, .875, iron, 45),
  bearing(1.8125, 4, .9375, sleeve),
  bearing(1.625, 1.9375, 1.0625, sleeve),
  bearing(1.6875, 1.875, 1, sleeve, 45),
  bearing(3.75, 4.125, 1.0625, iron),
  bearing(3.8125, 4.0625, 1, sleeve, 45),
  block([1.625, 3.5625, -.3125], [2.125, 3.875, .3125], gold),
  block([2, 3.6875, -.3125], [3.625, 3.8125, .3125], gold),
  block([2.1875, 1.1875, -.3125], [3.4375, 1.3125, .3125], copper),
]
for (const angle of [0, 45]) {
  for (const [r, h] of [[1.25, .375], [.375, 1.25]]) {
    cylinder.push(block([2, 2.5 - r, -h], [3.6875, 2.5 + r, h],
      edge, cap(pin), [0, 2.5, 0], angle, 'x'))
  }
}
const extractor = [bearing(1.5, 4.25, .25, brass)]
const parts = { steel, barrel, hammer, trigger, cylinder, crane, extractor }
// Moving cartridges share a common origin at the first chamber. World drops,
// item frames and the inventory only need the closed assembly.
const closed = Object.keys(parts)
parts.casing = [
  block([1.375, 3.0625, -.1875], [1.625, 3.5625, .1875], copper, cap(nut)),
  block([1.625, 3.125, -.15625], [2.5625, 3.5, .15625], brass),
]
parts.charge = [
  block([2.5625, 3.125, -.15625], [2.875, 3.5, .15625], glass),
  block([1.3125, 3.1875, -.125], [1.375, 3.4375, .125], lens),
]
// The split collar racks the rounds as a unit, then drops clear of the yoke.
parts.loader = [
  bearing(.75, 1.25, 1.0625, copper),
  bearing(.8125, 1.1875, .9375, brass, 45),
  bearing(.375, .75, .625, blue),
  block([.25, 2.25, -.25], [.375, 2.75, .25], edge, cap(pin)),
]
parts.flash = [
  block([13.875, 2.8125, -.4375], [16, 3.6875, .4375], glass),
  block([14.25, 2.25, -.25], [15, 4.25, .25], lens),
  block([14.25, 3, -1], [15, 3.5, 1], lens),
]
bake(parts, {
  gui: pose([16, 195, 31], [0, -.1, 0], .98),
  fixed: pose([0, 180, 0], [0, 0, 0], .85),
  ground: pose([0, 0, 15], [0, 2, 0], .58),
  third: pose([0, 90, 20], [0, 3.5, -4], .9),
  first: pose([0, 63, 19], [0, 2.5, 0], .9),
}, closed)

// The visible bolt travels along local Y and rolls about its lit core.
motion('watchlight_bolt', name, [
  box([7.25, 3, 7.25], [8.75, 13, 8.75], glass),
  box([7, 4.5, 7], [9, 11.75, 9], edge, {}, { origin: [8, 8, 8], axis: 'y', angle: 45 }),
  box([6.25, 3, 7.625], [9.75, 8.5, 8.375], gold),
  box([7.625, 3, 6.25], [8.375, 8.5, 9.75], gold),
  box([7.375, 13, 7.375], [8.625, 14.5, 8.625], gold),
])
