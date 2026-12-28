import { armoury, pose } from './armoury.mjs'

// AG02. The pressure cylinder opens two pairs of opposing sickles. The chain
// is strung between a stern shackle and the capstan, clear of both grips.
const { block, bake, leather, brass, copper, iron, edge, blue, nut, slot, pin, glass, lens } =
  armoury('aegir_whalefall', [11, 0, 0], '491c2b 972539 d43d49 ff8179 fff0d6')
const cap = texture => ({ west: texture, east: texture })
const cheeks = texture => ({ north: texture, south: texture })
const gold = { ...brass, uv: [4, 0, 8, 4] }
const stock = (a, b, r, material, tip = pin) =>
  block([a, -r, -r], [b, r, r], { ...material, rotation: 90 }, cap(tip))
const pivot = (x, r, z, metal, angle, face) => block([x - r, -r, -z], [x + r, r, z], metal,
  face ? cheeks(face) : {}, [x, 0, 0], angle)
const heel = [
  stock(-7.25, -6.625, 1.375, blue), stock(-6.625, -5.625, 1.625, brass), stock(-5.625, -5, 1.25, iron),
  stock(-5.5, -3, .875, iron),
]
const steel = [
  stock(-4.5, 0, 1, leather), stock(0, 5, 1, leather), stock(-.375, .375, 1.125, copper),
  stock(4.875, 5.875, 1.375, brass), stock(5.875, 10.75, 1.4375, iron),
  stock(10.75, 11.625, 1.875, copper), stock(11.625, 17.75, 1.125, blue),
  stock(17.75, 18.625, 1.5, brass), stock(18.625, 24.875, 1.125, iron), stock(22, 23.25, 1.625, copper),
  pivot(8.5, 2.125, 1.5625, blue, 45), pivot(8.5, 1.375, 2.25, iron, 45, pin),
  stock(23, 27.5, 2.0625, blue), stock(24.375, 26.75, 2.25, brass, nut),
  stock(27.5, 29.125, 1.8125, iron), stock(29.125, 30.5, 1.375, blue, lens),
  stock(30.5, 31.875, .9375, edge), stock(31.875, 33, .5625, edge),
]
const ring = []
// Hollow eight-tooth astrolabe at the heel. Straight rails alternate with 45° facets.
for (const a of [0, 45]) {
  for (const s of [-1, 1]) {
    const cog = (x, y, w, h, d, mat) =>
      block([-9.625 + x - w / 2, y - h / 2, -d], [-9.625 + x + w / 2, y + h / 2, d],
        mat, {}, [-9.625, 0, 0], a)
    ring.push(cog(0, s * 2.5, 2.7, .875, .5, gold), cog(s * 2.5, 0, .875, 2.7, .5, brass),
      cog(0, s * 3.25, .625, 1, .4375, brass), cog(s * 3.0625, 0, .625, .625, .4375, brass))
  }
}

const gauge = [pivot(8.5, .875, 2.375, iron, 0, lens)]
const drum = [pivot(8.5, 2, 1.875, copper, 45), pivot(8.5, 2.25, 1.9375, gold)]
for (const angle of [0, 45]) {
  for (const [x, y] of [[.6875, 3.25], [3.25, .6875]]) {
    drum.push(block([8.5 - x, -y, -1.75], [8.5 + x, y, 1.75], brass, {}, [8.5, 0, 0], angle))
  }
}
const piston = []
for (const s of [1, -1]) {
  const rail = (x, y, w, h, r, material, angle = 0, face) =>
    block([x, s * y - h / 2, -r], [x + w, s * y + h / 2, r], material, face ? cheeks(face) : {},
      [x, s * y, 0], s * angle)
  steel.push(rail(11.25, 1.4375, 5, .875, .875, copper), rail(15.5, 1.4375, 1, 1.25, 1, brass),
    rail(11.5, .875, 1.625, .875, 1.25, brass, 22.5), rail(20.875, 1.5, 2.625, 1.375, 1.1875, blue, 22.5))
  heel.push(rail(-6.5, 2, .875, 2, .6875, iron), rail(-6.75, 3, 1.375, 1.25, .8125, blue, 0, pin),
    rail(-6.5, 4, .875, 1.125, .625, iron, 0, glass), rail(-6.25, 4.875, .375, .625, .375, edge))
  piston.push(rail(14.25, 1.4375, 7, .625, .625, edge), rail(20, 1.4375, 1.125, 1, .875, copper))
}
for (let i = 0; i < 3; i++) {
  const x = 12.25 + i * 1.75
  gauge.push(block([x, -.5, -1.1875], [x + 1.125, .5, 1.1875], blue, cheeks(i === 2 ? glass : slot)))
}

