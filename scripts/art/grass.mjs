import { crystal, ramp, sprite } from './swatches.mjs'
import { box, path } from './workshop.mjs'
import { saveModel } from './assets.mjs'

// The surviving blades pick up the same biome tint as the surrounding lawn.
// Exposed earth, wilted margins and mineral roots keep their own colours.
const id = 'originium_contaminated_grass_block'
const blades = ramp('0123456', '686865 80807c 949493 a4a4a3 b3b3b4 c2c2c1 d3d3d0')
const earth = ramp('01234567', '493221 5c402d 6d4c36 805a41 91684c a47754 b58869 91847b')
const roots = { ...crystal, ...ramp('ABCD', '4b3a30 665239 8d793d aba64f') }
const texture = (suffix, pixels, colours) => sprite(pixels, colours).save('block/' + id + suffix)
texture('_top', [
  '2433325354213343',
  '5423454444124354',
  '3524335343344343',
  '3333244233345453',
  '2234523154233232',
  '3343412242311144',
  '3544132133221454',
  '4453432211112433',
  '3343232011223142',
  '2124223111224433',
  '2343324212135543',
  '4342123532432234',
  '3354222323433342',
  '2535441423435443',
  '4334434344353244',
  '3523353432244332',
], blades)
texture('_soil', [
  '3222344243353445',
  '1332111223311213',
  '0121102123221112',
  '2223211121210121',
  '2445322124323232',
  '5543231153345454',
  '2423323422123554',
  '3242453432212412',
  '3314552213452323',
  '2234332375432135',
  '4443214544222324',
  '4322233322245543',
  '5213132224334355',
  '3525421455212134',
  '4432213533214231',
  '2172333442335233',
], earth)
texture('_edge', [
  '3543343443232453',
  '3442325222334322',
  '1132312.22.42213',
  '..1.0...11...01.',
  '.........1......',
  ...Array(11).fill('................'),
], blades)
texture('_roots', [
  '.....1..........',
  '.....B1.....C...',
  '.C....1...C1...D',
  '..3...21..1.....',
  '...11..11b1...C.',
  '....2A213c211B..',
  '.D..B15a24d1....',
  '...A21ca1e5211..',
  '.11321be4c1B.211',
  'B..C12d5340.....',
  '....B12b111...C.',
  '....1.C12.1.....',
  '...a1...0.23....',
  '...2....1..C1...',
  '..A...D......2..',
  '.C..............',
], roots)
texture('_veins', [
  '...B....211C....',
  '..C...C11b1.....',
  '......3cc12.....',
  '....1a11311..C..',
  '....1.B12.1.....',
  '...1..13b..12...',
  '......1c....1...',
  '.....21.....2...',
  '.....b..........',
  '....1...........',
  ...Array(6).fill('................'),
], roots)

// Each layer only emits the faces it changes. Rotations keep the root
// pattern from lining up along a straight bank.
function surface(side, top, bottom, tint = false) {
  const element = box([0, 0, 0], [16, 16, 16], side, { up: top, down: bottom })
  for (const [dir, face] of Object.entries(element.faces)) {
    face.cullface = dir
    if (tint) face.tintindex = 0
  }
  return element
}
saveModel('models/block/' + id, {
  parent: 'minecraft:block/block',
  render_type: 'minecraft:cutout_mipped',
  textures: {
    particle: path(id + '_soil'),
    soil: path(id + '_soil'),
    top: path(id + '_top'),
    edge: path(id + '_edge'),
    roots: path(id + '_roots'),
    veins: path(id + '_veins'),
  },
  elements: [
    surface('soil', null, 'soil'),
    surface('edge', 'top', null, true),
    surface('veins', 'roots', null),
  ],
})
saveModel('models/item/' + id, { parent: path(id) })
saveModel('blockstates/' + id, {
  variants: { '': [0, 90, 180, 270].map(y => ({ model: path(id), y })) },
})
