import { armoury, pose } from './armoury.mjs'

// A deep-water salvage anchor. The hollow shackle, chain drum and two harpoon
// flukes remain readable in silhouette even with the bright parts switched off.
const { block, bake, leather, brass, copper, iron, edge, blue, nut, slot, pin, glass, lens } =
  armoury('aegir_whalefall', [11, 0, 0], '0b3e4e 167381 12aaa6 56e7cf dcffed')
const cap = texture => ({ west: texture, east: texture })
const cheeks = texture => ({ north: texture, south: texture })
const long = material => ({ ...material, rotation: 90 })
const gold = { ...brass, uv: [4, 0, 8, 4] }
const stock = (a, b, r, material, tip = pin) => block([a, -r, -r], [b, r, r], long(material), cap(tip))
const pivot = (x, r, z, metal, angle, face) => block([x - r, -r, -z], [x + r, r, z], metal,
  face ? cheeks(face) : {}, [x, 0, 0], angle)
const steel = [
  // Split square shackle. A full gap between its rails keeps it from reading as a solid pommel.
  block([-11, -1.5, -.625], [-10, 1.5, .625], iron),
  block([-10, .625, -.6875], [-7.5, 1.5, .6875], iron),
  block([-10, -1.5, -.6875], [-7.5, -.625, .6875], iron),
  stock(-8, -7, 1.4375, blue),
  stock(-7, -6, 1.6875, brass),
  stock(-6, -5, 1.25, iron),
  stock(-5, 0, 1, leather),
  stock(0, 5, 1, leather),
  stock(-.375, .375, 1.125, copper),
  stock(4.875, 5.875, 1.375, brass),
  stock(5.875, 10.75, 1.4375, iron),
  stock(10.75, 11.625, 1.875, copper),
  stock(11.625, 17.75, 1.125, blue),
  stock(17.75, 18.625, 1.5, brass),
  stock(18.625, 24.875, 1.125, iron),
  stock(22, 23.25, 1.625, copper),
  // The jaws share a capped axle. Its pin stays fixed while the flukes open.
  pivot(8.5, 2.125, 1.5625, blue, 45),
  pivot(8.5, 1.375, 2.25, iron, 45, pin),
  pivot(25.5, 2.8125, 1.8125, blue, 45),
  pivot(25.5, 2.9375, 2, iron),
  pivot(25.5, 2.25, 2.25, brass, 45),
  pivot(25.5, 2, 2.4375, blue, 0, nut),
  stock(27.875, 30, 1.875, blue),
  stock(30, 31.25, 1.375, iron),
  stock(31.25, 32.25, 1.0625, edge),
  stock(32.25, 33.25, .6875, edge),
]
const gauge = [pivot(25.5, 1.125, 2.5, gold, 45, lens), pivot(8.5, .875, 2.375, iron, 0, lens)]
const drum = [pivot(8.5, 2, 1.875, copper, 45), pivot(8.5, 2.25, 1.9375, gold)]
for (const angle of [0, 45]) {
  for (const [x, y] of [[.6875, 3.25], [3.25, .6875]]) {
    drum.push(block([8.5 - x, -y, -1.75], [8.5 + x, y, 1.75], brass, {}, [8.5, 0, 0], angle))
  }
}
const piston = []
function fluke(s) {
  const rail = (x, y, w, h, r, material, angle = 0, face) =>
    block([x, s * y - h / 2, -r], [x + w, s * y + h / 2, r], material, face ? cheeks(face) : {},
      [x, s * y, 0], s * angle)
  // Two copper ram housings flank a blue steel spine. Bright rods disappear under the cuffs.
  steel.push(
    rail(11.25, 1.4375, 5, .875, .875, copper),
    rail(15.5, 1.4375, 1, 1.25, 1, brass),
    rail(11.5, .875, 1.625, .875, 1.25, brass, 22.5),
    rail(20.875, 1.5, 2.625, 1.375, 1.1875, blue, 22.5),
  )
  piston.push(rail(14.25, 1.4375, 7, .625, .625, edge), rail(20, 1.4375, 1.125, 1, .875, copper))
  // The inside edge is cut back, so the silhouette catches on the return stroke.
  return [
    rail(24, 2.1875, 3.25, 2.25, 1.5, blue),
    rail(25.125, 2.875, 4.5, 2.5, 1.375, iron, 45),
    rail(24, 3, 3.875, 2.125, 1.25, blue, 45),
    rail(26.5, 4.875, 2.1875, 1.375, 1.625, copper, 45),
    rail(26.5, 6.375, 3.125, 2.125, 1.375, iron, -22.5),
    rail(23.75, 7.5625, 4.5, 2.3125, 1.25, blue, -22.5),
    rail(21.625, 8.5, 5, 1.5, 1.375, iron, -22.5),
    rail(18.625, 8.4375, 5.5, 1.875, 1.1875, blue),
    rail(20.625, 9.75, 4.875, .875, .8125, edge, -22.5),
    rail(17.125, 9.1875, 4.5, 1.25, .875, edge),
    rail(15.75, 9.25, 1.5, .875, .625, edge),
    rail(14.875, 9.25, 1, .5, .4375, edge),
    rail(16.625, 8.9375, 5.125, 1.1875, .9375, iron, -22.5),
    rail(19.75, 7.25, 2.75, 1.25, 1, edge, -45),
    rail(21.625, 8.5, 1.125, 2.75, 1.4375, brass),
    rail(25.375, 6.75, 1.5, 1.5, 1.5625, brass, 0, pin),
    rail(23, 8.125, 1.8125, .75, 1.4375, slot, -22.5, glass),
  ]
}
const upper = fluke(1), lower = fluke(-1)
for (let i = 0; i < 3; i++) {
  const x = 12.25 + i * 1.75
  gauge.push(block([x, -.5, -1.1875], [x + 1.125, .5, 1.1875], blue, cheeks(glass)))
}
bake({ steel, upper, lower, piston, drum, gauge }, {
  gui: pose([13, 199, 136], [.3, -.45, 0], .441),
  fixed: pose([0, 0, 45], [0, 0, 0], .453),
  ground: pose([0, 0, 24], [0, 3, 0], .295),
  third: pose([0, 90, 75], [0, 8.2, -4], .85),
  first: pose([0, 64, 68], [0, 3, 0], .71),
})
