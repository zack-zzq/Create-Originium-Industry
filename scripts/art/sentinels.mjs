// Atlas coordinates match the two HierarchicalModel meshes. Each face has its own rim and light.
import { Tile, pal, rng } from './pixel.mjs'

const iron = pal('12171e 212734 343849 454c58 687280 919ba8 b8bcc2 ebe4cc')
const bronze = pal('321b20 512a22 723f2b 9d5731 c47d3b dfaa55 ffdb8d fff3cb')
const cloth = pal('210f1a 391425 521f2e 742332 942f3a b44744 e06347 ff8b5b')
const teal = pal('09151f 102734 193945 245363 287476 44a699 80cdb4 c7f3d9')
const oil = pal('191824 382a30 5c3832 825446 b88762 cfab7d edce98 fff4d9')
const tide = pal('1a3d4a 157880 0faca2 34e8c7 98fff2 e7fff2')
const fire = pal('762632 be3a30 fe6232 ffab51 ffe99c fff4db')
const random = rng(725467)

function atlas(id, height, light) {
  const skin = new Tile(128, height)
  const glow = new Tile(128, height)
  function box(x, y, w, h, d, material) {
    const face = (u, v, a, b, shade) => {
      const left = x + u, top = y + v
      if (left + a > skin.w || top + b > height) throw Error(id + ' UV exceeds skin')
      for (let j = 0; j < b; j++) for (let i = 0; i < a; i++) {
        if (skin.get(left + i, top + j)) throw Error(id + ' overlapping UV ' + left + ', ' + top)
        const edge = j === 0 ? 1 : j === b - 1 ? -2 : i === 0 ? 1 : i === a - 1 ? -1 : 0
        const wear = random() < .11 ? 1 : random() < .13 ? -1 : 0
        skin.dot(left + i, top + j, material[Math.max(0, Math.min(7, shade + edge + wear))])
      }
      return {
        dot(i, j, c) {
          if (i < 0 || i >= a || j < 0 || j >= b) throw Error(id + ' face boundary ' + i + ', ' + j)
          skin.dot(left + i, top + j, c)
          return this
        },
        band(j, c) {
          for (let i = 0; i < a; i++) this.dot(i, j, c)
          return this
        },
        bolt(i, j) { return this.dot(i, j, bronze[6]).dot(i, j + 1, bronze[2]) },
        lamp(i, j, n = 3) {
          this.dot(i, j, light[Math.max(0, n - 2)])
          glow.dot(left + i, top + j, light[n])
          return this
        },
      }
    }
    const cap = face(d, 0, w, d, 4), underside = face(d + w, 0, w, d, 2)
    const west = face(0, d, d, h, 3), front = face(d, d, w, h, 3)
    const east = face(d + w, d, d, h, 3), back = face(d * 2 + w, d, w, h, 3)
    return { cap, underside, front, back, west, east, sides: [west, east], belt: [west, front, east, back] }
  }
  function save() {
    skin.save('entity/' + id)
    glow.save('entity/' + id + '_lights')
  }
  return { box, save }
}

