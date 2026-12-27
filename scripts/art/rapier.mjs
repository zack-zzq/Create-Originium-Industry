import { armoury, pose } from './armoury.mjs'

// Fold the swept quillons of a dress sword into a pair of sprung steel fins.
// They part as the rack drives the narrow point through its brass guide.
const { block, bake, leather, brass, iron, edge, blue, nut, slot, pin, lens } =
  armoury('inquisition_rapier', [10.25, 0, 0], '5a426d a77491 e4abc0 ffdfe1 fffff5')
const sides = skin => ({ north: skin, south: skin })
const end = skin => ({ west: skin, east: skin })
const ring = (x, u, radius, skin, face = pin) =>
  block([x, -radius, -radius], [u, radius, radius], { ...skin, rotation: 90 }, end(face))
const glint = { ...edge, uv: [1, 8, 7, 10] }
const gold = { ...brass, uv: [4, 0, 8, 4] }
const steel = [
  ring(-5.75, -5, .4375, edge),
  ring(-5, -3.625, .875, blue),
  block([-4.875, -.6875, -.6875], [-3.75, .6875, .6875], edge, end(nut), [0, 0, 0], 45, 'x'),
  ring(-3.625, -3.125, .8125, brass),
  ring(-3.125, 2.5, .6875, leather),
  ...[-2.375, -1, .375, 1.75].map(x => ring(x, x + .3125, .75, blue)),
  ring(2.25, 2.875, 1, iron),
  // Twin bearing plates and the silver vertical points of the guard.
  block([2.875, -1.375, -1.125], [4.625, 1.375, 1.125], blue, sides(nut)),
  block([3.375, -4.125, -.5], [4.125, 4.125, .5], edge),
  ring(4.625, 5.25, 1, brass),
  ring(5.25, 6.5, .8125, blue),
  ring(6.5, 7, .75, edge),
  block([2.875, -.875, -1.25], [4.625, .875, 1.25], gold, sides(nut), [3.75, 0, 0], 45),
]
const gem = [block([3.25, -.5, -1.375], [4.25, .5, 1.375], blue, sides(lens), [3.75, 0, 0], 45)]
const blades = {}
for (const s of [1, -1]) {
  const fin = (x, y, w, h, d, angle, skin, face = {}) =>
    block([x - w, s * y - h, -d], [x, s * y + h, d], skin, face, [x, s * y, 0], angle * s)
  steel.push(
    fin(4.25, 4.125, 1, .5, .5625, 45, iron, sides(pin)),
    fin(4, 4.875, .5, .625, .3125, 0, glint),
  )
  blades[s > 0 ? 'upper' : 'lower'] = [
    fin(3.5, .875, 3.25, .625, .8125, -45, iron),
    fin(3.125, .4375, 3.375, .25, .875, -45, blue),
    fin(1.5625, 3.0625, 2.875, .625, .75, 0, blue, sides(slot)),
    fin(1.5, 3.625, 3.125, .25, .8125, 0, edge),
    fin(-1.0625, 3.125, 2.25, .4375, .6875, 22.5, iron),
    fin(-1.375, 3.625, 2.75, .25, .625, 22.5, glint),
    fin(1.75, 2.5, 2.375, .25, .625, 0, edge),
    fin(2.6875, 2.25, 1.0625, .5625, .9375, 0, brass, sides(nut)),
  ]
}
const foil = [
  ring(5.625, 10.75, .5625, edge),
  ring(10.75, 17.25, .4375, edge),
  ring(17.25, 23.875, .3125, edge),
  ring(23.875, 26.25, .1875, glint),
  block([7, -.4375, -.625], [10.75, .0625, .625], iron),
  block([10.75, -.375, -.5], [17.25, 0, .5], iron),
]
bake({ steel, foil, ...blades, gem }, {
  gui: pose([12, 198, 137], [0, 0, 0], .61),
  fixed: pose([0, 0, 41], [0, 0, 0], .592),
  ground: pose([0, 0, 26], [0, 2, 0], .426),
  third: pose([0, 90, 75], [0, 7, -4], .92),
  first: pose([0, 64, 68], [0, 2.5, 0], .85),
})
