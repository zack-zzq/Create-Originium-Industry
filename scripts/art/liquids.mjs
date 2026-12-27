import { Tile, TAU, mod, clamp, rng } from './pixel.mjs'
import { ramp, sprite, workshop } from './swatches.mjs'

// A six-colour ramp for each liquid, from the shadow under the rim to the reflection.
// Distinguish similar melts by their spill patterns as well as hue.
const fluids = [
  ['molten_originium', '4a261c 762e1f a03c20 c85322 e8833a ffb953', [
    '....cddedc......',
    '...cbdefedcbb...',
    '...aaccdcbdda...',
    '....abccba......',
    '.....acb........',
    '......b.........',
  ]],
  ['filtered_molten_originium', '813617 a84c19 d56b21 e88a27 feb53c ffd379', [
    '....deffedc.....',
    '...cdeedefeec...',
    '...bbcddeeedd...',
    '.......bcddba...',
    '.........bcba...',
    '.........ac.....',
    '..........b.....',
  ]],
  ['purest_molten_originium', '99521f bf7224 df9428 f4b436 ffda58 fff2ae', [
    '.....deffed.....',
    '...ceffeffeed...',
    '...bcccdddefe...',
    '.....bc..bcd....',
    '.....ab...b.....',
  ]],
  ['cultured_originium', '1f4a33 30643c 51864a 71a24f 99c568 c3df87', [
    '.....deddec.....',
    '...ceecffdedc...',
    '...bbcdcdeccb...',
    '....bcd.........',
    '.....b..........',
  ]],
  ['originium_catalyst', '423362 5f4789 7860ab 9375c1 b391d7 eacaff', [
    '.....ddddde.....',
    '...cdefedfeed...',
    '...bcccccdedb...',
    '........bca.....',
  ]],
  ['originium_coolant', '0f4251 15667a 258998 3da8b4 6bc9d3 b6eced', [
    '.....deeeed.....',
    '...cdefeeddec...',
    '...bccdeeedcb...',
    '......adb.......',
    '......bc........',
  ]],
  ['hot_water', '354f7e 4f76a3 6696bb 84b6d5 a9d4e7 ddf5fa', [
    '.....deeded.....',
    '...ceefedefec...',
    '...bccdddcdcb...',
    '....a.....b.....',
  ]],
  ['reactor_condensate', '74411e 995722 b37933 dca34b f2ce7b ffe6a9', null],
]

function bucket(name, surface, colours) {
  const can = sprite([
    '................',
    '.....000000.....',
    '...0066655400...',
    '..064222222340..',
    '..031111111120..',
    '..012222233420..',
    '..014445678730..',
    '..014445678730..',
    '..013445677630..',
    '..012345677620..',
    '...0134567650...',
    '...0234556640...',
    '...0223455530...',
    '....02234320....',
    '.....000000.....',
    '................',
  ]).sprite(0, 2, surface, colours)
  if (name === 'hot_water') can.sprite(5, 0, ['.f..e', '..e.f', '.e...'], colours)
  if (name === 'cultured_originium') can.sprite(4, 1, ['.c....e', '.d...cb'], colours)
  if (name === 'molten_originium') can.dot(6, 3, workshop[1]).dot(10, 4, workshop[2])
  can.save('item/' + name + '_bucket')
}

// Tileable waves on the 16px grid. Minecraft samples only half the flowing texture
// on a block face, so repeat a whole period twice in each direction there.
function frame(family, f, flow, shades) {
  const phase = TAU * f / 16
  const random = rng(365 + family * 175)
  const specks = Array.from({ length: 6 }, () => [random() * 16, random() * 16, random() * TAU])
  const { sin, cos } = Math
  const frame = new Tile(16).map((x, j) => {
    const y = mod(j - (flow ? f : 0), 16)
    const u = x * TAU / 16 + family * 2
    const v = y * TAU / 16 + family * 0.42
    const a = sin(u + v - phase) + 0.65 * cos(2 * v - phase)
    const b = cos(2 * u - v + phase) + sin(u + v + phase)
    const ribbon = flow
      ? sin(3 * u + a * 0.3) + 0.75 * cos(2 * u - b * 0.33) + 0.36 * a
      : sin(u + 2 * v + b * 0.65) + cos(2 * u - v + a * 0.7) + 0.58 * sin(4 * v - u + phase)
    let shade = (family < 3 ? 2.36 + 0.33 * family : 2.48) + 0.69 * ribbon + 0.24 * b
    if (family < 3 && Math.abs(ribbon + 0.25) < 0.31) shade += 1
    for (const [sx, sy, angle] of specks) {
      const dx = mod(x - sx + 8 + 0.47 * sin(angle + phase), 16) - 8
      const dy = mod(y - sy + 8 + 0.65 * cos(angle - phase), 16) - 8
      const radius = 0.8 + 0.38 * sin(angle + phase)
      if (dx * dx + dy * dy < radius * radius) {
        if (family === 0) return dx + dy < 0 ? workshop[2] : shades[0]
        if (family === 3 || family === 6) return shades[dx + dy < 0 ? 5 : 2]
        return shades[dx + dy < 0 ? 5 : 4]
      }
    }
    return shades[clamp(Math.round(shade), 1, 5)]
  })
  return flow ? new Tile(32).put(frame).put(frame, 16).put(frame, 0, 16).put(frame, 16, 16) : frame
}

for (const [family, [name, hex, surface]] of fluids.entries()) {
  const colours = ramp('abcdef', hex)
  if (surface) bucket(name, surface, colours)
  for (const flow of [true, false]) {
    const size = flow ? 32 : 16
    const sheet = new Tile(size, size * 16)
    for (let f = 0; f < 16; f++) sheet.put(frame(family, f, flow, Object.values(colours)), 0, f * size)
    sheet.save('fluid/' + name + (flow ? '_flow' : '_still'), flow ? 2 : 3)
  }
}
