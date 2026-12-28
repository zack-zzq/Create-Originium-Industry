import { armoury, pose } from './armoury.mjs'

// A hand lantern built into a collapsible optical bench. An amber lantern core
// shines through the openwork arms, between two insulated brass contacts.
const { block, bake, leather, brass, copper, iron, edge, blue, nut, slot, pin, glass, lens } =
  armoury('iberian_daybreak', [8, 0, 0], '672636 a93e40 ed762f ffc353 fffbd7')
const gold = { ...brass, uv: [4, 0, 8, 4] }
const white = { ...edge, uv: [0, 8, 5, 11] }
const sides = texture => ({ north: texture, south: texture })
const cap = texture => ({ east: texture, west: texture })
const shaft = (a, b, r, skin, end = pin) =>
  block([a, -r, -r], [b, r, r], { ...skin, rotation: 90 }, cap(end))
const disc = (x, r, d, mat, angle, face) =>
  block([x - r, -r, -d], [x + r, r, d], mat, face ? sides(face) : {}, [x, 0, 0], angle)
const steel = [
  shaft(-7.75, -6.5, .625, white),
  shaft(-6.5, -5.375, 1.125, blue),
  shaft(-5.375, -4.5, 1.375, brass, lens),
  shaft(-4.5, -3.875, 1.125, iron),
  shaft(-3.875, 3.875, .875, leather),
  shaft(3.875, 4.75, 1.25, gold),
  shaft(4.75, 6.25, 1.5, blue),
  shaft(6.25, 7, 1.75, copper),
  shaft(7, 10, 1.125, iron),
  shaft(9.375, 10.5, 1.5, brass),
  // The square keeper and two riveted plates suggest a folded lighthouse.
  block([10, -2.25, -1.4375], [12.25, 2.25, 1.4375], iron),
  block([10.5, -2.25, -1.5625], [11.25, 2.25, 1.5625], gold),
  shaft(12, 12.875, 1.625, blue, nut),
  shaft(12.875, 14.25, .875, copper),
  shaft(18.5, 19.125, 1.125, gold),
  shaft(19.125, 19.75, 1.25, blue),
  shaft(19.75, 20.5, 1, iron, lens),
  disc(5.875, 1.25, 1.6875, brass, 45),
  disc(5.875, .9375, 1.8125, blue, 0, lens),
]
const wick = [
  disc(16.375, 2.125, .9375, glass, 45),
  disc(16.375, 1.875, 1.125, glass, 0),
  disc(16.375, 1.1875, 1.1875, glass, 45),
  disc(16.375, 1, 1.3125, brass, 0, lens),
  shaft(20.25, 21.5, .625, glass, lens),
]
const carriage = [
  block([7, -.625, -1.25], [9.875, .625, 1.25], brass, sides(slot)),
  block([7.25, -.375, -1.3125], [8.75, .375, 1.3125], gold, sides(glass)),
  shaft(8.875, 9.625, 1.4375, copper),
]
const iris = []
for (const roll of [0, 45]) {
  iris.push(
    block([14.625, -.9375, -1.5625], [18.125, .9375, 1.5625], brass, sides(white),
      [16.375, 0, 0], roll, 'x'),
    block([15.875, -1.1875, -1.6875], [16.875, 1.1875, 1.6875], blue, sides(lens),
      [16.375, 0, 0], roll, 'x'),
  )
}
function shutter(s) {
  const rail = (x, y, w, h, r, mat, angle = 0, face) =>
    block([x, s * y - h / 2, -r], [x + w, s * y + h / 2, r], mat, face ? sides(face) : {},
      [x, s * y, 0], s * angle)
  steel.push(
    // Black enamel side rails end in a brazed ferrule and a projecting sight.
    rail(6.75, 1.625, 2.25, .875, .6875, blue, 22.5),
    rail(8.625, 2.4375, 3.25, .875, .75, gold),
    rail(10.375, 2.125, 1.625, 1.625, 1.625, blue, 0, nut),
    rail(10.8125, 2.125, .75, .75, 1.6875, brass, 0, pin),
    rail(11.875, 2, 3.25, .625, .5625, copper, 22.5),
    rail(14.625, 3.25, 3.25, .6875, .5, gold),
    rail(17.5, 3.25, 3.25, .625, .5625, brass, -45),
  )
  return [
    // Stepped bright leading edge against a curved, dark heel. The central void
    // separates the shutters from the thin inner cage at inventory scale.
    rail(11.125, 2.125, 4, 1.1875, 1.0625, blue, 45),
    rail(11.9375, 3.5, 3.25, .625, 1.125, brass, 45),
    rail(13.75, 5, 4.125, 1.375, 1, iron),
    rail(13.625, 5.625, 3.125, .625, 1.125, edge),
    rail(15, 5.25, .875, 2.1875, 1.1875, gold),
    rail(15.0625, 5.25, .75, 1.125, 1.25, brass, 0, glass),
    rail(16.5, 5.125, 5.625, 1.0625, .875, gold, -22.5),
    rail(16.875, 5.8125, 4.625, .5625, .8125, white, -22.5),
    rail(20.875, 3.3125, 2, 1.1875, .75, blue),
    rail(21.75, 3.4375, 1.875, .75, .6875, white),
    rail(23.25, 3.4375, .9375, .375, .5, edge),
    rail(10.625, 2.25, 2.1875, 1, .875, blue, -45),
    rail(9.875, 3.4375, 1.1875, 1, .75, gold),
  ]
}
const upper = shutter(1), lower = shutter(-1)
bake({ steel, upper, lower, iris, carriage, wick }, {
  gui: pose([12, 198, 136], [.2, -.375, 0], .551),
  fixed: pose([0, 0, 45], [0, 0, 0], .53),
  ground: pose([0, 0, 25], [0, 3, 0], .384),
  third: pose([0, 90, 75], [0, 6.5, -4], .91),
  first: pose([0, 65, 66], [0, 2.625, 0], .8),
})