{
  const { box, save } = atlas('aegir_tide_skimmer', 64, tide)
  const hull = box(0, 0, 10, 7, 14, teal)
  for (const f of hull.belt) f.band(0, teal[5]).band(4, teal[1]).band(5, oil[4]).band(6, oil[2])
  for (const f of hull.sides)
    for (const i of [2, 4, 6, 8, 10]) f.dot(i, 1, teal[1]).lamp(i, 2, 2).dot(i, 3, teal[1])
  for (const i of [1, 8]) hull.back.bolt(i, 1).lamp(i, 3)
  for (let i = 3; i <= 6; i++) hull.back.lamp(i, 2, i === 3 || i === 6 ? 2 : 4)
  const dorsal = box(50, 0, 6, 2, 9, teal)
  for (const i of [0, 5]) dorsal.cap.dot(i, 1, bronze[5]).dot(i, 7, bronze[5])
  for (let j = 0; j < 8; ++j) {
    const dx = j < 2 || j === 4 ? 0 : j < 5 ? 1 : 2
    dorsal.cap.lamp(2 - dx, j, 3).lamp(3 + dx, j, 3)
  }
  const nose = box(82, 0, 8, 4, 4, bronze)
  nose.front.band(1, teal[0]).band(2, teal[1]).bolt(0, 1).bolt(7, 1)
  for (const i of [1, 6]) nose.front.lamp(i, 1).lamp(i, 2, 2)
  const eye = box(108, 0, 4, 3, 2, teal)
  eye.front.band(0, bronze[4]).band(2, bronze[3]).lamp(0, 1, 2).lamp(1, 1, 5).lamp(2, 1, 5).lamp(3, 1, 2)
  const wing = box(0, 23, 9, 2, 11, teal)
  for (const f of [wing.cap, wing.underside]) {
    for (let i = 0; i < 9; ++i) {
      f.dot(i, 9, teal[1]).dot(i, 10, teal[2])
      f.lamp(i, 4 + Math.round(Math.sin(i * .7)), i < 6 ? 3 : 2)
      if (i % 3 === 0) f.dot(i, 6, oil[3]).dot(i, 7, bronze[5]).dot(i, 8, oil[3])
    }
  }
  const spar = box(42, 23, 8, 3, 3, bronze)
  spar.front.band(1, oil[2]).bolt(1, 0).bolt(6, 0)
  const tip = box(66, 23, 7, 1, 8, teal)
  for (const f of [tip.cap, tip.underside]) {
    f.band(0, bronze[4]).band(1, bronze[2]).band(7, teal[1])
    for (let i = 0; i < 7; i++) f.lamp(i, 3 + Math.floor(i / 3), 2 + (i % 3 === 0 ? 1 : 0))
  }
  const ring = box(98, 23, 4, 1, 4, bronze)
  ring.cap.lamp(1, 1).lamp(2, 1).lamp(1, 2).lamp(2, 2)
  const jet = box(100, 40, 3, 3, 4, oil)
  jet.back.band(1, teal[1]).lamp(1, 1, 4)
  const tail = box(0, 40, 3, 3, 8, teal)
  const rudder = box(24, 40, 2, 2, 8, teal)
  for (const f of [tail.cap, rudder.cap]) f.band(1, bronze[4]).band(2, bronze[2]).band(6, tide[2])
  const vane = box(46, 40, 5, 1, 4, bronze)
  vane.cap.lamp(2, 1).lamp(1, 2).lamp(3, 2)
  const horn = box(66, 40, 2, 2, 6, oil)
  horn.cap.band(0, bronze[6]).band(4, teal[5])
  horn.front.lamp(0, 0, 4).lamp(1, 0, 3)
  const keel = box(84, 40, 1, 4, 6, teal)
  for (const f of keel.sides) f.band(0, bronze[4]).lamp(2, 1, 2).lamp(3, 2, 3)
  save()
}

