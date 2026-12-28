// Atlas coordinates match the HierarchicalModel meshes. Each face has its own rim and light.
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

// Indigo glass, verdigris bell lip and a live core visible through the upper envelope.
{
  const { box, save } = atlas('aegir_bell_medusa', 128, tide)
  const blue = pal('11203d 1b3457 215072 306e92 4f95ae 74c8d5 a0eded d8fff5')
  const veil = blue.map((c, i) => (c & 0xffffff00) | [150, 162, 158, 144, 142, 172, 189, 221][i])
  const dome = box(0, 0, 12, 5, 12, veil)
  const cap = box(50, 0, 8, 2, 8, veil)
  for (const f of dome.belt) {
    f.band(0, blue[5]).band(4, teal[3])
    for (const x of [0, 3, 8, 11]) f.dot(x, 1, blue[5]).dot(x, 2, veil[6])
    f.dot(1, 1, blue[7]).dot(2, 1, blue[6]).dot(1, 2, blue[6]).lamp(5, 3, 2).lamp(6, 3, 2)
  }
  for (const f of cap.belt) f.band(0, blue[6]).dot(1, 0, blue[7])
  const finial = box(84, 0, 4, 2, 4, bronze)
  for (const f of finial.belt) f.lamp(1, 0, 4).lamp(2, 0, 3)
  const rim = box(0, 18, 16, 2, 16, bronze)
  for (const f of rim.belt) {
    f.band(0, bronze[5]).band(1, bronze[2])
    for (const x of [1, 2, 7, 8, 13, 14]) f.lamp(x, 0, 4).lamp(x, 1, 2)
  }
  const mantle = box(66, 18, 14, 3, 14, teal)
  for (const f of mantle.belt) {
    f.band(0, teal[1]).band(2, blue[5])
    for (const x of [1, 4, 9, 12]) f.lamp(x, 1, 2).dot(x, 2, bronze[4])
  }
  const core = box(0, 38, 6, 6, 6, blue)
  for (const f of core.belt) for (let x = 0; x < 6; x++) {
    f.lamp(x, 2, 3).lamp(x, 3, 4).lamp(x, 4, 2)
    if (x === 2 || x === 3) f.lamp(x, 1, 4).lamp(x, 2, 5)
  }
  const iris = box(26, 38, 8, 3, 4, iron).front
  iris.band(1, iron[0]).dot(0, 0, bronze[5]).dot(7, 0, bronze[5])
  for (const x of [1, 2, 5, 6]) iris.lamp(x, 1, 5).lamp(x, 2, 3)
  const root = box(52, 38, 2, 6, 2, blue)
  for (const f of root.belt) f.band(0, bronze[3]).band(1, bronze[5]).lamp(0, 3, 2).lamp(0, 4, 2)
  for (const f of box(62, 38, 1, 5, 1, blue).belt) f.lamp(0, 1, 3).lamp(0, 2, 2)
  for (const f of box(68, 38, 2, 3, 2, bronze).belt) f.lamp(0, 1, 5).lamp(1, 1, 4).lamp(0, 2, 3).lamp(1, 2, 2)
  for (const f of box(78, 38, 2, 4, 3, teal).belt) f.band(2, bronze[4]).lamp(0, 1, 2)
  box(92, 38, 1, 2, 5, bronze)
  save()
}

