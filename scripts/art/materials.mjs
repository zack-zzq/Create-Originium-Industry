import {
  Tile,
  ink,
  pal,
  iron as I,
  brass as B,
  copper as C,
  teal as T,
  porcelain as P,
  ice as K,
  amber as A,
} from './pixel.mjs'
import { saveJSON } from './assets.mjs'
const V = pal('181424 2e2535 463844 694e4e 94695e bd8e68 ddb087 ffd6a3 fff1bd')
const item = (s, t, o = ink) => t.outline(o).save('item/' + s)
const glint = (t, x, y, s, p) =>
  t
    .line(x - s, y, x + s, y, p[6])
    .line(x, y - s, x, y + s, p[6])
    .rect(x - 1, y - 1, 3, 3, p[7])
    .dot(x, y, p[8])
function raw() {
  let t = new Tile()
  // Broken matrix under a pair of black crystal tips.
  t.poly([3, 14, 12, 10, 25, 12, 30, 20, 26, 26, 20, 28, 10, 28, 3, 24], V[1])
    .poly([3, 16, 12, 13, 26, 14, 29, 19, 19, 27, 11, 27, 3, 22], V[3])
    .poly([23, 7, 28, 9, 30, 13, 25, 21, 19, 25, 18, 19], ink)
    .poly([23, 8, 28, 10, 29, 13, 24, 20, 18, 20], I[2])
    .poly([23, 8, 27, 9, 25, 12, 19, 16], I[5])
    .poly([28, 10, 30, 13, 25, 19, 26, 13], I[1])
    .line(27, 14, 23, 18, A[3])
    .line(26, 14, 25, 15, A[5])
    .poly([5, 9, 9, 4, 17, 3, 23, 8, 21, 19, 15, 25, 8, 21], I[1])
    .poly([6, 9, 10, 5, 17, 4, 21, 9, 13, 12], I[4])
    .poly([6, 9, 10, 5, 17, 4, 12, 7, 9, 10], I[6])
    .poly([12, 11, 18, 7, 21, 9, 19, 16, 17, 20, 12, 20], I[3])
    .poly([6, 9, 11, 11, 13, 20, 8, 17], I[2])
    .line(13, 12, 17, 10, I[5])
    .line(13, 13, 14, 17, I[4])
    .poly([8, 18, 15, 15, 17, 13, 16, 18, 21, 15, 17, 21, 12, 22], A[2])
    .line(11, 19, 16, 15, A[4])
    .line(12, 19, 15, 17, A[6])
    .line(15, 18, 16, 20, A[5])
    .rect(14, 17, 2, 2, A[7])
    .dot(14, 11, I[7])
    .poly([2, 15, 6, 12, 10, 16, 11, 21, 7, 25, 2, 21], ink)
    .poly([3, 16, 6, 13, 9, 16, 6, 18], I[5])
    .poly([3, 16, 6, 18, 7, 23, 3, 20], I[3])
    .line(4, 19, 7, 21, A[4])
    .dot(5, 19, A[6])
    .poly([15, 25, 22, 19, 28, 20, 27, 25, 21, 28], I[1])
    .poly([15, 25, 22, 19, 27, 20, 21, 23], B[3])
    .line(19, 23, 22, 20, A[5])
    .dot(22, 20, A[7])
    .line(21, 24, 25, 22, I[4])
    .poly([5, 23, 10, 21, 14, 21, 16, 24, 12, 27, 8, 26], I[2])
    .line(8, 23, 13, 22, I[4])
    .line(10, 23, 13, 23, I[5])
    .line(11, 25, 13, 25, I[1])
  item('raw_originium', t)
}
function shard() {
  let t = new Tile()
  t.poly([4, 20, 12, 10, 26, 3, 28, 5, 24, 16, 17, 25, 9, 27], I[1])
    .poly([4, 20, 12, 10, 27, 3, 16, 15], I[5])
    .poly([5, 20, 13, 10, 18, 8, 14, 13], I[6])
    .poly([5, 20, 16, 14, 27, 4, 20, 16, 10, 24], I[3])
    .poly([26, 5, 24, 15, 17, 24, 15, 19], I[2])
    .poly([5, 20, 12, 17, 17, 23, 10, 26], I[1])
    .poly([8, 22, 14, 16, 21, 13, 24, 10, 22, 16, 17, 17, 13, 22], A[2])
    .line(10, 22, 15, 17, A[4])
    .line(14, 17, 20, 14, A[4])
    .line(18, 15, 22, 10, A[4])
    .line(13, 20, 16, 17, A[6])
    .rect(15, 17, 2, 2, A[7])
    .dot(18, 15, A[7])
    .line(10, 16, 15, 12, I[4])
    .line(17, 10, 22, 6, I[7])
    .line(24, 7, 25, 6, I[6])
    .line(8, 23, 10, 25, I[4])
    .poly([20, 26, 24, 22, 27, 23, 25, 27, 20, 28], V[2])
    .line(21, 25, 25, 23, B[5])
    .dot(25, 23, A[7])
    .rect(4, 12, 2, 2, V[2])
    .dot(4, 12, B[5])
  item('originium_shard', t)
}
function dust() {
  let t = new Tile()
  t.poly([2, 22, 8, 18, 12, 13, 17, 11, 23, 17, 29, 21, 28, 25, 19, 27, 9, 27, 2, 24], V[1])
    .poly([3, 21, 11, 16, 13, 12, 17, 11, 26, 19, 19, 25, 10, 25, 3, 23], V[3])
    .poly([4, 21, 11, 16, 14, 12, 17, 11, 22, 16, 15, 18, 11, 22], V[4])
    .poly([7, 19, 12, 15, 15, 11, 18, 12, 12, 18], V[6])
    .poly([11, 22, 24, 17, 20, 22, 15, 24], V[2])
    .rect(20, 19, 4, 3, V[4])
    .rect(12, 21, 4, 2, V[5])
    .rect(3, 22, 5, 1, V[6])
    .rect(7, 23, 4, 2, V[3])
    .rect(18, 22, 3, 2, V[3])
    .rect(26, 21, 2, 2, V[3])
  // Warm flecks against leaden ash
  for (let [x, y, b] of [
    [6, 17, 3],
    [12, 16, 6],
    [15, 12, 7],
    [19, 15, 5],
    [7, 21, 5],
    [14, 20, 6],
    [22, 18, 4],
    [19, 23, 4],
    [24, 22, 5],
    [10, 24, 4],
  ]) {
    t.rect(x, y, 2, 2, A[b - 2])
      .dot(x, y, A[b])
      .dot(x + 1, y, A[b - 1])
  }
  t.outline()
  for (let [x, y, b] of [
    [3, 13, 5],
    [9, 10, 4],
    [18, 6, 7],
    [23, 11, 6],
    [11, 5, 6],
    [26, 16, 3],
    [29, 25, 4],
    [5, 26, 3],
    [15, 28, 4],
  ]) {
    t.rect(x - 1, y, 4, 2, V[1])
      .rect(x, y - 1, 2, 4, V[1])
      .rect(x, y, 2, 2, A[b - 2])
      .dot(x, y, A[b])
  }
  t.save('item/originium_dust')
}
function refined() {
  let t = new Tile()
  t.poly([15, 2, 18, 2, 27, 11, 27, 19, 17, 29, 14, 29, 5, 20, 5, 12], I[1])
    .poly([5, 12, 15, 2, 18, 2, 20, 5, 12, 13], I[4])
    .poly([6, 11, 15, 2, 17, 2, 11, 10], I[6])
    .poly([6, 11, 11, 10, 10, 18, 6, 20], I[3])
    .poly([19, 4, 26, 11, 22, 13, 20, 10], I[3])
    .poly([17, 4, 22, 11, 15, 16, 10, 12], I[2])
    .poly([15, 16, 21, 11, 21, 20, 16, 25], I[3])
    .poly([6, 19, 10, 18, 15, 26, 14, 28], I[2])
    .poly([21, 20, 26, 15, 26, 19, 16, 28], I[2])
    .line(11, 11, 15, 6, I[5])
    .line(22, 13, 24, 12, I[5])
    .line(16, 18, 17, 22, I[4])
    .poly([6, 15, 11, 18, 19, 7, 17, 13, 24, 11, 20, 16, 15, 17, 13, 21, 9, 18], A[2])
    .line(9, 17, 13, 19, A[4])
    .line(12, 19, 17, 10, A[4])
    .line(13, 19, 16, 14, A[6])
    .line(15, 16, 20, 14, A[4])
    .line(15, 15, 18, 14, A[6])
    .line(17, 14, 18, 12, A[5])
    .line(15, 17, 16, 18, A[4])
    .rect(14, 15, 2, 2, A[7])
    .dot(17, 11, A[7])
    .dot(21, 13, A[6])
    .line(17, 23, 22, 18, B[3])
    .line(18, 22, 19, 21, A[5])
    .line(11, 6, 14, 3, I[7])
    .rect(7, 11, 2, 1, I[7])
  item('originium', t)
}
raw()
shard()
dust()
refined()
function pure() {
  // Constant silhouette in every frame. A soft travelling edge reflection, never a full-icon flash.
  const n = 20,
    sheet = new Tile(32, n * 32)
  for (let index = 0; index < n; index++) {
    let t = new Tile()
    t.map((x, y) => {
      let u = x - 15.5,
        v = y - 15.5,
        h = Math.abs(u) * 1.28 + Math.abs(v)
      if (h > 14 || Math.abs(v) > 13.2) return
      if (h > 12.6) return v > 0 ? B[2] : B[5]
      if (h > 10.6) return v < 0 && u < 0 ? P[7] : v < 0 ? B[6] : A[5]
      if (h > 9.6) return v + u < 0 ? B[5] : A[3]
      if (u < 0 && v < 0) return v * 0.45 < u ? A[6] : B[5]
      if (u >= 0 && v < 0) return u > Math.abs(v) * 0.55 ? A[4] : A[5]
      return u > 0 ? (v * 0.95 > u ? B[4] : A[5]) : Math.abs(u) > v * 0.45 ? A[4] : A[3]
    })
    t.line(15, 3, 15, 26, A[7])
      .line(7, 15, 24, 15, A[6])
      .line(15, 18, 15, 24, B[5])
      .line(16, 19, 16, 24, A[6])
      .line(9, 13, 13, 8, P[7])
      .dot(12, 7, P[8])
    t.map((x, y) => {
      let u = x - 15.5,
        v = y - 15.5,
        h = Math.abs(u) * 1.25 + Math.abs(v)
      if (h > 6) return
      if (h > 4.8) return v < 0 ? P[8] : A[7]
      if (h < 2) return K[8]
      return v < 0 || u < 0 ? K[6] : K[4]
    })
    t.outline(B[0])
    for (let sign of [-1, 1]) {
      let x = sign === 1 ? 27 : 4,
        y = sign === 1 ? 9 : 22
      t.rect(x - 1, y, 3, 2, B[1])
        .rect(x, y - 1, 1, 4, B[1])
        .rect(x, y, 1, 2, B[6])
    }
    let d = index * 0.7
    if (index < 15) t.rect(13 - Math.floor(d * 0.56), 5 + Math.floor(d * 0.7), 2, 2, A[8])
    if (index >= 4 && index < 11) glint(t, 11, 9, index === 7 ? 3 : 2, A)
    if (index > 9 && index < 17) t.rect(26, 9, 3, 1, A[6]).rect(27, 8, 1, 3, A[7])
    if (index >= 14) t.line(19, 22, 21, 20, A[7])
    sheet.put(t, 0, index * 32)
  }
  sheet.save('item/purest_originium', 2)
}
function ingot() {
  let t = new Tile()
  t.poly([2, 17, 17, 7, 26, 7, 30, 14, 30, 17, 15, 27, 4, 25, 2, 23], I[1])
    .poly([3, 17, 17, 7, 25, 7, 28, 11, 13, 21], I[6])
    .poly([3, 17, 17, 7, 26, 7, 24, 9, 15, 10], I[7])
    .poly([3, 17, 17, 9, 25, 9, 13, 17], I[5])
    .poly([7, 16, 17, 10, 21, 10, 11, 17], I[6])
    .poly([3, 18, 13, 18, 15, 25, 4, 24], I[3])
    .poly([14, 18, 26, 9, 29, 15, 15, 25], I[2])
    .poly([14, 18, 26, 9, 28, 12, 15, 22], I[4])
    .line(15, 18, 25, 11, I[6])
    .line(3, 18, 12, 18, I[7])
    .line(4, 19, 5, 23, I[5])
    .line(7, 24, 12, 24, I[2])
    .poly([8, 13, 13, 10, 23, 11, 25, 20, 20, 23, 18, 15], I[1])
    .poly([10, 13, 13, 11, 22, 12, 19, 14], B[5])
    .line(10, 13, 18, 14, B[4])
    .line(13, 11, 21, 12, B[7])
    .poly([19, 15, 22, 13, 24, 19, 21, 21], B[4])
    .line(19, 15, 21, 20, B[5])
    .line(22, 14, 23, 18, B[2])
    .dot(19, 15, B[7])
    .sprite(6, 19, ['..hh..', '.hoog.', 'hhwgo.', '.oga..', '..a...'], {
      h: A[6],
      o: A[4],
      g: A[3],
      w: A[7],
      a: B[1],
    })
    .line(25, 8, 26, 10, I[8])
  item('originium_alloy_ingot', t)
}
function debug() {
  let t = new Tile()
  t.line(5, 26, 22, 9, I[1], 2)
    .line(4, 25, 21, 8, I[4])
    .line(6, 25, 21, 10, I[3])
    .line(5, 22, 8, 25, B[4])
    .line(5, 21, 9, 25, B[6])
    .line(13, 13, 18, 18, B[3], 1)
    .line(13, 13, 18, 18, B[6])
    .line(15, 12, 18, 15, B[5])
    .poly([16, 6, 24, 2, 29, 7, 25, 15, 20, 17, 14, 11], T[3])
    .poly([16, 6, 24, 2, 27, 5, 18, 9], T[5])
    .line(17, 6, 23, 3, T[7])
    .poly([18, 11, 26, 4, 29, 7, 25, 15, 20, 17], T[1])
    .line(20, 15, 26, 9, K[3])
    .line(19, 14, 25, 8, K[5])
    .line(20, 12, 23, 9, K[7])
    .dot(14, 15, P[8])
  item('originium_debug_wand', t)
  saveJSON('models/item/originium_debug_wand', {
    parent: 'minecraft:item/handheld',
    textures: { layer0: 'create_originium_industry:item/originium_debug_wand' },
  })
}
pure()
ingot()
debug()
function ore(deep) {
  const p = deep
    ? pal('24242b 333338 414144 4e4e51 5f5f62 6d6d70 747477')
    : pal('535352 636362 737373 7e7e7e 868686 919190 a3a3a1')
  const base = deep
    ? [
        '2344321233433321',
        '3444321233443332',
        '1122311122211111',
        '4331112433212344',
        '3443213443213433',
        '3333213222211132',
        '1122112111132111',
        '2344331123443332',
        '3443321344432332',
        '2211121233221111',
        '1334432132112343',
        '1244322112234332',
        '1122321112132331',
        '2431113433232111',
        '3433233332231332',
        '1222212222211211',
      ]
    : [
        '2233433353333233',
        '2333333443322233',
        '3343323333223334',
        '4333222333333344',
        '3333233445333333',
        '3223333443333433',
        '3323233333323333',
        '3443333322233233',
        '3433322333342223',
        '3333223333443333',
        '2322233334433343',
        '3233334423333343',
        '3333443432333333',
        '3333333333223344',
        '3343332233232333',
        '2333333223333333',
      ]
  const path = (deep ? 'deepslate_' : '') + 'raw_originium_ore'
  const loc = 'create_originium_industry:block/' + path
  const variants = []
  const stones = [
    // A diagonal seam, two smaller pockets, and a buried glint.
    [
      [1, 1, ['.bb..', 'btsk.', 'bsnfk', '.xgkk', '..xdd']],
      [
        7,
        2,
        ['....bb..', '...btsk.', '..bhskx.', '.bstkox.', 'bsskfgxd', 'bkkfgxd.', '.kaxxd..', '.xxd....'],
      ],
      [1, 10, ['..bb.', '.bhtk', 'bskkx', 'bkfgx', '.xxdd']],
      [11, 11, ['.b.', 'bst', 'kfx', 'xd.']],
      [7, 12, ['b', 'f']],
      [7, 1, ['b', 's']],
    ],
    // A tilted shard crossing the bedding.
    [
      [1, 4, ['..bb....', '.bthkb..', 'bsstkkb.', 'bkknafx.', '.xxfgkxd', '...xkxd.', '....xd..']],
      [9, 1, ['.bb..', 'btshk', 'bsfkx', '.kgxd', '.xd..']],
      [10, 8, ['..bb.', '.btsk', 'bssnk', 'bkkfx', '.agxd', '.xxd.']],
      [4, 12, ['.b.', 'bsk', 'kfx', 'xd.']],
      [1, 10, ['b', 'f']],
      [6, 2, ['s', 'x']],
    ],
    [
      [3, 1, ['..bb..', '.btss.', 'bskkkx', 'bnkfgx', '.kaxxd', '.xxd..']],
      [9, 5, ['...bb.', '..btsk', '.btskx', 'bskkfx', '.kfgxd', '.xxd..']],
      [2, 8, ['.bb..', 'bhsk.', 'bskfx', '.kkgx', '..kox', '...xd']],
      [8, 11, ['.bb.', 'bssk', 'bkfx', '.xxd']],
      [1, 5, ['b', 'a']],
      [12, 2, ['s', 'f']],
      [13, 12, ['b', 's', 'x']],
    ],
  ]
  let m = {
    x: ink,
    k: I[1],
    n: I[2],
    s: I[3],
    t: I[5],
    h: I[6],
    a: A[3],
    f: A[4],
    g: A[6],
    o: A[2],
    b: p[1],
    d: p[5],
  }
  for (const [index, chips] of stones.entries()) {
    const t = new Tile(16)
    t.map((x, y) => p[+base[(y + index * 6) % 16][(x + index * 5) % 16]])
    chips.forEach(([x, y, src]) => t.sprite(x, y, src, m))
    const suffix = ['', '_2', '_3'][index]
    t.save('block/' + path + suffix)
    saveJSON('models/block/' + path + suffix, {
      parent: 'minecraft:block/cube_all',
      textures: { all: loc + suffix },
    })
    variants.push({ model: loc + suffix })
  }
  saveJSON('blockstates/' + path, { variants: { '': variants } })
}
ore(false)
ore(true)
function respirator() {
  let t = new Tile(32)
  // Head harness and face seal.
  t.poly(
    [
      1, 9, 4, 8, 8, 5, 12, 5, 16, 8, 20, 5, 25, 5, 30, 9, 30, 16, 24, 19, 20, 27, 16, 29, 11, 27, 7, 19, 1,
      16,
    ],
    I[1],
  )
    .rect(1, 10, 30, 3, I[4])
    .rect(4, 8, 24, 9, I[2])
    .rect(8, 6, 16, 11, I[2])
    .poly([9, 15, 22, 15, 21, 24, 18, 28, 13, 28, 10, 24], I[3])
    .line(15, 15, 12, 23, I[5])
    .line(16, 15, 19, 23, I[2])
    .rect(15, 16, 2, 6, I[4])
  for (let x of [4, 17]) {
    let right = x > 10
    t.rect(x, 7, 11, 9, ink)
      .rect(x + 1, 6, 9, 11, ink)
      .rect(x + 2, 5, 7, 1, B[2])
      .rect(x + 1, 7, 9, 9, B[4])
      .rect(x, 8, 11, 6, B[3])
      .rect(x + 2, 6, 7, 1, B[6])
      .rect(x + 1, 7, 2, 1, B[7])
      .rect(x, 9, 1, 3, B[6])
      .rect(x + 2, 14, 7, 2, B[2])
      .rect(x + 1, 9, 9, 5, T[0])
      .rect(x + 2, 8, 7, 7, T[0])
      .rect(x + 2, 9, 7, 5, T[2])
      .rect(x + 3, 9, 5, 3, T[4])
      .rect(x + 3, 10, 5, 3, K[3])
      .line(x + 3, 13, x + 6, 10, K[5])
      .line(x + 3, 12, x + 5, 10, K[6])
      .dot(x + 3, 10, K[8])
      .dot(x + 8, 12, T[4])
      .rect(x + 4, 15, 4, 1, C[4])
  }
  t.rect(14, 8, 4, 4, I[1]).rect(15, 9, 2, 2, B[5]).rect(15, 10, 2, 1, B[3])
  for (let x of [2, 20]) {
    t.rect(x - 1, 18, 12, 7, ink)
      .rect(x + 1, 16, 8, 11, ink)
      .rect(x, 18, 10, 7, B[3])
      .rect(x + 1, 17, 8, 9, B[4])
      .rect(x + 2, 17, 6, 1, B[6])
      .rect(x + 1, 18, 2, 1, B[7])
      .rect(x, 20, 1, 3, B[6])
      .rect(x + 2, 25, 6, 1, B[2])
      .rect(x + 1, 19, 8, 5, I[1])
      .rect(x + 2, 18, 6, 7, I[1])
    for (let i = 2; i <= 7; i += 2) t.rect(x + i, 20, 1, 4, I[4]).rect(x + i, 20, 1, 2, I[6])
  }
  t.rect(13, 21, 6, 6, I[1])
    .rect(14, 22, 4, 4, I[4])
    .rect(14, 22, 4, 1, I[6])
    .rect(15, 23, 2, 2, ink)
    .rect(14, 27, 4, 1, I[5])
  item('originium_respirator', t)
}
function bottle(seal) {
  let p = seal ? I : T,
    b = seal ? B : C,
    h = seal ? A : K
  let t = new Tile(32)
  t.rect(12, 3, 8, 5, ink)
    .rect(10, 5, 12, 23, ink)
    .rect(8, 7, 16, 19, ink)
    .rect(7, 9, 18, 16, p[1])
    .rect(9, 7, 14, 19, p[2])
    .rect(11, 6, 11, 21, p[4])
    .rect(10, 7, 4, 18, p[5])
    .rect(11, 8, 1, 16, p[6])
    .rect(19, 7, 3, 17, p[3])
    .rect(12, 2, 8, 3, b[3])
    .rect(13, 2, 6, 1, b[6])
    .rect(13, 3, 2, 1, b[5])
  for (let y of [7, 22]) {
    t.rect(6, y, 20, 4, ink)
      .rect(7, y + 1, 18, 2, b[3])
      .rect(8, y + 1, 14, 1, b[5])
      .rect(10, y + 1, 5, 1, b[7])
      .rect(12, y + 2, 6, 1, b[4])
  }
  t.rect(10, 27, 12, 2, ink).rect(11, 27, 10, 1, I[4]).rect(12, 27, 3, 1, I[6])
  if (seal) {
    t.rect(20, 10, 6, 12, I[1]).rect(21, 11, 4, 10, I[3])
    for (let y of [12, 15, 18]) t.rect(22, y, 2, 2, A[4]).rect(22, y, 2, 1, A[6])
    t.rect(5, 11, 4, 11, B[1])
      .rect(5, 12, 2, 9, B[4])
      .rect(5, 13, 1, 5, B[6])
      .rect(5, 6, 5, 5, I[2])
      .rect(6, 6, 3, 3, I[6])
      .rect(6, 7, 3, 2, I[4])
      .rect(22, 6, 5, 5, I[2])
      .rect(23, 6, 3, 3, I[6])
      .rect(23, 7, 3, 2, I[4])
      .rect(5, 22, 5, 5, I[2])
      .rect(6, 22, 3, 3, I[6])
      .rect(6, 23, 3, 2, I[4])
      .rect(22, 22, 5, 5, I[2])
      .rect(23, 22, 3, 3, I[6])
      .rect(23, 23, 3, 2, I[4])
      .rect(10, 11, 10, 11, I[2])
      .rect(11, 12, 8, 9, I[1])
      .sprite(12, 12, ['...a...', '..aga..', '.ahgga.', 'ahwwgga', '.agaga.', '..aga..', '...a...'], {
        a: A[4],
        g: A[6],
        h: A[7],
        w: A[8],
      })
  } else {
    t.rect(9, 12, 14, 9, T[2]).rect(10, 13, 12, 7, ink)
    for (let x of [11, 14, 17, 20]) t.rect(x, 14, 1, 5, I[4]).rect(x, 14, 1, 2, I[6])
    t.rect(13, 14, 6, 5, ink).rect(14, 14, 4, 4, K[3]).rect(15, 14, 2, 3, K[5]).rect(15, 14, 2, 1, K[7])
    t.rect(7, 12, 1, 8, T[4]).rect(23, 12, 1, 8, T[3])
  }
  item('originium_' + (seal ? 'sealed' : 'filter') + '_canister', t)
}
function sickness() {
  const t = new Tile(18)
  t.sprite(
    0,
    0,
    [
      '..................',
      '.......xxxx.......',
      '.......xghx.......',
      '.....xxxagxxx.....',
      '....xhsxagxshx....',
      '...xslxxagxxlsx...',
      '..xslxxfgafxklsx..',
      '..xlxfgxxxxafxlx..',
      '.xslgfxx..xxaglsx.',
      '.xlafxkx..xkxfalx.',
      '.xlfhhax..xahhflx.',
      '.xgaxfax..xfaxagx.',
      '.xakxlkx..xklxkax.',
      '.xkslxx....xxllkx.',
      '.xxxxx......xxxxx.',
      '..................',
      '..................',
      '..................',
    ],
    { x: ink, w: A[7], h: A[6], g: A[5], s: I[5], l: I[3], a: A[3], f: A[4], k: I[2] },
  )
  t.save('mob_effect/ori_dust_sickness')
}
respirator()
bottle(false)
bottle(true)
sickness()
