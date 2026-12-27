import { armoury, pose } from './armoury.mjs'

// A diving bell's blue steel, a brass winding gear, and the pale edge of a
// heavy axe. Two copper relief pistons protect the sides of the gear case.
const { block, bake, leather, brass, copper, iron, edge, blue, nut, slot, pin, glass, lens } =
  armoury('aegir_tidesplitter', [13, 0, 0], '123956 136988 1aabcc 65e5f0 d6fffb')
const gold = { ...brass, uv: [4, 0, 8, 4] }
const cap = texture => ({ east: texture, west: texture })
const sides = texture => ({ north: texture, south: texture })
const shaft = (x, end, r, skin, tip = pin) =>
  block([x, -r, -r], [end, r, r], { ...skin, rotation: 90 }, cap(tip))
const steel = [
  // The counterweight is a square brass socket with a blue sight glass.
  shaft(-8, -7.375, .875, brass, lens),
  shaft(-7.375, -5.75, 1.5, blue, nut),
  block([-7, -.75, -1.625], [-5.875, .75, 1.625], iron, sides(lens)),
  shaft(-5.75, -5, 1.25, brass),
  shaft(-5, 0, 1, leather),
  shaft(0, 5, 1, leather),
  shaft(-.375, .375, 1.125, iron),
  shaft(4.625, 5.375, 1.25, brass),
  shaft(5.375, 6.625, 1.875, iron),
  // Two rows of light steel flank a dark spine with a deep sight channel.
  block([9, -2.75, -.875], [29.25, 2.75, .875], iron),
  block([11.5, -2.5, -1], [29.125, 2.5, 1], blue),
  block([11, -1.25, -1.25], [27.25, 1.25, 1.25], blue, sides(slot)),
  block([27.25, -1.875, -1.0625], [30, 1.875, 1.0625], blue),
  block([30, -1.875, -.875], [31.375, 1.875, .875], iron),
  block([31.375, -1.25, -.875], [32.75, 1.25, .875], iron),
  block([32.75, -.875, -.6875], [33.5, .875, .6875], edge),
  block([33.5, -.5, -.625], [34.25, .5, .625], edge),
  block([13.125, -2.375, -1.375], [14.125, 2.375, 1.375], brass),
  block([26.5, -1.625, -1.375], [27.25, 1.625, 1.375], brass),
]
const guard = []
for (const s of [-1, 1]) {
  // Mirror the honed edges and the piston rails about the blade.
  const rail = (x, y, end, h, r, skin, face, angle = 0) => block(
    [x, s * y - h / 2, -r], [end, s * y + h / 2, r], skin, face, [x, s * y, 0], angle * s)
  steel.push(
    rail(11.75, 2.875, 20.25, 1.25, 1.0625, edge),
    rail(20.25, 2.875, 27.5, 1.25, 1.0625, edge),
    rail(13.75, 3.625, 24.875, .5, .75, iron),
    rail(27.25, 2.9375, 34, 1.125, 1, edge, {}, -22.5),
    rail(15, 1.875, 25.5, .5, 1.125, iron),
    rail(6.375, 2.125, 9.625, 1.5, 1.1875, blue, {}, 45),
    rail(10.625, 4.5, 14.5, 1.375, 1.125, blue, {}, -22.5),
    rail(5.75, 4.625, 11, 1.25, .8125, iron, cap(pin)),
    rail(5, 4.625, 6.25, 2, 1.0625, brass, cap(nut)),
  )
  guard.push(
    rail(8.625, 4.625, 11.625, 1.75, 1.0625, copper),
    rail(10.875, 4.625, 12.125, 2, 1.1875, iron, cap(nut)),
    rail(8.25, 4.625, 8.875, 2, 1.1875, brass),
  )
}

// Layer the hub in half-pixel steps. The toothed brass rim winds around the
// stationary inspection glass as attack strength returns.
const hub = (r, depth, material, angle = 0, faces = {}) =>
  block([8.75 - r, -r, -depth], [8.75 + r, r, depth], material, faces, [8.75, 0, 0], angle)
steel.push(hub(2.875, 1.5, iron, 45), hub(3.25, 1.5625, blue))
const gear = [hub(2.25, 1.875, gold), hub(2.25, 1.8125, gold, 45)]
for (const angle of [0, 45]) {
  for (const [x, y] of [[3.75, .75], [.75, 3.75]]) {
    gear.push(block([8.75 - x, -y, -1.75], [8.75 + x, y, 1.75],
      gold, sides(gold), [8.75, 0, 0], angle))
  }
}
steel.push(hub(1.625, 2, iron, 45, sides(pin)), hub(1.375, 2.125, blue))
const sapphire = [hub(1, 2.25, iron, 0, sides(lens))]
const pieces = { steel, guard, gear, sapphire }
for (let i = 0; i < 3; i++) {
  const x = 15 + 3.875 * i
  pieces['tide_' + i] = [
    block([x, -.8125, -1.4375], [x + 2.25, .8125, 1.4375], blue, sides(glass)),
    block([x + 2.25, -.4375, -1.4375], [x + 2.875, .4375, 1.4375], blue, sides(glass)),
  ]
}

bake(pieces, {
  gui: pose([12, 198, 137], [0, 0, 0], .472),
  fixed: pose([0, 0, 41], [0, 0, 0], .46),
  ground: pose([0, 0, 30], [0, 3, 0], .306),
  third: pose([0, 90, 75], [0, 8.8, -4], .85),
  first: pose([0, 64, 68], [0, 3, 0], .72),
})