function fluke(s, lateral) {
  const map = (x, y, z) => lateral ? [x, z, y] : [x, y, z]
  const rib = (x, y, w, h, r, material, angle = 0, face) =>
    block(map(x, s * y - h / 2, -r), map(x + w, s * y + h / 2, r), material,
      face ? lateral ? { up: face, down: face } : cheeks(face) : {},
      map(x, s * y, 0), (lateral ? -s : s) * angle, lateral ? 'y' : 'z')
  return [
    rib(23.5, 2.75, 3.875, 2.5, 1.4375, blue),
    rib(24.625, 3.125, 4.125, 2.625, 1.0625, blue, 45),
    rib(22.125, 5.875, 4.875, 2.5, 1, blue, -22.5),
    rib(21.875, 6.4375, 5.875, 1.4375, 1.1875, iron, -22.5),
    rib(25.75, 3.25, 4.625, 1.875, 1.1875, iron, 22.5),
    rib(26.375, 4.25, 4.75, 1.1875, .84375, edge, 22.5),
    rib(30.25, 5.5625, 1.9375, .75, .5625, edge, 45),
    rib(22.5, 7.125, 5.5, 1.125, .875, edge, -22.5),
    rib(18.75, 6.875, 4.75, 1.875, .875, iron, -22.5),
    rib(18.75, 7.375, 4.625, .9375, .875, edge),
    rib(16.375, 6.125, 3.625, 1.25, .75, edge, 22.5),
    rib(15.125, 5.3125, 2.3125, .6875, .5, edge, 22.5),
    rib(24.625, 3.125, 1.875, 1.875, 1.5625, brass, 0, pin),
    rib(24.125, 2.375, 1.75, 1.125, 1.5, blue, 45, lens),
  ]
}
const cable = []
// An alternating line of flat links and edge-on links. Flattening the catenary
// takes up the loose section while the capstan turns.
for (let i = 0; i <= 8; i++) {
  const x = -5.25 + i * 1.75
  const y = -3.25 - 3.5 * Math.sin(Math.PI * i / 8)
  const a = Math.sign(i - 4) * (Math.abs(i - 4) >= 3 ? 45 : Math.abs(i - 4) === 2 ? 22.5 : 0)
  const link = (u, v, w, h, d, mat) => block([x + u - w / 2, y + v - h / 2, 1.25 - d],
    [x + u + w / 2, y + v + h / 2, 1.25 + d], mat, {}, [x, y, 1.25], a)
  if (i % 2) cable.push(link(0, 0, 2.875, .5625, .75, iron))
  else cable.push(link(0, .5, 2.375, .44, .3125, iron), link(0, -.5, 2.375, .44, .3125, blue),
    link(-1.0625, 0, .4375, .8125, .375, blue), link(1.0625, 0, .4375, .8125, .375, iron))
}
steel.push(block([7.875, -3.75, .875], [9, -2, 1.875], copper, cheeks(pin)))
heel.push(block([-6.5, -3.75, .5], [-5.5, -2.625, 1.625], brass, cheeks(pin)))
bake({ steel, upper: fluke(1, false), lower: fluke(-1, false), port: fluke(1, true),
  starboard: fluke(-1, true), piston, drum, gauge, cable, heel, ring }, {
  gui: pose([21, 207, 136], [.25, -.36, 0], .429),
  fixed: pose([12, 8, 45], [0, 0, 0], .4375),
  ground: pose([0, 0, 24], [0, 3, 0], .295),
  third: pose([0, 90, 75], [0, 8.2, -4], .85),
  first: pose([0, 64, 68], [0, 3, 0], .71),
})
