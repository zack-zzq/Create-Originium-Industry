import { Tile, ink, iron, teal, copper, brass, ice, amber, clamp, mod, TAU } from './pixel.mjs'

function shaft(t, a, b, r, p, dy = 0, mode = 0) {
  t.map((x, y) => {
    let u = x + 31 - y,
      v = x + y - 31 - dy
    if (u < a || u > b || Math.abs(v) > r) return
    if (u === a || u === b || Math.abs(v) === r) return ink
    const i = Math.floor((7 * (v + r - 1)) / (r * 2 - 1))
    const shine = [4, 6, 5, 4, 3, 2, 1][i]
    if (mode === 1 && mod(u + v / 2, 6) < 1.5) return p[Math.max(1, shine - 2)]
    if (mode === 2 && mod(u + v * 0.28, 5) < 2.5) return p[Math.max(0, shine - 3)]
    return p[clamp(shine + (u === b - 1 ? 1 : u === a + 1 ? -1 : 0), 0, 7)]
  })
}
function motor(t, on, short = false) {
  // Rubber handgrip, wrapped cord, brass pommel, side ring and knuckle guard.
  shaft(t, 8, 23, 4, iron, 0, 1)
  shaft(t, 7, 10, 4, brass)
  shaft(t, 16, 20, 5, copper)
  t.line(8, 28, 11, 28, ink, 1).line(11, 28, 18, 21, ink, 1).line(18, 21, 16, 19, ink, 1)
  t.line(8, 28, 11, 28, brass[4]).line(11, 28, 18, 21, brass[3]).line(9, 28, 11, 28, brass[6])
  shaft(t, 19, 23, 8, brass)
  shaft(t, 23, short ? 30 : 36, 9, teal)
  t.map((x, y) => {
    const u = x + 31 - y,
      v = x + y - 31
    if (u < 24 || u > (short ? 29 : 34) || Math.abs(v) > 7) return
    if (Math.abs(v - 1) < 4) {
      if (u === 24 || u >= 34 || Math.abs(v - 1) === 3) return ink
      return u % 3 === 0 ? iron[1] : (on ? amber : ice)[on ? (v <= 1 ? 6 : 4) : v <= 1 ? 4 : 2]
    }
    if (v === -6 && u < 32) return teal[6]
  })
  if (!short) shaft(t, 35, 40, 10, brass)
  if (on) {
    t.line(6, 10, 10, 14, iron[1], 1)
    t.line(6, 9, 10, 13, brass[5]).line(6, 10, 10, 14, brass[3])
    t.rect(4, 9, 4, 3, copper[2]).rect(4, 8, 4, 2, amber[4]).rect(5, 8, 2, 1, amber[7])
  }
  t.rect(9, 13, 4, 3, ink).rect(10, 14, 2, 1, brass[5])
}
function saw(on) {
  const t = new Tile()
  // A flywheel set inside a ring of hooked steel teeth.
  t.map((x, y) => {
    const X = x - 20,
      Y = y - 11,
      r = Math.hypot(X, Y)
    const a = Math.atan2(Y, X),
      f = mod((a * 10) / TAU + 0.24, 1)
    const light = (X + Y < 0 ? 1 : 0) + (Math.abs(X - Y) < 3 ? 1 : 0)
    if (r > 7.55 && (r > 10.3 - f * 1.6 || f > 0.66)) return
    if (r > 7.55) return iron[clamp(f < 0.29 ? 6 + light : f < 0.5 ? 5 + light : 3 + light, 2, 8)]
    if (r > 6.5) return iron[3 + light]
    if (r > 5.5) return iron[1]
    if (r > 4.1) return (on ? amber : brass)[3 + light + (on ? 1 : 0)]
    if (r > 2.8) return mod((a * 6) / TAU, 1) < 0.32 ? teal[5] : iron[2]
    if (r > 2) return ink
    return (on ? amber : brass)[4 + light + (on ? 2 : 0)]
  })
  // A partial guard, only along the grip side.
  t.map((x, y) => {
    let d = Math.hypot(x - 20, y - 11)
    if (x - y > 5 || d < 6.5 || d > 11.7) return
    if (d > 10.7 || d < 7.4 || x - y === 5) return ink
    if (d < 8.6) return (on ? amber : brass)[on ? 5 : 4]
    return teal[x + y < 29 ? 5 : 3]
  })
  motor(t, on, true)
  t.rect(15, 12, 4, 4, ink).rect(16, 13, 2, 2, brass[4]).dot(16, 13, brass[7])
  if (on) t.dot(20, 10, amber[8]).dot(20, 11, amber[7]).dot(21, 11, amber[6])
  t.outline().save('item/originium_flywheel_saw' + (on ? '_overdrive' : ''))
}
function drill(on) {
  const t = new Tile()
  motor(t, on)
  // Tapered spiral bit. The valleys fill with heat when the drive engages.
  t.map((x, y) => {
    let u = x + 31 - y,
      v = x + y - 31
    if (u < 40 || u > 57) return
    let r = Math.ceil((59 - u) * 0.5)
    if (Math.abs(v) > r) return
    let s = mod(u + v * 0.52, 6)
    if (s < 1.75 && u < 56) return (on ? amber : iron)[on ? (v <= 0 ? 6 : 4) : v < 0 ? 2 : 1]
    if (s < 2.8 && u < 56) return (on ? copper : iron)[v < 0 ? 4 : 2]
    let l = v / r < -0.25 ? 6 : v / r < 0.15 ? 5 : v / r < 0.42 ? 4 : 2
    return iron[clamp(l + (s >= 5 ? 1 : 0), 0, 8)]
  })
  shaft(t, 37, 42, 10, iron)
  shaft(t, 41, 45, 10, on ? amber : brass)
  // Secondary grip.
  t.line(20, 16, 24, 20, ink, 1).line(20, 16, 24, 20, iron[4])
  t.line(21, 19, 23, 21, iron[2]).line(23, 22, 26, 19, brass[2])
  t.line(23, 21, 25, 19, brass[5]).dot(25, 19, brass[7])
  if (on) t.line(12, 11, 15, 8, amber[5]).line(13, 11, 15, 9, amber[7])
  t.outline().save('item/originium_impact_drill' + (on ? '_overdrive' : ''))
}
for (const on of [false, true]) {
  saw(on)
  drill(on)
}
