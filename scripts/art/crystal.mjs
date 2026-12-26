import { savePng, add } from './assets.mjs'
const block = 'originium_crystal_cluster'
const palette = {
  '#': '110f19',
  o: '1b1924',
  d: '262733',
  n: '323642',
  s: '444b5a',
  a: '5b6572',
  t: '85909b',
  w: 'c1c2b4',
  m: '3e211f',
  r: '71301b',
  c: 'ae4518',
  g: 'e9741e',
  y: 'ffb538',
  h: 'ffdb76',
  i: 'fff3be',
}
// 4 bright, 4 dark, two 3-wide facets and 2-wide glint.
const atlas = [
  'tsan' + 'nad#' + 'as#' + 'dso' + 'ta',
  'adsa' + 'd#no' + 'snd' + 'no#' + 'an',
  'sdns' + 'dons' + 'nnd' + 'd#r' + 'dn',
  'sdnd' + 'odnm' + 'sdo' + 'm#c' + 'gs',
  'nddo' + '#orr' + 'arg' + 'ocg' + 'yc',
  'nmor' + 'ocga' + 'rco' + 'rgd' + 'gr',
  'sorg' + 'rgnd' + 'cg#' + 'co#' + 'co',
  'rgyr' + 'cmdo' + 'go#' + 'mo#' + 'mo',
  'gcmo' + '#od#' + 'ro#' + 'd#o' + 'od',
  'm#oo' + '#m##' + 'oo#' + '###' + '##',
  'ods#droc' + 'wta' + 'sna' + 'ta',
  'drgcnogn' + 'tan' + 'dns' + 'ws',
  'goorrdrc' + 'ans' + 'osd' + 'tn',
  'm#mrgyod' + 'ios' + 'arg' + 'an',
  'ocgnocnn' + 'wta' + 'gyd' + 'sc',
  'dnmd#rdo' + 'tan' + 'cno' + 'no',
]
const pixels = Buffer.concat(
  atlas.map((row) => {
    if (row.length !== 16) throw Error(row)
    return Buffer.concat([Buffer.of(0), ...[...row].map((ch) => Buffer.from(palette[ch], 'hex'))])
  }),
)
savePng('block/' + block, 16, 16, pixels, 3)
const tex = 'create_originium_industry:block/' + block
const model = { parent: 'minecraft:block/block', textures: { particle: '#ore', ore: tex }, elements: [] }
const round = (a) => a.map((v) => +v.toFixed(4))
function box(from, to, axis, angle, origin, uvs) {
  const e = { from: round(from), to: round(to) }
  if (angle) e.rotation = { origin: round(origin), axis, angle }
  const faces = {}
  for (const [idx, d] of ['north', 'east', 'south', 'west', 'up', 'down'].entries()) {
    if (uvs[idx]) faces[d] = { uv: uvs[idx], texture: '#ore' }
  }
  e.faces = faces
  model.elements.push(e)
}
const floor = [0, 10, 8, 16],
  rim = [0, 15, 8, 16],
  shale = [0, 12, 8, 13]
box([3, 0, 4], [13, 1.2, 12], 'y', -22.5, [8, 0, 8], [rim, rim, rim, rim, floor, floor])
box([4, 0.15, 3.7], [12, 2, 12.3], 'y', 22.5, [8, 0, 8], [shale, rim, shale, rim, floor, rim])
function prism(x, z, width, height, axis, angle, style) {
  const r = width / 2
  const n = style === 0 ? [0, 0, 4, 10] : style === 1 ? [8, 0, 11, 9] : [11, 0, 14, 9]
  const s = style === 0 ? [4, 0, 8, 10] : style === 1 ? [11, 0, 14, 9] : [14, 0, 16, 9]
  const t = (angle * Math.PI) / 180
  const x2 = x - (axis === 'z' ? Math.sin(t) * height : 0)
  const z2 = z + (axis === 'x' ? Math.sin(t) * height : 0)
  const y2 = 1 + Math.cos(t) * height
  const o = [x, 1, z]
  const cap = [8, 10, 11, 13],
    shadow = [11, 10, 14, 13],
    glint = style === 0 ? [8, 13, 11, 16] : [14, 10, 16, 13]
  const alt = style === 0 ? [11, 13, 14, 16] : [14, 13, 16, 16]
  const body = [n, s, n, s, n, undefined]
  box([x - r, 1, z - r], [x + r, 1 + height, z + r], axis, angle, o, body)
  // A square prism at 45 degrees to the shaft cuts a chisel tip.
  const d = r / Math.sqrt(2)
  const a = axis === 'z' ? d : r - 0.016,
    b = axis === 'x' ? d : r - 0.016
  box(
    [x2 - a, y2 - d, z2 - b],
    [x2 + a, y2 + d, z2 + b],
    axis,
    angle > 0 ? angle - 45 : angle + 45,
    [x2, y2, z2],
    axis === 'z'
      ? [cap, angle > 0 ? alt : glint, cap, angle > 0 ? glint : shadow, shadow, undefined]
      : [glint, shadow, alt, cap, cap, undefined],
  )
}
prism(8, 7.45, 4, 10, 'z', 0, 0)
prism(6.5, 8.2, 3, 6.6, 'z', 22.5, 1)
prism(9.35, 6.65, 3, 8.4, 'z', -22.5, 1)
prism(8.7, 9.05, 2.8, 5.8, 'x', 22.5, 2)
prism(6.85, 6, 2.2, 4.9, 'x', -22.5, 2)
prism(10.4, 10.2, 1.8, 3.15, 'z', -22.5, 1)
const output = JSON.stringify(model, null, 2)
  .replace(/\[\s*((?:-?[\d.]+,\s*)+-?[\d.]+)\s*\]/g, (_, m) => '[' + m.replace(/,\s*/g, ', ') + ']')
  .replace(/\{\s*"uv": (\[.+?\]),\s*"texture": "#ore"\s*\}/g, '{ "uv": $1, "texture": "#ore" }')
  .replace(
    /\{\s*"origin": (\[.+?\]),\s*"axis": "(.)",\s*"angle": ([-.\d]+)\s*\}/g,
    '{ "origin": $1, "axis": "$2", "angle": $3 }',
  )
add('models/block/' + block + '.json', output + '\n')
