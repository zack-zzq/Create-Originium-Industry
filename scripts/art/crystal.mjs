import { crystal, ramp, sprite } from './swatches.mjs'
import { box, face, path } from './workshop.mjs'
import { saveJSON, saveModel } from './assets.mjs'

// Hand-cut planes share a low-contrast grey edge. Most of the wall is
// inert. Sparse rusty inclusions and lit, branching roots are separate.
const matrix = { ...crystal, ...ramp('012345678', '201b23 2d2931 3a343b 443e46 504a51 5b575e 69646b 79747a 949095') }
const facets = [
  [
    '2444321665432123',
    '2443215576432233',
    '1223143555531342',
    '3231322344414575',
    '4421323211246554',
    '6541322144224544',
    '5543165334323421',
    '3442165333321112',
    '3221464433215476',
    '2214333321476565',
    '1334332145366543',
    '4253321115443332',
    '3143323452322121',
    '5343245654321233',
    '5442565544323443',
    '3312444321323343',
  ],
  [
    '3323212443332134',
    '3321224455542253',
    '3211577655431233',
    '2114556443313233',
    '1355534433223512',
    '1545444332114421',
    '2343323221465432',
    '3221122145766544',
    '3322133256664443',
    '2554321364444342',
    '4644432232333323',
    '4422322213222145',
    '4211445321114654',
    '1123554321566443',
    '2234543224454322',
    '4355532323432233',
  ],
  [
    '2333331553322324',
    '4112344644543213',
    '5521223323432145',
    '6421333122123554',
    '2214543211555443',
    '1146543213654332',
    '4455443255543321',
    '5354342254433213',
    '3423322113221355',
    '2322112331115775',
    '2114645432135542',
    '1356765442434321',
    '3355544432243213',
    '5344333121122334',
    '3332331454432344',
    '3212113555442332',
  ],
]
const seams = [
  [
    '..........1.....',
    '.........11...11',
    '..11.....10..1a.',
    '...11....1a01b1.',
    '....111.10bc11..',
    '1....0b01cd01...',
    '10a1.1caef011...',
    '..11abedfe10....',
    '....1acfdb11....',
    '...11bd10acb11..',
    '...1cb1..11ab01.',
    '..1a11.....10.11',
    '.1a1........1...',
    '110........11...',
    '.1........1.....',
    '................',
  ],
  [
    '....01..........',
    '.....1.......1..',
    '.....10....110..',
    '11...1b1..101...',
    '.011..1b10b11...',
    '..10011cbcd1...1',
    '....01bffea01.11',
    '....0adfc100bb1.',
    '...1bcde011101..',
    '11adc10c1.......',
    '.10a11.0ca1.....',
    '1011...1bc01....',
    '1.....01a1cb1...',
    '.....11....011..',
    '......1.....1a1.',
    '.............11.',
  ],
  [
    '.............1..',
    '.11........110..',
    '..1.......1b1...',
    '..110....10a1...',
    '...10abb11b1....',
    '...a11bced01.111',
    '..10..1efcabca0.',
    '..1..1bfda1111..',
    '....10dc011..1..',
    '..01ac110b1.....',
    '.1ab01..1da1....',
    '1111....0b1011..',
    '1..1....11...01.',
    '..1......1....10',
    '..........1....1',
    '................',
  ],
]
function lining(name, budding) {
  const variants = []
  for (let i = 0; i < (budding ? 3 : 4); i++) {
    const id = name + (i ? '_' + i : '')
    const model = 'create_originium_industry:block/' + id
    const tile = sprite(facets[i % facets.length], matrix)
    if (budding) tile.put(sprite(seams[i], matrix))
    if (i === 3) tile.sprite(6, 7, ['....1a', '..1bc1', '.1ab1.', 'a11...'], matrix)
    tile.save('block/' + id)
    saveJSON('models/block/' + id, { parent: 'minecraft:block/cube_all', textures: { all: model } })
    if (i === 0) saveJSON('models/item/' + name, { parent: model })
    // Turn some of the cleavages upside down so vertical walls also vary.
    for (const y of [0, 90, 180, 270])
      variants.push({ model, x: y >= 180 ? 180 : 0, y, weight: i === 3 ? 1 : 3 })
  }
  saveModel('blockstates/' + name, { variants: { '': variants } })
}

lining('originium_matrix', false)
lining('budding_originium', true)