// Heavy green armour, a brass shear and an inset luminous rangefinder.
{
  const { box, save } = atlas('aegir_rivet_pincer', 128, tide)
  const green = pal('142631 203640 24494a 2e6460 408275 65a48a 95c796 c7e2bc')
  const shell = box(0, 0, 14, 7, 13, green)
  for (const f of shell.belt) {
    f.band(2, green[1]).band(3, bronze[3]).band(4, bronze[1]).band(6, iron[1])
    for (const i of [1, 6, 11]) f.bolt(i, 2).lamp(i, 5, 2)
  }
  const lid = box(56, 0, 10, 2, 10, green)
  for (const f of lid.belt) f.band(1, green[1])
  for (let x = 1; x <= 8; x++) for (let y = 1; y <= 8; y++) {
    const d = Math.abs(x - 4.5) + Math.abs(y - 4.5)
    if (d === 4) lid.cap.dot(x, y, bronze[5])
    if (d === 3) lid.cap.dot(x, y, green[1])
    if (d <= 2) lid.cap.lamp(x, y, d === 1 ? 4 : 2)
  }
  for (const f of box(98, 0, 6, 5, 3, iron).belt) f.band(2, bronze[3]).lamp(1, 2, 2)
  box(0, 22, 10, 2, 9, bronze)
  const eyes = box(40, 22, 10, 4, 4, iron).front
  eyes.band(1, teal[0]).band(2, teal[0])
  for (const x of [1, 2, 3, 6, 7, 8]) eyes.lamp(x, 1, 4).lamp(x, 2, x === 2 || x === 7 ? 5 : 2)
  box(70, 22, 12, 2, 5, green).front.band(1, bronze[5]).bolt(1, 0).bolt(10, 0)
  const plate = box(0, 36, 4, 4, 11, green)
  for (const f of plate.sides) f.band(3, bronze[2]).bolt(1, 1).bolt(9, 1).lamp(4, 1).lamp(5, 1).lamp(6, 1)
  box(32, 36, 3, 1, 5, bronze)
  box(50, 36, 2, 3, 3, bronze)
  for (const f of box(64, 36, 4, 4, 8, iron).belt) f.band(2, iron[1])
  box(90, 36, 5, 5, 2, bronze)
  const fist = box(0, 54, 6, 6, 6, green)
  for (const f of fist.belt) f.band(3, green[1]).band(4, bronze[5]).bolt(1, 1).bolt(4, 1)
  const jaw = box(26, 54, 3, 5, 6, bronze)
  for (const f of jaw.sides) f.band(3, bronze[2]).bolt(4, 1).lamp(1, 1, 2)
  box(46, 54, 2, 3, 4, iron)
  const port = box(60, 54, 4, 1, 4, iron)
  port.cap.lamp(1, 1, 4).lamp(2, 1, 4).lamp(1, 2, 3).lamp(2, 2, 2)
  for (const f of box(80, 54, 2, 4, 6, bronze).sides) f.band(1, bronze[5]).band(3, iron[2])
  box(98, 54, 1, 3, 2, iron)
  box(0, 68, 7, 3, 3, green).front.band(1, green[5])
  for (const f of box(22, 68, 4, 4, 4, bronze).belt) f.bolt(1, 1).lamp(2, 1, 2)
  for (const f of box(40, 68, 2, 7, 2, green).belt) f.band(4, bronze[4]).band(5, bronze[2])
  box(50, 68, 1, 3, 2, iron)
  save()
}

