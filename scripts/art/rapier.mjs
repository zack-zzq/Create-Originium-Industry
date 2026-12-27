import { armoury, pose } from './armoury.mjs'

// A long swept knuckle bow and a short hooked counterguard. Both hinge
// from the rose bearing, leaving daylight between the grip and the blades.
const { block, bake, leather, brass, iron, edge, blue, nut, pin, lens } =
  armoury('inquisition_rapier', [10.25, 0, 0], '5a426d a77491 e4abc0 ffdfe1 fffff5')
const sides = skin => ({ north: skin, south: skin })
const ring = (x, u, radius, skin) =>
  block([x, -radius, -radius], [u, radius, radius], { ...skin, rotation: 90 }, { west: pin, east: pin })
const glint = { ...edge, uv: [1, 8, 7, 10] }
const satin = { ...edge, uv: [1, 10, 6, 12] }
const black = { ...blue, uv: [8, 11, 12, 12] }
const gold = { ...brass, uv: [4, 0, 8, 4] }
const lozenge = (x, y, r, z, skin, face = skin) =>
  block([x - r, y - r, -z], [x + r, y + r, z], skin, sides(face), [x, y, 0], 45)
const steel = [
  // Faceted pommel, leather core and narrow bands of blued steel.
  ring(-5.75, -5, .09375, glint),
  ring(-5.4375, -4.6875, .25, satin),
  lozenge(-4.5625, 0, .6875, .625, iron),
  lozenge(-4.5625, 0, .4375, .6875, glint),
  ring(-4.1875, -3.3125, .4375, blue),
  ring(-3.625, -3.1875, .6875, brass),
  ring(-3.1875, 2.5, .625, leather),
  ...[-2.375, -1, .375, 1.75].map(x => ring(x, x + .25, .6875, blue)),
  ring(2.25, 2.875, .875, iron),
  // The small four-pointed star around the sight glass.
  lozenge(3.75, 0, 1.25, .84375, black),
  lozenge(3.75, 0, .9375, 1.125, edge),
  lozenge(3.75, 0, .6875, 1.25, gold, nut),
  ring(4.75, 6, .6875, iron),
  ring(5.4375, 5.875, .8125, brass),
  ring(6, 6.75, .5625, edge),
]
const gem = [lozenge(3.75, 0, .4375, 1.375, blue, lens)]
for (const s of [1, -1]) {
  // A stepped needle above and below the diamond knop of each quillon.
  const spur = (y, h, w, d, skin) =>
    block([3.75 - w, s * y - h, -d], [3.75 + w, s * y + h, d], skin)
  steel.push(
    spur(2.625, 1.375, .1875, .25, edge),
    spur(1.8125, .6875, .3125, .375, satin),
    lozenge(3.75, 3.875 * s, .40625, .375, blue, pin),
    lozenge(3.75, 3.875 * s, .25, .4375, glint),
    spur(4.375, .3125, .234375, .25, satin),
    spur(4.8125, .3125, .125, .15625, glint),
    spur(5.25, .1875, .0625, .09375, glint),
    lozenge(3.75, 5.4375 * s, .0625, .0625, glint),
  )
}