// A 4-pixel vertical prism, two narrower faces, a root and a polished
// tip. A single atlas feeds all four sizes, including end-on views.
sprite([
  '6765467557656765',
  '7653575336544543',
  '6543654234435433',
  '5432653244324322',
  '5432543243323321',
  '5432532233214221',
  '4431432243213211',
  '4422431232a13211',
  '432143213ab13321',
  '332132a21bc1a2a1',
  '332a2bc1cd2abc11',
  '22bced121a1ed111',
  '1cd11aacb1db1221',
  '15222111111a4332',
  '2111212232223232',
  '1111111111111111',
], crystal).save('block/originium_facets')

function spires(stage) {
  const pieces = []
  const uv = (x, y, w, h) => face('facets', [x, y, x + w, y + h])
  function prism(x, z, w, h, axis = 'y', angle = 0, column = 0) {
    const tilt = angle ? { origin: [x, 0, z], axis, angle } : undefined
    const tip = h > 8 ? 2 : 1
    const shoulder = h > 5 ? 2 : 1
    const body = h - tip - shoulder
    const start = angle ? -0.55 : 0
    function layer(width, low, high, v, cap, glow = false) {
      const d = width / 2
      const side = u => uv(u, v, width, Math.round(high - Math.max(0, low)))
      const part = box([x - d, low, z - d], [x + d, high, z + d], side(column), {
        east: side(4), west: side(8),
        up: cap == null ? null : uv(cap, cap === 0 ? 0 : 1, width, width),
        down: null,
      }, tilt)
      if (glow) part.neoforge_data = { block_light: 10 }
      pieces.push(part)
    }
    // The warm seam stays visible in deep caves. The pale tip still picks
    // up the light of the room, and adjacent layers share no hidden faces.
    const seam = Math.min(body, 4)
    layer(w, start, seam, 14 - seam, seam === body ? 12 : null, true)
    if (seam < body) layer(w, seam, body, 14 - body, 12)
    const point = Math.max(1, w - 2)
    layer(w - 1, body, h - tip, 2, point === w - 1 ? null : 4)
    layer(point, h - tip, h, 0, 0)
  }

  const heights = [5, 8, 11, 13]
  const h = heights[stage]
  const width = stage < 2 ? 3 : 4
  prism(8, 7.8, width, h)
  prism(6.7, 9, stage ? 3 : 2, [3, 5, 7, 9][stage], 'z', 22.5, 4)
  if (stage > 0) prism(9.5, 8.7, stage === 1 ? 2 : 3, h - 3, 'z', -22.5, 8)
  if (stage > 1) prism(8.4, 6.1, 3, h - 4, 'x', -22.5, 4)
  if (stage > 2) prism(7.7, 9.8, 3, 6, 'x', 22.5, 8)
  return pieces
}

// The central spire matches the selection height. Each successive stage
// adds a face or a side crystal. The base stays rooted at the same texel.
function growth(name, stage, rows) {
  const model = 'create_originium_industry:block/' + name
  sprite([...Array(16 - rows.length).fill('................'), ...rows], crystal).save('block/' + name)
  saveModel('models/block/' + name, {
    parent: 'minecraft:block/block',
    textures: { particle: model, facets: path('originium_facets') },
    elements: spires(stage),
  })
  saveJSON('models/item/' + name, { parent: 'minecraft:item/generated', textures: { layer0: model } })
  saveModel('blockstates/' + name, {
    variants: {
      'facing=up': { model },
      'facing=down': { model, x: 180 },
      'facing=north': { model, x: 90 },
      'facing=east': { model, x: 90, y: 90 },
      'facing=south': { model, x: 90, y: 180 },
      'facing=west': { model, x: 90, y: 270 },
    },
  })
}

growth('small_originium_bud', 0, [
  '.......6........',
  '......753.......',
  '.....6532.6.....',
  '....64ec143.....',
  '....122a1111....',
])
growth('medium_originium_bud', 1, [
  '.......6........',
  '......754.......',
  '.....76543......',
  '...6.65432.6....',
  '...543431264....',
  '....32acd432....',
  '...21bdc2b21....',
  '....11111111....',
])
growth('large_originium_bud', 2, [
  '.......6........',
  '......754.......',
  '.....76543......',
  '.....655432.....',
  '..65.654322..6..',
  '..754354322.75..',
  '..454343212653..',
  '...343332a542...',
  '...232bed32b2...',
  '....2ac211c22...',
  '...1111111111...',
])
growth('originium_crystal_cluster', 3, [
  '.......5........',
  '......764.......',
  '.....76543......',
  '.6...655433.....',
  '.753.654323...5.',
  '.6543544322.674.',
  '.45434332206542.',
  '..34333321a5432.',
  '..34322aba3432..',
  '...32aecd322b2..',
  '...2acdb22ac2...',
  '..221a211bc22...',
  '..11111111111...',
])