// A tar-black cowl, a two-pin beak and a long swallowtail edged in salt gold.
{
  const { box, save } = atlas('iberian_fog_lantern', 128, fire)
  const tar = pal('0b0c14 111221 221e2b 302a3a 463c49 584962 82778a c4abb1')
  const tunic = box(0, 0, 8, 11, 5, tar)
  for (let y = 0; y < 11; ++y) {
    tunic.front.dot(3, y, cloth[3]).dot(4, y, cloth[5])
    if (!(y % 3)) tunic.front.bolt(5, y)
  }
  const sash = box(28, 0, 9, 2, 6, oil)
  sash.front.band(0, oil[3]).dot(3, 0, bronze[5]).dot(4, 1, bronze[5]).dot(5, 0, bronze[5])
  const scarf = box(60, 0, 12, 4, 8, cloth)
  for (const f of scarf.belt) f.band(0, cloth[2]).band(2, cloth[5]).band(3, bronze[4]).bolt(1, 1).bolt(6, 1)
  const brooch = box(102, 0, 3, 4, 1, bronze).front
  brooch.lamp(1, 1, 5).lamp(1, 2, 4).dot(0, 3, tar[0]).dot(2, 3, tar[0])
  const hood = box(0, 18, 8, 8, 8, tar).front
  for (let i = 1; i < 7; ++i) for (let y = 2; y < 7; ++y) hood.dot(i, y, tar[0])
  for (const i of [1, 6]) hood.lamp(i, 3, 3).dot(i, 5, bronze[4])
  for (const i of [2, 5]) hood.lamp(i, 3, 5).lamp(i, 4, 3).dot(i, 2, bronze[6]).dot(i, 6, bronze[3])
  const brim = box(34, 18, 9, 3, 10, tar)
  for (const f of brim.belt) f.band(2, cloth[2]).dot(1, 1, bronze[5]).dot(7, 1, bronze[5])
  brim.front.bolt(4, 0).dot(3, 1, bronze[4]).dot(4, 2, bronze[6]).dot(5, 1, bronze[4])
  box(74, 18, 6, 2, 7, tar).front.band(1, cloth[2])
  const beak = box(102, 18, 2, 5, 3, bronze)
  for (const f of beak.sides) f.band(3, bronze[2]).dot(1, 2, tar[0])
  beak.front.dot(0, 1, bronze[6]).dot(0, 2, bronze[5])
  const drape = box(0, 36, 2, 8, 8, tar)
  for (const f of drape.belt) f.band(6, bronze[3]).band(7, tar[1])
  for (const f of box(22, 36, 3, 3, 2, bronze).sides) f.lamp(1, 1)
  box(34, 36, 3, 11, 4, tar)
  for (const f of box(50, 36, 4, 4, 5, oil).belt) f.band(0, oil[2]).band(3, iron[1]).bolt(1, 1)
  for (const f of box(70, 36, 2, 11, 7, cloth).belt) f.band(8, bronze[5]).band(9, cloth[2])
  const train = box(0, 56, 10, 18, 2, tar)
  for (const f of [train.front, train.back]) {
    f.band(15, cloth[4]).band(16, bronze[4])
    for (let j = 0; j < 15; j++) f.dot(0, j, cloth[2]).dot(9, j, cloth[2])
    for (let i = 1; i < 9; ++i) f.dot(i, 9 + Math.min(i, 9 - i), bronze[4])
  }
  const stole = box(26, 56, 4, 19, 1, cloth).back
  for (let i = 1; i < 18; ++i) stole.dot(0, i, bronze[2]).dot(3, i, bronze[4])
  stole.band(5, bronze[5]).band(15, bronze[4]).dot(1, 4, bronze[5]).dot(1, 6, bronze[4]).dot(1, 7, bronze[4])
  const sleeve = box(38, 56, 4, 10, 4, tar)
  for (const f of sleeve.belt) f.band(1, cloth[5]).band(2, cloth[3]).band(6, bronze[5])
  for (const f of box(56, 56, 5, 3, 5, cloth).belt) f.band(0, bronze[5]).bolt(2, 1)
  box(78, 56, 3, 3, 3, oil)
  box(92, 56, 1, 3, 1, bronze)
  box(0, 78, 4, 2, 4, iron)
  for (const f of box(18, 78, 7, 2, 7, bronze).belt) f.band(0, iron[2]).dot(3, 0, bronze[6])
  const glass = box(48, 78, 5, 6, 5, cloth)
  for (const f of glass.belt) {
    for (let i = 0; i < 5; ++i) for (let y = 0; y < 6; ++y)
      f.lamp(i, y, Math.max(1, 5 - Math.abs(i - 2) - Math.abs(y - 3)))
    f.lamp(1, 0, 2).lamp(3, 0, 4).lamp(2, 1, 5).lamp(1, 2, 5).lamp(0, 5, 1)
  }
  for (const f of box(70, 78, 6, 2, 6, iron).belt) f.band(0, bronze[4]).dot(1, 1, bronze[6]).dot(4, 1, bronze[6])
  box(96, 78, 2, 2, 2, bronze)
  box(106, 78, 1, 6, 1, iron)
  save()
}

