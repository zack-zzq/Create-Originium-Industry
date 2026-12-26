import { Tile, ink, pal, iron as I, brass as B, ice as K, clamp, mod, TAU, rng } from './pixel.mjs'
const types = [
  ['molten_originium', '3a1828 6c1b23 972121 b63114 d74a11 f4780f ffab24 ffde72 fff3c9'],
  ['filtered_molten_originium', '401e25 77321b 9e4a13 bf6010 e27f0e f6a517 f8c346 ffe095 fffbd7'],
  ['purest_molten_originium', '54272a 995026 c87720 e79913 fab528 ffcd4a ffe482 fff3b0 fffce2'],
  ['cultured_originium', '0c2733 124338 156043 248051 36a257 62c464 94df85 c0ff99 ebffb2'],
  ['originium_catalyst', '1c1637 2e275b 40398b 5151af 696bd6 848bfa b3afff dcd0ff fff8fe'],
  ['originium_coolant', '0b1832 0c2b52 0e4777 08669c 0a87bf 12accd 39d4e3 84f0f6 e0ffff'],
  ['hot_water', '222746 334061 4a6284 627fa0 799bb7 8db5cd b4d2dc d4e5e8 fdf9ed'],
].map(([n, v]) => [n, pal(v)])
const stamps = [
  ['..+..', '..#+.', '.+##.', '+#@#+', '#+@+#', '.###.'],
  ['.+#@.', '+###.', '.....', '.++#.', '.###+', '.....'],
  ['..@..', '.+@+.', '+@@@+', '.#@#.', '..#..', '.....'],
  ['...+#', '...##', '++#..', '##+..', '..#..', '.##..'],
  ['...#.', '..+@+', '...+.', '.+...', '+@+..', '.+...'],
  ['..+..', '+.#.+', '.@@@.', '+.#.+', '..+..', '.....'],
  ['.+.+.', '.#.#.', '+.+..', '#.#..', '.....', '.+#+.'],
]
function fillBucket(type) {
  const [name, p] = types[type]
  let t = new Tile(32)
  // Shared silver shell and folded lip. Only the liquid and enamel mark change.
  t.poly([3, 10, 29, 10, 25, 26, 22, 29, 10, 29, 7, 26], I[1])
    .poly([4, 10, 27, 10, 24, 25, 21, 28, 10, 28, 8, 24], I[4])
    .poly([5, 10, 17, 10, 15, 27, 10, 27, 8, 24], I[5])
    .poly([10, 12, 16, 11, 16, 27, 12, 27], I[6])
    .poly([8, 13, 11, 13, 12, 23, 10, 23], I[7])
    .poly([20, 13, 27, 13, 24, 25, 21, 27], I[3])
    .line(25, 16, 23, 24, I[5])
    .line(6, 15, 8, 23, I[6])
    .line(23, 26, 21, 27, I[2])
    .rect(11, 27, 10, 1, I[3])
    .rect(12, 26, 4, 1, I[7])
    .rect(3, 8, 26, 6, I[2])
    .rect(4, 10, 24, 4, I[7])
    .rect(6, 12, 20, 4, I[2])
    .rect(7, 13, 18, 2, I[6])
    .rect(9, 14, 7, 1, I[7])
    .rect(6, 6, 20, 4, I[5])
    .rect(9, 4, 14, 4, I[6])
    .rect(7, 6, 18, 1, I[7])
  t.poly([4, 10, 9, 6, 23, 6, 28, 10, 24, 13, 8, 13], p[1])
    .poly([5, 10, 10, 6, 22, 6, 27, 10, 23, 12, 8, 12], p[4])
    .rect(9, 7, 13, 2, p[5])
    .rect(6, 9, 6, 2, p[6])
    .rect(11, 10, 10, 2, p[3])
    .rect(8, 8, 6, 1, p[7])
    .rect(11, 7, 3, 1, p[8])
    .rect(18, 8, 5, 2, p[6])
    .rect(20, 8, 3, 1, p[7])
    .rect(22, 9, 3, 2, p[5])
    .rect(5, 11, 3, 1, p[2])
    .rect(15, 9, 2, 1, p[4])
    .rect(13, 11, 5, 1, p[5])
  if (type === 0) t.rect(12, 9, 4, 2, p[2]).rect(10, 8, 2, 2, p[1]).rect(17, 10, 3, 1, p[7])
  if (type === 1) t.rect(10, 10, 4, 1, p[8]).rect(14, 9, 5, 1, p[6])
  if (type === 2) t.rect(12, 10, 7, 1, K[6]).rect(15, 8, 2, 3, K[8]).rect(18, 9, 3, 1, K[5])
  if (type === 3) t.rect(12, 5, 3, 3, p[6]).dot(12, 5, p[8]).rect(20, 5, 2, 2, p[7]).dot(14, 10, p[8])
  if (type === 4) t.rect(14, 8, 5, 2, K[5]).rect(16, 7, 1, 4, K[7]).dot(20, 10, K[6])
  if (type === 5) t.rect(13, 7, 4, 4, p[6]).rect(13, 7, 3, 2, p[8]).rect(18, 9, 2, 2, p[7])
  if (type === 6)
    t.rect(12, 5, 3, 1, p[8]).rect(12, 3, 2, 2, p[6]).rect(18, 4, 3, 2, p[7]).rect(20, 2, 1, 2, p[7])
  for (let x of [3, 25])
    t.rect(x, 12, 4, 5, ink)
      .rect(x + 1, 13, 2, 3, B[3])
      .rect(x + 1, 13, 2, 1, B[6])
  t.rect(12, 16, 9, 9, I[3])
    .rect(13, 16, 7, 8, ink)
    .rect(12, 17, 9, 6, I[1])
    .rect(13, 24, 7, 1, I[5])
    .sprite(14, 17, stamps[type], { '+': p[7], '#': p[5], '@': type === 2 ? K[6] : p[8] })
  t.outline().save('item/' + name + '_bucket')
}
for (let i = 0; i < types.length; i++) fillBucket(i)
// Integral spatial frequencies keep both axes seamless.
// Side faces use half the UV range and need two repeats across a 32px flowing frame.
function frame(type, f, flow) {
  const p = types[type][1],
    phase = (TAU * f) / 16,
    dim = flow ? 16 : 32,
    rd = rng(1001 + type * 27)
  let bubbles = []
  for (let i = 0; i < 12; i++)
    bubbles.push({ x: rd(), y: rd(), s: 1 + Math.floor(rd() * 3), wave: rd() * TAU })
  const sin = Math.sin,
    cos = Math.cos
  return new Tile(32).map((i, j) => {
    const x = mod(i, dim) / dim,
      y = mod(j - f * (flow ? 1 : 0), dim) / dim,
      u = x * TAU + type * 1.71,
      v = y * TAU + type * 0.48
    const a = sin(u + phase) * 0.33 + cos(2 * v - phase) * 0.21 + sin(u + 2 * v + phase) * 0.22
    const b = cos(v + phase) * 0.24 + cos(2 * u - phase) * 0.32 + sin(v + 2 * u + phase) * 0.19
    let wave =
      sin(u + v * 2 + a) +
      cos(v - u * 2 - b) +
      0.6 * sin(3 * u + 3 * v + b + phase) +
      0.3 * cos(4 * u - 5 * v + a - phase)
    let flowLine =
      sin(2 * u + 0.32 * sin(v + phase) + a) +
      0.75 * sin(3 * u - 0.6 * cos(v) - b) +
      0.35 * cos(u * 5 + v + phase)
    let q = flow ? flowLine * 0.85 + wave * 0.3 : wave * 0.7
    let value = 4 + q * 0.8
    if (type < 3) {
      let w = flow
        ? flowLine
        : sin(2 * u + a - v) +
          cos(v * 3 + b) +
          0.45 * sin(v * 4 - 3 * u + phase) +
          0.25 * sin(7 * u + 6 * v + phase)
      if (type === 0) {
        value = 3.75 + q * 0.86 - 0.45 * a + (Math.abs(w) < 0.38 ? 1.2 : 0)
        if (w > 1.15) value -= 1.5
        if (Math.abs(w) < 0.17) value += 1.1
      } else if (type === 1) {
        value = 4.25 + q * 0.89 + sin(u - 3 * v + b) * 0.36
        if (Math.abs(w + 0.4) < 0.3) value += 1.3
      } else {
        value = 5.32 + 0.95 * q
        if (Math.abs(w) < 0.35) value += 1.12
        if (w > 1.55 && q > 0.25) return K[w > 2.07 ? 7 : 5]
      }
    } else if (type === 3) {
      value = 3.7 + q * 0.84 + 0.26 * cos(3 * u + v + b)
    } else if (type === 4) {
      value = 3.7 + q * 0.9
      if (wave > 1.7 && flowLine > 0.15) return K[wave > 2.25 ? 6 : 4]
    } else if (type === 5) {
      value = 4.18 + q * 0.84
      let w = flow ? flowLine : cos(2 * v + sin(u + phase) * 0.56 + a) + sin(3 * u - 2 * v + b)
      if (Math.abs(w) < 0.24) value += 1.16
    } else {
      value = 4.86 + q * 0.65
      if (wave > 1.9) value += 1
    }
    for (let n = 0; n < (flow ? 4 : 10); n++) {
      const bb = bubbles[n]
      const dx = 32 * (mod(x - bb.x + 0.5 + 0.021 * sin(bb.wave + phase), 1) - 0.5)
      const dy = 32 * (mod(y - bb.y + 0.5 + 0.036 * cos(bb.wave - phase), 1) - 0.5)
      const d = Math.hypot(dx, dy)
      if (type === 3 || type === 6) {
        let r = bb.s * 0.77 + 0.42 * cos(phase + bb.wave)
        if (d < r) return p[d < r - 0.9 ? 4 : dx + dy < 0.22 ? 7 : 5]
      } else if (type === 0) {
        if (d < bb.s * 0.58) return p[dx + dy < 0.45 ? 1 : 2]
      } else if (type === 2 || type === 4 || type === 5) {
        if (Math.abs(dx) + Math.abs(dy) < 0.6 + 0.33 * bb.s) return p[dx + dy < 0.5 ? 8 : 6]
      } else if (d < bb.s * 0.46) return p[7]
    }
    return p[clamp(Math.floor(value + 0.45), type === 0 ? 1 : 2, 7)]
  })
}
for (let [i, [name]] of types.entries())
  for (let flow of [true, false]) {
    const sheet = new Tile(32, 32 * 16)
    for (let f = 0; f < 16; f++) sheet.put(frame(i, f, flow), 0, f * 32)
    const resource = 'fluid/' + name + (flow ? '_flow' : '_still')
    sheet.save(resource, flow ? 2 : 3)
  }