{
  const { box, save } = atlas('iberian_bell_warden', 128, fire)
  const breast = box(0, 0, 10, 14, 6, cloth)
  for (const f of breast.sides) f.band(5, cloth[0]).band(6, bronze[3]).bolt(3, 7)
  for (const i of [1, 8]) {
    breast.front.bolt(i, 5).bolt(i, 9)
    for (let j = 4; j <= 10; ++j) breast.back.dot(i, j, cloth[1])
  }
  const collar = box(34, 0, 12, 4, 8, iron)
  for (const f of collar.belt) f.band(0, oil[5]).band(2, iron[1]).band(3, bronze[4]).bolt(2, 1).bolt(5, 1)
  const belt = box(76, 0, 11, 3, 7, oil)
  belt.front.band(1, cloth[0]).dot(4, 1, bronze[4]).dot(5, 1, bronze[6]).dot(6, 1, bronze[4])
  const sun = box(0, 22, 6, 6, 2, bronze)
  for (let i = 0; i < 6; ++i)
    for (let j = 0; j < 6; ++j) {
      const r = Math.abs(i - 2.5) + Math.abs(j - 2.5)
      if (r <= 2) sun.front.lamp(i, j, r === 1 ? 5 : 3)
      else sun.front.dot(i, j, r === 3 ? bronze[6] : iron[1])
    }
  const apron = box(18, 22, 6, 8, 1, cloth)
  for (let j = 0; j < 7; ++j) apron.front.dot(0, j, bronze[3]).dot(5, j, bronze[3])
  apron.front.band(6, bronze[4]).dot(2, 5, bronze[5]).dot(3, 5, bronze[5])
  const visor = box(34, 22, 8, 8, 8, iron)
  for (const f of visor.belt) f.band(1, bronze[2]).band(2, iron[0]).band(3, iron[0]).band(7, bronze[5])
  for (const f of visor.sides) f.bolt(4, 2).bolt(4, 5).lamp(0, 3, 1).lamp(7, 3, 1)
  for (let i = 0; i < 8; i++) {
    visor.front.lamp(i, 3, 2).lamp(i, 2, i === 0 || i === 7 ? 2 : 4)
    if (i > 0 && i < 7) visor.front.dot(i, 4, oil[4]).dot(i, 5, i % 2 ? bronze[2] : iron[0])
  }
  visor.back.bolt(2, 3).bolt(5, 3)
  const crown = box(68, 22, 10, 2, 10, bronze)
  for (const f of crown.belt) f.band(1, bronze[2]).dot(2, 0, bronze[6]).dot(7, 0, bronze[6])
  for (let i = 1; i < 9; i++) for (let j = 1; j < 9; j++)
    crown.cap.dot(i, j, iron[Math.abs(i - 4.5) + Math.abs(j - 4.5) < 4 ? 3 : 2])
  box(110, 22, 2, 3, 2, bronze)
  const bar = box(92, 66, 2, 7, 1, bronze)
  bar.front.lamp(0, 2, 3).lamp(1, 2, 4).band(6, bronze[2])
  const leg = box(0, 41, 4, 10, 4, iron)
  for (const f of leg.belt) f.band(1, iron[1]).band(4, iron[1]).band(5, bronze[3])
  const boot = box(18, 41, 5, 5, 7, iron)
  for (const f of boot.belt) f.band(3, oil[3]).band(4, iron[0])
  boot.front.bolt(2, 1)
  const arm = box(44, 41, 4, 14, 4, cloth)
  for (const f of arm.belt) f.band(5, iron[1]).band(6, bronze[4]).band(7, iron[2])
  const pad = box(62, 41, 6, 6, 7, bronze)
  for (const f of pad.belt) f.band(0, bronze[5]).band(1, bronze[3]).band(4, bronze[6]).band(5, bronze[2])
    .dot(1, 2, iron[1]).dot(4, 2, iron[1]).dot(2, 2, cloth[4]).dot(3, 2, cloth[4])
  const mitt = box(90, 41, 5, 6, 6, iron)
  for (const f of mitt.belt) f.band(0, bronze[5]).band(1, bronze[2]).band(4, iron[1]).bolt(2, 2)
  const coat = box(0, 66, 6, 15, 1, cloth)
  for (const f of [coat.back, coat.front]) {
    for (let j = 0; j < 15; ++j) f.dot(0, j, bronze[3]).dot(5, j, cloth[1])
    f.band(12, bronze[4]).band(13, cloth[2])
    for (let i = 1; i < 5; i++) f.dot(i, 8 + Math.min(i, 5 - i), bronze[4])
  }
  const shaft = box(16, 66, 2, 2, 21, oil)
  for (const f of [shaft.cap, shaft.underside]) for (const j of [3, 7, 8, 13, 19]) f.band(j, bronze[5])
  const bell = box(64, 66, 6, 7, 6, bronze)
  for (const f of bell.belt) {
    f.band(0, bronze[6]).band(1, bronze[2]).band(5, bronze[2]).band(6, oil[2])
    for (let i = 1; i < 5; i++) f.lamp(i, 3, 2).lamp(i, 4, 3)
    for (const i of [2, 3]) f.lamp(i, 2, 3).lamp(i, 3, 5)
  }
  const rim = box(0, 92, 8, 3, 8, bronze)
  for (const f of rim.belt) f.band(1, oil[2]).dot(1, 1, bronze[6]).dot(6, 1, bronze[6])
  for (let i = 1; i < 7; i++) for (let j = 1; j < 7; j++) rim.underside.dot(i, j, iron[1])
  for (const i of [3, 4]) rim.underside.lamp(i, 3).lamp(i, 4)
  box(34, 92, 4, 2, 4, iron)
  box(54, 92, 3, 3, 3, bronze)
  save()
}