// Battered iron jaws, vermilion pennants and a gold spring drum with a visible winding key.
{
  const { box, save } = atlas('iberian_winch_hound', 128, fire)
  const hull = box(0, 0, 7, 7, 13, iron)
  for (const f of hull.sides) {
    f.band(5, oil[3])
    for (const x of [5, 7, 9]) f.dot(x, 1, bronze[5]).dot(x, 2, iron[0]).lamp(x, 3, 2).dot(x, 4, iron[0])
  }
  const chest = box(42, 0, 9, 9, 7, cloth)
  for (const f of chest.belt) f.band(0, cloth[4]).band(1, bronze[4]).band(7, iron[1]).bolt(1, 5).bolt(5, 5)
  chest.front.band(5, bronze[3]).lamp(4, 4, 3).lamp(4, 5, 5).lamp(4, 6, 4)
  const haunch = box(76, 0, 8, 6, 5, iron)
  for (const f of haunch.belt) f.band(1, bronze[4]).band(4, iron[1]).bolt(2, 2)
  const key = box(104, 0, 4, 3, 6, bronze)
  for (const f of key.sides) f.band(1, bronze[1]).dot(3, 1, bronze[5])
  for (const j of [1, 3, 5]) key.cap.band(j, iron[2])
  const face = box(0, 22, 8, 7, 7, iron)
  face.front.band(2, iron[0]).dot(3, 1, bronze[5]).dot(4, 1, bronze[4])
  for (const i of [0, 7]) face.front.lamp(i, 2, 2).dot(i, 4, bronze[5]).dot(i, 5, bronze[3])
  for (const i of [1, 6]) face.front.lamp(i, 2, 5).lamp(i, 3, 3).dot(i, 1, iron[6])
  for (const i of [2, 5]) face.front.lamp(i, 3, 5).dot(i, 2, iron[6])
  for (const f of face.sides) f.bolt(3, 3).dot(2, 1, iron[5]).dot(4, 4, oil[4]).lamp(0, 2, 3).lamp(6, 2, 2)
  const nose = box(32, 22, 5, 3, 6, iron)
  for (const f of nose.belt) f.band(2, iron[0]).dot(1, 2, iron[7]).dot(3, 2, iron[6])
  nose.cap.band(3, bronze[4])
  box(56, 22, 3, 2, 2, iron).front.band(0, iron[1]).band(1, iron[0])
  const collar = box(68, 22, 9, 9, 3, cloth)
  for (const f of collar.sides) f.dot(1, 1, bronze[6]).dot(1, 3, bronze[4]).dot(1, 5, bronze[6]).dot(1, 7, bronze[4])
  collar.front.band(0, bronze[5]).band(8, bronze[5])
  box(94, 22, 4, 2, 9, iron).cap.band(3, cloth[5])
  for (const f of box(0, 38, 1, 2, 1, iron).belt) f.band(0, iron[7]).band(1, iron[5])
  box(6, 38, 3, 5, 2, iron).front.dot(1, 1, cloth[5]).dot(1, 2, cloth[4]).dot(1, 3, cloth[3])
  box(18, 38, 1, 3, 1, cloth)
  box(24, 38, 3, 5, 5, oil)
  const spool = box(42, 38, 2, 7, 7, bronze)
  for (const f of spool.sides) {
    for (let i = 1; i < 6; i++) for (let j = 1; j < 6; j++) f.dot(i, j, iron[1])
    for (let n = 1; n < 6; ++n) f.dot(3, n, bronze[4]).dot(n, 3, bronze[4])
    f.bolt(1, 1).bolt(5, 4).lamp(5, 1, 3).lamp(1, 5, 2).lamp(3, 0, 5)
  }
  for (const f of box(62, 38, 2, 3, 3, iron).sides) f.band(1, bronze[4]).lamp(1, 1, 4)
  for (const f of box(0, 54, 4, 6, 5, iron).belt) f.band(1, cloth[3]).band(2, cloth[4]).band(4, bronze[3])
  box(20, 54, 3, 3, 3, bronze)
  box(34, 54, 2, 5, 2, iron)
  box(44, 54, 3, 2, 3, cloth)
  box(58, 54, 4, 2, 5, iron).front.band(1, iron[1]).dot(0, 1, iron[6]).dot(2, 1, iron[6])
  const cable = box(0, 68, 2, 2, 8, oil)
  for (const y of [1, 3, 5]) cable.cap.band(y, iron[2])
  box(22, 68, 3, 3, 2, bronze)
  box(34, 68, 1, 1, 6, iron)
  for (const f of box(50, 68, 2, 2, 3, cloth).sides) f.lamp(1, 0, 4).lamp(1, 1, 3)
  box(62, 68, 1, 2, 1, bronze)
  save()
}
