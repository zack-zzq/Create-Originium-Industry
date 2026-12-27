import { armoury, pose } from './armoury.mjs'
import { face } from './workshop.mjs'

// Grip at the origin. The two brass pivots at -3.5 carry the entire cage.
const name = 'inquisition_lantern'
const { block, bake, leather, brass, copper, iron, edge, blue, nut, pin, glass, lens } =
  armoury(name, [0, -6.25, 0], '641937 9e3555 dd617b ffa3ad fff0dc')
const black = face('skin', [8, 11, 12, 12])
const bright = face('skin', [6, 13, 7, 14])
const white = face('skin', [2, 14, 3, 15])
const silver = face('skin', [2, 8, 6, 10])
const trim = face('skin', [0, 10, 7, 11])
const band = (radius, b, t, skin, detail = {}) =>
  block([-radius, b, -radius], [radius, t, radius], skin, detail)
const steel = [
  block([-1.875, -.1875, -.1875], [1.875, .1875, .1875], iron),
  block([-1.3125, -.3125, -.3125], [1.3125, .3125, .3125], leather),
  block([-.4375, -.4375, -.375], [.4375, .4375, .375], brass, { north: pin, south: pin }, [0, 0, 0], 45),
]
const frame = [
  band(1.1875, -2.9375, -2.4375, black, { up: nut }),
  band(1.875, -3.375, -2.875, blue, { up: iron }),
  band(2.375, -4.5, -3.3125, blue),
  band(2.5, -3.75, -3.4375, trim),
  band(2.875, -5.125, -4.5, black, { up: iron }),
  band(2.625, -5.375, -5.0625, copper),
  band(2.625, -10.875, -10.5, copper),
  band(2.9375, -11.4375, -10.875, black, { up: iron }),
  band(2.625, -12.3125, -11.4375, blue),
  band(2.6875, -12.625, -12.25, trim),
  band(2.25, -13, -12.5625, black, { down: nut }),
]
const panes = [band(2.0625, -10.5625, -5.3125, glass)]
const flame = []
for (const s of [1, -1]) {
  const x = 2.875 * s
  const bend = 2.3125 * s
  steel.push(
    block([bend - .8125, -.75, -.1875], [bend + .8125, -.375, .1875], iron, {}, [bend, -.5625, 0], -45 * s),
    block([x - .1875, -3.5, -.1875], [x + .1875, -1.125, .1875], iron),
    block([x - .375, -2.5, -.34375], [x + .375, -1.75, .34375], edge, { north: pin, south: pin }, [x, -2.125, 0], 45),
    block([x - .375, -3.9375, -.4375], [x + .375, -3.0625, .4375], copper, { east: nut, west: nut }),
  )
  frame.push(block([2.5 * s - .5, -3.75, -.25], [2.5 * s + .5, -3.25, .25], brass))
  for (const z of [-2.3125, 2.3125]) {
    frame.push(block([2.3125 * s - .3125, -10.9375, z - .3125],
      [2.3125 * s + .3125, -5, z + .3125], black, { north: blue, east: blue }))
  }
  // The double diagonal grille is held above the glass on all four sides.
  for (const front of [true, false]) {
    const bar = (arr, u, v, w, h, d, depth, skin, angle = 0) => {
      const p = (a, b, c) => front ? [a, b, c] : [c, b, a]
      arr.push(block(p(u - w, v - h, d * s - depth), p(u + w, v + h, d * s + depth),
        skin, {}, p(u, v, d * s), angle, front ? 'z' : 'x'))
    }
    for (const dir of [1, -1]) {
      bar(frame, 0, -7.9375, 3.4375, .1875, 2.3125 + dir * .0625, .109375, black, dir * 45)
      for (const y of [-4.125, -11.8125]) {
        bar(frame, 1.5625 * dir, y, .3125, .125, y > -5 ? 2.40625 : 2.65625, .078125, iron, dir * 22.5)
      }
      bar(frame, dir * 1.125, -5.4375, .3125, .3125, 2.1875, .125, black, 45)
    }
    bar(frame, 0, -4, .4375, .4375, 2.40625, .125, silver, 45)
    bar(frame, 0, -11.875, .4375, .4375, 2.6875, .125, silver, 45)
    bar(frame, 0, -11.875, .25, .25, 2.8125, .0625, lens, 45)
    // A bent, ivory wick shines through the cross braces.
    bar(flame, 0, -8.9375, .8125, .8125, 2.0875, .0625, bright, 45)
    bar(flame, -.25, -8.75, .4375, .78125, 2.13125, .0625, white, 22.5)
    bar(flame, .125, -7.5625, .34375, .8125, 2.15625, .0625, white, -45)
    bar(flame, .5, -6.6875, .21875, .5625, 2.10625, .0625, bright, 22.5)
  }
}
bake({ steel, frame, panes, flame }, {
  gui: pose([18, 27, 0], [0, 0, 0], 1.035),
  fixed: pose([0, 0, 0], [0, 0, 0], 1.08),
  ground: pose([0, 0, 0], [0, 3, 0], .75),
  third: pose([90, 0, 0], [0, -6, 0], 1),
  first: pose([0, 15, 0], [0, 5, 0], .95),
})