// The angle is measured at the right end of each feather. Offset the
// raised silver edges slightly in depth to keep their faces clear.
function wing(s) {
  const pieces = []
  const rib = (x, y, length, width, depth, angle, skin) => pieces.push(
    block([x - length, s * y - width / 2, -depth], [x, s * y + width / 2, depth],
      skin, {}, [x, s * y, 0], angle * s))
  rib(3.6875, .75, 3.375, 1.125, .625, -45, black)
  rib(3.875, 1.125, 3.25, .25, .6875, -45, glint)
  rib(3.375, .9375, 2.375, .1875, .71875, -45, iron)
  pieces.push(lozenge(2.625, 1.9375 * s, .5, .8125, brass, nut))
  if (s > 0) {
    // The long wing curls back almost to the pommel.
    rib(1.625, 2.9375, 1.9375, 1, .5625, -22.5, blue)
    rib(.125, 3.5625, 2, 1, .546875, 0, blue)
    rib(1.625, 3.4375, 1.8125, .3125, .65625, -22.5, glint)
    rib(.0625, 4.125, 1.9375, .3125, .59375, 0, glint)
    rib(-1.625, 3.625, 1.8125, .875, .5, 22.5, blue)
    rib(-1.8125, 4.125, 1.8125, .3125, .5625, 22.5, glint)
    rib(-3, 3.3125, 1.75, .75, .4375, 45, iron)
    rib(-3.4375, 3.4375, 1.625, .25, .515625, 45, glint)
    rib(-4, 2.4375, .9375, .4375, .34375, 45, satin)
    rib(-4.5, 2.375, .875, .1875, .375, 45, glint)
    rib(-5, 1.8125, .625, .125, .25, 45, glint)
    // A pointed crest sweeps back over the bearing and leaves a split tip.
    rib(2.75, 2.25, 2.6875, .5, .53125, -45, iron)
    rib(1, 4.0625, 1.375, .5, .515625, -22.5, iron)
    rib(.875, 4.3125, 1.3125, .1875, .5625, -22.5, edge)
    rib(-.25, 4.625, 1.3125, .3125, .40625, 0, iron)
    rib(-1.3125, 4.6875, 1, .15625, .28125, 0, edge)
    rib(-2.125, 4.625, .625, .09375, .1875, 22.5, glint)
    // A second swept ridge breaks the silhouette on the inside of the bow.
    rib(2.4375, 1.75, 2.625, .6875, .5, -22.5, black)
    rib(1.8125, 2.25, 2.125, .25, .59375, -22.5, satin)
    rib(.1875, 2.75, 1.875, .5, .4375, 0, black)
    rib(-.0625, 3, 1.6875, .1875, .5625, 0, edge)
    rib(-1.375, 2.875, 1.5625, .375, .375, 22.5, iron)
    rib(-2.4375, 2.5625, 1.0625, .125, .25, 22.5, glint)
  } else {
    // Two shorter spurs leave the heel of the hand open.
    rib(1.6875, 2.9375, 2.0625, 1.0625, .5625, -22.5, blue)
    rib(1.625, 3.4375, 1.9375, .3125, .65625, -22.5, glint)
    rib(0, 3.75, 1.125, .75, .5, 0, blue)
    rib(0, 4.1875, 1.0625, .25, .59375, 0, glint)
    rib(-1, 3.875, 1.0625, .5, .375, 22.5, iron)
    rib(-1, 4.1875, 1, .1875, .4375, 22.5, glint)
    rib(-1.75, 3.8125, .9375, .125, .28125, 22.5, glint)
    rib(2.5, 1.6875, 3.375, .5625, .4375, -22.5, blue)
    rib(1.9375, 2, 2.875, .1875, .59375, -22.5, edge)
    rib(-.6875, 3, .875, .125, .25, 0, glint)
  }
  return pieces
}

const foil = [
  ring(5.625, 10.75, .5, edge),
  ring(10.75, 17.25, .375, edge),
  ring(17.25, 22.5, .25, edge),
  ring(22.5, 25.25, .15625, glint),
  ring(25.25, 26.25, .0625, glint),
  block([6.5, -.375, -.5625], [10.75, .0625, .5625], iron),
  block([10.75, -.3125, -.4375], [17.25, 0, .4375], iron),
]
bake({ steel, foil, upper: wing(1), lower: wing(-1), gem }, {
  gui: pose([12, 198, 137], [0, 0, 0], .61),
  fixed: pose([0, 0, 41], [0, 0, 0], .592),
  ground: pose([0, 0, 26], [0, 2, 0], .426),
  third: pose([0, 90, 75], [0, 7, -4], .92),
  first: pose([0, 64, 68], [0, 2.5, 0], .85),
})
