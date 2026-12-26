import {
  Tile,
  ink,
  night,
  pal,
  iron as I,
  brass as B,
  copper as C,
  teal as T,
  porcelain as P,
  ice as K,
  amber as A,
  clamp,
  mod,
  TAU,
} from './pixel.mjs'
const O = pal('161525 232335 35374e 50536c 666d89 8891ad adb5d0 e4ebe6 fff7dc')
const R = pal('290e21 4b1129 7d1732 be2530 e7442e ff6948 ffa367 ffedd0 ffffff')
const F = pal('0e1831 172e59 204383 225fb1 2d91eb 59bfff 96ecff d1fbff ffffff')
function out(name, tile) {
  if (tile.data.some((pixel) => (pixel & 0xff) !== 0xff)) {
    throw new Error('Hole in the machine casing for ' + name)
  }
  tile.save('block/' + name)
}
const front = (s, t) => out('originium_' + s, t)
// Bevels account for negative space underneath rims. All sprites are lit from the upper left.
function raised(t, x, y, w, h, p, mid = 4) {
  t.rect(x, y, w, h, ink)
    .rect(x + 1, y + 1, w - 2, h - 2, p[mid])
    .rect(x + 1, y + 1, w - 2, 1, p[mid + 2])
    .rect(x + 1, y + 2, 1, h - 3, p[mid + 1])
    .rect(x + 2, y + h - 2, w - 3, 1, p[mid - 2])
    .rect(x + w - 2, y + 2, 1, h - 4, p[mid - 1])
  return t
}
function lip(t, x, y, w, h, p) {
  return t
    .rect(x, y, w, h, p[1])
    .rect(x, y + h - 1, w, 1, p[5])
    .rect(x + w - 1, y + 1, 1, h - 1, p[4])
    .rect(x + 1, y + 1, w - 2, h - 2, night)
}
function stud(t, x, y, b = B) {
  t.rect(x - 1, y, 4, 2, ink)
    .rect(x, y - 1, 2, 4, ink)
    .rect(x, y, 2, 2, b[4])
    .dot(x, y, b[7])
    .dot(x + 1, y, b[5])
    .dot(x + 1, y + 1, b[2])
}
function guards(t, p = O, mid = 3) {
  for (const x of [0, 25])
    for (const y of [0, 25]) {
      raised(t, x, y, 7, 7, p, mid)
      t.rect(x + 1, y + 1, 2, 1, p[Math.min(mid + 3, p.length - 1)])
      t.rect(x + 2, y + 2, 3, 3, ink)
        .rect(x + 2, y + 2, 2, 2, B[5])
        .dot(x + 2, y + 2, B[7])
        .dot(x + 3, y + 3, B[3])
    }
  return t
}
function chassis(p = T, mid = 4, frame = O) {
  let t = new Tile(32, 32, ink)
  raised(t, 0, 0, 32, 32, frame, 3)
  for (const k of [8, 19]) {
    t.rect(k, 1, 4, 1, frame[4]).rect(1, k, 1, 3, frame[4]).rect(30, k, 1, 3, frame[3])
  }
  t.rect(3, 3, 26, 26, frame[1])
    .rect(4, 4, 24, 24, p[mid - 2])
    .rect(4, 5, 24, 23, p[mid])
    .rect(5, 6, 22, 1, p[mid + 1])
    .rect(5, 7, 1, 19, p[mid + 1])
    .rect(4, 26, 24, 2, p[mid - 1])
    .rect(26, 5, 2, 21, p[mid - 1])
  t.rect(9, 6, 4, 1, p[mid + 2])
    .rect(7, 23, 2, 1, p[mid - 1])
    .rect(20, 8, 1, 2, p[mid - 1])
  return guards(t)
}
function radial(t, x, y, r, style, oct = 0) {
  return t.map((i, j) => {
    let u = i - x,
      v = j - y,
      d = Math.hypot(u, v)
    if (oct) d = Math.max(Math.abs(u), Math.abs(v), (Math.abs(u) + Math.abs(v)) * oct)
    if (d <= r) return style(d, Math.atan2(v, u), u, v)
  })
}
function band(t, r, p = B, x = 15.5, y = 15.5, m = 4, oct = 0.7) {
  return radial(
    t,
    x,
    y,
    r,
    (d, a, u, v) => {
      let s = -(v * 1.7 + u) / (r * 2),
        b = m + Math.round(1.65 * s)
      if (d > r - 1) return ink
      if (d > r - 2) return p[s > 0.5 ? 7 : s > 0 ? 5 : 2]
      if (d > r - 3) return p[clamp(b + (u > 0 && v < 0 && u + v < 1 ? 1 : 0), 2, 6)]
      if (d > r - 4) return p[s > 0 ? 2 : 5]
      return night
    },
    oct,
  )
}
function tube(t, x, y, w, h, p = C) {
  let levels = w === 4 ? [5, 7, 4, 2] : [4, 6, 5, 4, 2, 2, 1]
  t.rect(x - 1, y, w + 2, h, ink)
  for (let i = 0; i < w; i++) t.rect(x + i, y, 1, h, p[levels[i]])
  t.rect(x + 1, y + 1, 1, 2, p[7])
}
function rail(t, x, y, w, p = B) {
  t.rect(x, y, w, 5, ink)
    .rect(x + 1, y + 1, w - 2, 3, p[4])
    .rect(x + 1, y + 1, w - 2, 1, p[6])
    .rect(x + 1, y + 3, w - 2, 1, p[2])
    .rect(x + 3, y + 1, 3, 1, p[7])
}
function grate(t, x, y, w, h, p = T, stride = 4) {
  lip(t, x, y, w, h, p)
  for (let i = x + 2; i < x + w - 1; i += stride) {
    t.rect(i, y + 2, 2, h - 4, p[2])
      .rect(i, y + 3, 1, h - 6, p[4])
      .rect(i, y + 3, 1, 2, p[5])
  }
}
function sides() {
  let t = chassis()
  grate(t, 6, 6, 20, 20, T, 3)
  rail(t, 6, 5, 20)
  rail(t, 6, 22, 20)
  out('filter_grille', guards(t))
  t = chassis()
  for (let x of [8, 14, 20]) lip(t, x, 8, 5, 16, T).rect(x + 1, 10, 1, 13, T[1])
  out('air_intake', t)
  t = chassis(T, 4)
  for (let [x, y] of [
    [8, 8],
    [22, 8],
    [8, 22],
    [22, 22],
  ])
    stud(t, x, y)
  out('enamel_panel', t)
  t = chassis()
  for (let [x, y] of [
    [9, 14],
    [18, 7],
  ]) {
    band(t, 5.4, B, x + 2, y + 1, 4, 0.7)
    tube(t, x, y + 3, 5, 23 - y, C)
    t.rect(x + 1, y + 1, 3, 1, C[4])
      .rect(x + 1, y + 1, 2, 1, C[7])
      .rect(x, y + 2, 5, 1, C[4])
      .dot(x + 1, y + 2, C[7])
      .dot(x + 4, y + 2, C[3])
    rail(t, x - 2, 22, 9)
  }
  out('meter_pipes', t)
  t = chassis(O, 3)
  for (let k = 0; k < 4; k++) {
    let xx = [4, 22, 13, 13][k],
      yy = [13, 13, 4, 22][k]
    raised(t, xx, yy, 6, 6, O, 3)
  }
  band(t, 10, B).disk(15.5, 15.5, 5.5, O[1]).rect(12, 12, 8, 8, ink).rect(12, 19, 8, 1, O[4])
  out('shaft_port', t)
}
sides()
function wheel() {
  let t = chassis(T, 3)
  for (let [x, y] of [
    [1, 13],
    [25, 13],
    [13, 1],
    [13, 25],
  ])
    raised(t, x, y, 6, 6, B)
  band(t, 13.6, B)
  radial(t, 15.5, 15.5, 9.55, (d, a, u, v) => {
    let blade = mod((a * 8) / TAU + d * 0.036, 1)
    if (blade < 0.28) return night
    let b = blade < 0.45 ? 6 : blade < 0.69 ? 5 : blade < 0.84 ? 4 : 2
    if (d > 8.6) b -= 2
    if (d < 5.6) b--
    return T[clamp(b, 1, 6)]
  })
  radial(
    t,
    15.5,
    15.5,
    4,
    (d, a, u, v) => (d > 3.4 ? ink : B[clamp(4 - Math.round((v * 1.7 + u) * 0.6), 1, 7)]),
    0.7,
  )
  t.rect(14, 14, 4, 4, B[4]).rect(14, 14, 3, 1, B[7]).rect(14, 15, 1, 2, B[5]).rect(15, 17, 3, 1, B[2])
  front('dust_filter', guards(t))
}
wheel()
function meter(i) {
  let t = chassis(T, 4)
  band(t, 13.6, B, 15.5, 16.5, 4, 0)
  t.rect(3, 18, 26, 12, ink).rect(4, 18, 24, 11, T[3])
  t.rect(3, 16, 4, 6, ink)
    .rect(4, 16, 3, 5, B[4])
    .rect(25, 16, 4, 6, ink)
    .rect(25, 16, 3, 5, B[3])
    .rect(7, 16, 18, 6, night)
  t.map((x, y) => {
    let u = x - 15.5,
      v = y - 17,
      d = Math.hypot(u, v),
      a = Math.atan2(v, u)
    if (d > 9.9 || y > 20) return
    if (d > 9) return v > 0 ? P[6] : u < 1 ? P[4] : R[4]
    return x + y < 24 ? P[7] : P[6]
  })
  for (let n = 0; n <= 6; n++) {
    let a = Math.PI + (n * Math.PI) / 6,
      s = (a) => Math.round(15.5 + 9.1 * Math.cos(a)),
      f = (a) => Math.round(17 + 9.1 * Math.sin(a))
    t.line(s(a), f(a), 15.5 + 7.2 * Math.cos(a), 17 + 7.2 * Math.sin(a), n >= 5 ? R[2] : ink)
  }
  rail(t, 3, 20, 26)
  for (let x of [4, 26]) stud(t, x, 21)
  let [x, y] = [
    [8, 15],
    [11, 12],
    [16, 10],
    [21, 12],
    [23, 15],
  ][i]
  t.line(16, 20, x, y, C[1])
    .line(15, 20, x - 1, y, R[3])
    .line(15, 19, x - 1, y - 1, R[3])
    .line(16, 19, x, y, A[4])
    .line(16, 19, x, y - 1, A[4])
  t.disk(15.5, 20.5, 3.5, ink)
    .disk(15.5, 20.5, 2.5, B[4])
    .rect(14, 19, 3, 1, B[6])
    .rect(15, 20, 2, 2, B[1])
    .dot(15, 20, B[7])
  for (let n = 0; n < 5; n++) {
    let x = 8 + n * 3,
      p = [K, B, A, R, R][n]
    t.rect(x, 25, 3, 3, ink)
      .rect(x, 25, 2, 2, n <= i ? p[4] : I[2])
      .rect(x, 25, 2, 1, n <= i ? p[6] : I[3])
  }
  if (i >= 3) {
    for (let x of i === 3 ? [15] : [13, 17]) t.rect(x, 12, 2, 4, R[3]).rect(x, 17, 2, 1, R[3])
  }
  front('dust_meter' + ['', '_low', '_medium', '_high', '_critical'][i], guards(t))
}
for (let i = 0; i < 5; i++) meter(i)
function core(mode) {
  const warn = mode === 2,
    p = warn ? R : mode === 1 ? K : A
  let t = chassis(O, 3)
  band(t, 13.1, C)
  for (let [x, y] of [
    [12, 1],
    [12, 23],
    [1, 12],
    [23, 12],
  ]) {
    raised(t, x, y, 8, 8, C)
    t.rect(x + 2, y + 2, 4, 4, C[1]).rect(x + 3, y + 3, 2, 2, p[mode ? 6 : 3])
  }
  // Cut stone. Four planes with a long bright ridge.
  t.map((x, y) => {
    let u = x - 15.5,
      v = y - 15.5,
      h = Math.abs(u) + Math.abs(v)
    if (h > 10) return
    if (h > 9) return p[1]
    if (h === 9) return p[u + v < 0 ? 6 : 4]
    if ((x === 15 && y < 17) || (y === 15 && x < 16)) return p[7]
    if (x === 16 || y === 16) return p[u + v > 0 ? 5 : 6]
    if (v < 0) return p[u < 0 ? (h < 6 ? 6 : 5) : h > 6 ? 3 : 4]
    return p[u < 0 ? (h > 5 ? 2 : 3) : h < 6 ? 3 : 4]
  })
  if (mode === 1) {
    t.rect(14, 15, 4, 2, K[8]).rect(15, 13, 2, 6, K[8])
    t.dot(12, 12, K[8]).dot(19, 17, K[7])
  } else if (warn) {
    t.rect(13, 10, 6, 8, R[1])
      .rect(14, 18, 4, 4, R[1])
      .rect(14, 11, 4, 4, A[7])
      .rect(15, 15, 2, 2, A[7])
      .rect(15, 19, 2, 2, A[7])
  }
  let side = chassis(O, 3)
  for (let y of [7, 17]) {
    lip(side, 6, y, 20, 8, O)
    for (let i = 0; i < 5; i++) {
      let x = 8 + i * 3
      side
        .rect(x, y + 2, 2, 4, p[mode ? 4 : 2])
        .rect(x, y + 2, 1, 4, p[mode ? 6 : 4])
        .dot(x, y + 2, p[mode ? 7 : 5])
    }
  }
  raised(side, 3, 14, 26, 4, O, 3)
  if (warn) for (let x of [9, 15, 21]) side.line(x, 16, x + 2, 14, R[5]).line(x + 1, 16, x + 3, 14, R[5])
  let suffix = ['', '_stable', '_alarm'][mode]
  front('power_core' + suffix, guards(t))
  out('core_vents' + suffix, guards(side))
}
for (let i = 0; i < 3; i++) core(i)
function hatch() {
  const t = chassis(O, 3)
  raised(t, 13, 1, 6, 30, O, 3)
  raised(t, 1, 13, 30, 6, O, 3)
  band(t, 10, B)
  radial(t, 15.5, 15.5, 6, (d, a, u, v) => (d > 5 ? O[1] : v < -0.5 ? O[4] : O[3]), 0.7)
  t.rect(12, 13, 7, 1, O[5]).rect(14, 15, 4, 2, ink)
  out('core_hatch', t)
}
hatch()
function shell() {
  let t = chassis(O, 3)
  lip(t, 5, 5, 22, 22, O)
  for (let n = 0; n < 4; n++) {
    let tile = new Tile(32)
    tile
      .line(5, 5, 12, 12, ink, 3)
      .line(5, 5, 12, 12, C[2], 2)
      .line(5, 4, 12, 11, C[4], 2)
      .line(5, 2, 13, 10, C[6])
      .line(5, 4, 12, 11, C[5])
    tile.map((x, y, c) => {
      if (c) t.dot(n % 2 ? 31 - x : x, n >= 2 ? 31 - y : y, c)
    })
  }
  band(t, 8.7, B)
  t.rect(13, 14, 6, 4, O[1]).rect(13, 17, 6, 1, O[3])
  for (let [x, y] of [
    [15, 5],
    [15, 25],
    [5, 15],
    [25, 15],
  ])
    stud(t, x, y)
  front('core_housing', guards(t))
  t = chassis(O, 3)
  t.map((x, y, c) => {
    // Folded armour seam, repeating with the adjacent block
    if (x < 4 || x > 27 || y < 4 || y > 27) return
    const d = y - (x < 11 ? 24 : x > 22 ? 13 : 35 - x)
    if (d <= -16) return O[2]
    if (d <= -14) return O[1]
    if (d === -13) return ink
    if (d === -12) return O[5]
    if (d < -5) return x + y < 23 ? O[4] : O[3]
    if (d === -5) return O[2]
    if (d === -4 || d === 1) return ink
    if (d === -3) return B[6]
    if (d === -2) return x < 11 || x > 22 ? B[4] : B[5]
    if (d === -1) return B[4]
    if (d === 0) return B[2]
    if (d === 2) return O[5]
    if (d === 3) return O[4]
    if (y < 27) return O[3]
  })
  front('alloy_casing', guards(t))
  t = chassis(T, 4)
  for (let x of [10, 20]) t.rect(x, 4, 2, 24, ink).rect(x + 2, 6, 1, 20, T[5])
  out('casing_lid', t)
}
shell()
function nozzle() {
  const t = new Tile(32, 32, O[2])
  band(t, 16.9, B)
  band(t, 13.8, B)
  radial(
    t,
    15.5,
    15.5,
    10,
    (d, a, x, y) => {
      if (d > 9) return y > 0 ? B[3] : B[1]
      if (d > 6) return y > 0 ? B[1] : O[1]
      return night
    },
    0.72,
  )
  for (let x of [0, 24])
    for (let y of [0, 24]) {
      raised(t, x, y, 8, 8, O, 3)
      stud(t, x + 3, y + 3)
    }
  front('dust_nozzle', t)
  const side = new Tile(32, 32, ink)
  for (let y = 1; y <= 30; y++) {
    let s = y < 4 ? 2 : y < 9 ? 4 : y < 12 ? 5 : y < 17 ? 3 : y < 24 ? 2 : 1
    side.rect(1, y, 30, 1, O[s])
  }
  for (let x of [5, 21]) {
    side.rect(x - 1, 0, 7, 32, ink)
    for (let y = 1; y < 31; y++) {
      let s = y < 3 ? 3 : y < 9 ? 5 : y < 12 ? 7 : y < 17 ? 5 : y < 24 ? 4 : 3
      side
        .rect(x, y, 5, 1, B[s])
        .dot(x, y, B[clamp(s + 1, 0, 7)])
        .dot(x + 4, y, B[s - 2])
    }
    stud(side, x + 1, 5)
    stud(side, x + 1, 22)
  }
  rail(side, 1, 25, 30, C)
  out('nozzle_barrel', side)
  let p = new Tile(32, 32, ink)
  for (let y = 0; y < 32; y++) {
    let mat = y < 8 || y >= 24 ? O : B
    p.rect(1, y, 30, 1, mat[3]).rect(2, y, 6, 1, mat[5]).rect(10, y, 10, 1, mat[4]).rect(22, y, 6, 1, mat[2])
    if ([0, 7, 24, 31].includes(y)) p.rect(0, y, 32, 1, ink)
  }
  out('nozzle_rim', p)
}
nozzle()
function tray(p = O) {
  let t = new Tile(32, 32, ink)
  raised(t, 0, 0, 32, 32, p, p === P ? 6 : 4)
  t.rect(2, 2, 28, 28, p[p === P ? 6 : 4])
  lip(t, 3, 3, 26, 26, p)
  return t
}
function sieves() {
  // Steel louvres with diagonal wire backing
  let t = tray(T)
  t.map((x, y) => {
    if (x < 5 || x > 26 || y < 5 || y > 26) return
    if ((x + y) % 5 === 0) return I[3]
    if (mod(x - y, 5) === 0) return I[2]
    return I[1]
  })
  for (let x of [7, 15, 23]) {
    t.rect(x - 1, 4, 4, 24, ink)
      .rect(x, 5, 2, 22, I[4])
      .rect(x, 5, 1, 22, I[6])
      .rect(x, 9, 1, 3, I[7])
    t.rect(x, 6, 2, 2, I[3]).rect(x, 24, 2, 2, I[3])
  }
  rail(t, 3, 13, 26, T)
  front('dust_sieve', guards(t))
  t = tray(B)
  t.map((x, y) => {
    if (x < 5 || x > 26 || y < 5 || y > 26) return
    if ((x + y) % 5 === 0) return I[4]
    if (mod(x - y, 5) === 0) return I[3]
    return I[1]
  })
  t.rect(13, 2, 6, 28, ink).rect(14, 2, 4, 28, B[4]).rect(14, 2, 1, 28, B[6]).rect(17, 2, 1, 28, B[2])
  rail(t, 2, 13, 28, B)
  raised(t, 12, 12, 8, 8, O, 3)
  t.sprite(13, 13, ['..fg..', '.fhgg.', 'fjhfga', 'ghffba', '.ffba.', '..ba..'], {
    f: B[6],
    h: B[7],
    j: B[8],
    g: B[5],
    a: B[2],
    b: B[4],
  })
  front('alloy_sieve', guards(t))
}
function cool() {
  let t = tray(T)
  for (let x of [6, 13, 20]) {
    tube(t, x, 7, 6, 19, K)
    t.rect(x + 2, 8, 2, 15, K[4])
      .rect(x + 1, 9, 1, 14, K[5])
      .rect(x + 1, 9, 1, 4, K[7])
      .rect(x + 2, 21, 1, 2, K[6])
      .dot(x + 4, 12, K[5])
      .dot(x + 3, 18, K[6])
    for (let y of [4, 23]) rail(t, x - 1, y, 8, C)
  }
  for (let y of [11, 18]) {
    t.rect(1, y, 30, 3, ink)
      .rect(2, y, 28, 1, C[6])
      .rect(2, y + 1, 28, 1, C[3])
    for (let x of [2, 28]) stud(t, x, y + 1)
  }
  front('cooling_chamber', guards(t))
  t = tray(O)
  for (let y of [6, 17]) {
    rail(t, 1, y + 2, 30, B)
    for (let x of [7, 11, 15, 19]) {
      t.rect(x - 1, y - 1, 5, 11, F[0])
    }
    for (let x of [7, 11, 15, 19]) {
      for (let i = 0; i < 9; i++) {
        let dx = i === 0 || i === 8 ? 2 : i > 1 && i < 6 ? 0 : 1
        let l = [3, 5, 6, 7, 5, 4, 3, 2, 1][i]
        t.rect(x + dx - 1, y + i, 4, 1, F[l - 1])
          .rect(x + dx - 1, y + i, 2, 1, F[l])
          .dot(x + dx + 2, y + i, F[clamp(l - 3, 0, 4)])
      }
    }
    for (let x of [4, 25]) raised(t, x - 1, y + 1, 5, 7, B)
  }
  front('super_cooling_chamber', guards(t, P, 6))
}
sieves()
cool()
let edge = new Tile(32, 32, ink)
for (let y = 0; y < 32; y++) {
  const p = y < 7 || y >= 25 ? O : T
  edge.rect(2, y, 28, 1, p[2]).rect(4, y, 11, 1, p[3]).rect(4, y, 4, 1, p[5])
  if ([0, 6, 25, 31].includes(y)) edge.rect(0, y, 32, 1, ink)
}
out('attachment_edge', edge)
