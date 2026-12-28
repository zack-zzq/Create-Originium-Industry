// Two weathered workshops. The wave is horizontal on the deep-sea hull.
// On shore the same pair of arcs closes into a compass star in a leaded window.
import { pal, rng, Tile } from './pixel.mjs'
import { add, saveJSON } from './assets.mjs'
import { block, box, brass, face, frame, item, path, write } from './workshop.mjs'

const deep = pal('10202b 152e39 1d3c49 284857 315766 406d78 608991 8babaa')
const teal = pal('17383b 205458 286961 38837a 50a18e 6cbba3 92d3b5 b9e6cc')
const salt = pal('635548 88715d a88e76 c1a98d d2c2a6 e1d4b9 ece0c7 f9f1d9')
const red = pal('311d28 4e2533 733141 973f4b b04a4c c8655c e48f75 f7b67f')
const seaLight = pal('15333f 174e64 167385 1da5a3 31cdc0 8ceecf cefce7 fffff1')
const glass = pal('331822 5e212b 962c34 cf4236 fb6f3b ffaa54 ffd787 fffaca')
const random = rng(1972)

function cube(id, tile, end = null, renderType = undefined) {
  block(id, tile)
  if (end) block(id + '_end', end)
  const textures = end ? { side: path(id), end: path(id + '_end') } : { all: path(id) }
  write(id, {
    parent: 'minecraft:block/' + (end ? 'cube_column' : 'cube_all'),
    ...(renderType && { render_type: renderType }),
    textures,
  })
}
function single(id, tile, end, renderType) {
  cube(id, tile, end, renderType)
  item(id)
  saveJSON('blockstates/' + id, { variants: { '': { model: path(id) } } })
}

// Offset courses, with clipped ends and a few spalls where water has eaten into the mortar.
function courses(p, h, w, level) {
  const out = new Tile()
  for (let y = 0; y < 16; y += h) {
    for (let x = (y / h) % 2 ? -w / 2 : 0; x < 16; x += w) {
      const k = level + (random() < .35 ? 1 : 0)
      for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) {
        let c = k
        if (j === 0 || i === 0) c -= 2
        else if (j === 1 || (i === 1 && random() < .52)) c++
        else if (j === h - 1 || i === w - 1) c--
        if (random() < .12) c += random() < .62 ? -1 : 1
        out.dot(x + i, y + j, p[c])
      }
      out.line(x + 2, y + 2, x + 2 + Math.floor(random() * (w - 4)), y + 2, p[k + 1])
      out.dot(x + w - 2, y + h - 2, p[k - 1])
    }
  }
  return out
}

const hull = courses(deep, 8, 8, 3)
for (const [x, y] of [[1, 7], [9, 7], [5, 15], [13, 15]])
  hull.dot(x, y, teal[2]).dot(x, y - 1, teal[4]).dot(x + 1, y, deep[2])
single('aegir_pressure_tiles', hull)
single('iberian_salt_bricks', courses(salt, 4, 8, 4))

const rib = new Tile().map(x =>
  deep[[0, 4, 5, 3, 2, 1, 2, 3, 3, 2, 1, 2, 3, 5, 4, 0][x]])
for (const x of [0, 10]) {
  const shades = x ? [1, 3, 5, 4, 2, 0] : [0, 4, 5, 3, 2, 1]
  shades.forEach((k, u) => rib.rect(x + u, 0, 1, 16, teal[k]))
}
for (const y of [1, 12]) {
  rib.rect(0, y - 1, 16, 4, deep[0]).rect(0, y, 16, 1, brass[5])
    .rect(0, y + 1, 16, 1, brass[3]).rect(2, y, 2, 2, brass[1])
    .rect(12, y, 2, 2, brass[1]).dot(2, y, brass[7]).dot(12, y, brass[7])
}
rib.rect(7, 5, 2, 6, teal[2]).rect(7, 6, 2, 3, teal[4])
const cap = frame(new Tile(16, 16, deep[1]), teal)
frame(cap, brass, 3)
cap.rect(6, 6, 4, 4, teal[2]).rect(6, 6, 4, 1, teal[5])
single('aegir_rib', rib, cap)

// Current marks repeat from face to face. Four slow frames move the glint along each wave.
const currents = new Tile(16, 64)
for (let i = 0; i < 4; i++) {
  const stripe = new Tile(16, 16, deep[1])
  for (const [y, k] of [[0, 0], [1, 5], [2, 3], [3, 2], [12, 0], [13, 3], [14, 4], [15, 1]])
    stripe.rect(0, y, 16, 1, deep[k])
  for (let x = 0; x < 16; x++) {
    const a = [7, 7, 6, 6, 5, 5, 5, 6, 7, 8, 9, 9, 9, 8, 8, 7][x]
    stripe.dot(x, a - 1, seaLight[2]).dot(x, a, seaLight[4])
      .dot(x, a + 1, seaLight[(x + i * 4) % 16 < 4 ? 7 : 5]).dot(x, a + 2, seaLight[2])
  }
  currents.put(stripe, 0, 16 * i)
}
const crest = frame(new Tile(16, 16, deep[1]), deep)
crest.sprite(2, 2, [
  '.....aa.....', '....abbc....', '...ab..bc...', '..ab.aa.bc..',
  '.ab.abba.bc.', 'ab.abccba.bc', 'ab.abccba.bc', '.ab.abba.bc.',
  '..ab.aa.bc..', '...ab..bc...', '....abbc....', '.....cc.....',
], { a: seaLight[3], b: seaLight[5], c: seaLight[2] })
single('aegir_current_inlay', currents, crest)
add('textures/block/aegir_current_inlay.png.mcmeta',
  JSON.stringify({ animation: { frametime: 9, interpolate: true } }, null, 2) + '\n')

const grille = frame(new Tile(16, 16, deep[0]), teal)
for (let x = 3; x <= 12; x += 3)
  grille.rect(x, 3, 1, 10, seaLight[2]).rect(x, 5, 1, 6, seaLight[5])
for (let y = 2; y <= 12; y += 3)
  grille.rect(2, y, 12, 1, deep[6]).rect(2, y + 1, 12, 1, deep[3])
for (const x of [1, 13]) for (const y of [1, 13])
  grille.rect(x, y, 2, 2, brass[2]).dot(x, y, brass[6])
single('aegir_air_grate', frame(grilleClone(), deep), grille)

function grilleClone() {
  return new Tile().put(grille).rect(6, 4, 4, 8, deep[1])
    .rect(7, 5, 2, 6, seaLight[3]).rect(7, 5, 2, 2, seaLight[6])
}

const sun = frame(new Tile(16, 16, salt[3]), salt)
sun.sprite(2, 2, [
  'd...shhs...d', '.h..shhs..h.', '..h.shhs.h..', '...shhhhs...',
  'ssshhbbhhsss', 'hxxhbwwbhxxh', 'hxxhbwwbhxxh', 'ssshhbbhhsss',
  '...shhhhs...', '..s.shhs.s..', '.s..shhs..s.', 'd...ssss...d',
], { d: brass[3], h: salt[7], s: salt[1], x: salt[5], b: brass[4], w: brass[7] })
single('iberian_sunstone', sun)

// One leaded tracery pattern carried from the chapel windows onto the lantern room.
function lens(p, clear) {
  const t = new Tile()
  for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
    const u = Math.min(x, 15 - x), v = Math.min(y, 15 - y)
    const k = u + v
    let c = 0
    if (!u || !v) c = brass[0]
    else if (u === 1 || v === 1) c = brass[(x + y < 15 ? 4 : 2)]
    else if (u === v && k < 9) c = brass[2]
    else if (k === 8) c = brass[0]
    else if (k === 9) c = brass[x < 8 ? 6 : 4]
    else if (u === 7 || v === 7) c = p[k > 10 ? 7 : 5]
    else if (clear && u === v) c = red[3]
    else if (!clear) c = p[k > 10 ? 5 : k > 6 ? 3 : 2]
    else if (u === 2 && (y + x) % 3 === 0) c = red[4]
    if (u === 7 && v === 7) c = p[clear ? 6 : 7]
    else if (k >= 10 && Math.min(u, v) < 7 && !clear && u === v) c = brass[3]
    t.dot(x, y, c)
  }
  return t
}
single('iberian_rose_window', lens(red, true), null, 'minecraft:cutout')
const lamp = 'iberian_signal_lamp'
for (const lit of [false, true]) {
  const pane = lens(lit ? glass : red.slice(0, 5).concat(red[3], red[4], red[5]), false)
  const finial = frame(new Tile(16, 16, brass[0]), brass)
  frame(finial, brass, 3)
  finial.rect(6, 6, 4, 4, lit ? glass[4] : red[2]).rect(7, 7, 2, 2, lit ? glass[7] : red[4])
  cube(lit ? lamp + '_lit' : lamp, pane, finial)
}
item(lamp, { parent: path(lamp + '_lit') })
saveJSON('blockstates/' + lamp, { variants: {
  'lit=false': { model: path(lamp) },
  'lit=true': { model: path(lamp + '_lit') },
} })

// Sealed clutch control. The projecting aqua plunger sits flush and turns amber when latched.
// Rings, colour and the pause glyph are visible both from the deck and through water.
const key = 'aegir_pressure_switch'
for (const pressed of [false, true]) {
  const name = pressed ? key + '_on' : key
  const p = pressed ? glass : seaLight
  const wall = frame(new Tile(16, 16, deep[2]), teal)
  wall.rect(0, 6, 16, 1, brass[6]).rect(0, 7, 16, 1, brass[3]).rect(0, 8, 16, 1, deep[0])
    .rect(0, 9, 16, 1, deep[4]).rect(0, 13, 16, 1, deep[0])
    .rect(5, 8, 6, 5, brass[1]).rect(6, 9, 4, 3, p[2]).rect(6, 9, 4, 2, p[5])
    .rect(0, 0, 16, 4, p[3]).rect(0, 0, 16, 1, p[6]).rect(0, 2, 16, 1, p[4])
    .rect(0, 4, 16, 1, brass[5]).rect(0, 5, 16, 1, brass[2])
  for (const x of [1, 13]) wall.rect(x, 9, 2, 3, teal[1]).dot(x, 9, brass[6]).dot(x, 10, brass[3])
  block(name, wall)
  const lid = frame(new Tile(16, 16, deep[1]), teal)
  frame(lid, brass, 2)
  lid.rect(4, 4, 8, 8, p[2]).rect(4, 4, 8, 1, p[5]).rect(4, 5, 1, 6, p[4]).rect(5, 5, 6, 6, p[3])
  if (pressed) lid.rect(6, 6, 1, 4, p[7]).rect(9, 6, 1, 4, p[7])
  else lid.sprite(6, 5, ['x...', 'xx..', 'xxx.', 'xxxx', 'xx..', 'x...'], { x: p[7] })
  block(name + '_top', lid)
  const capHeight = pressed ? 13 : 16
  const side = face('wall', [4, 0, 12, capHeight - 12])
  write(name, {
    parent: 'minecraft:block/block',
    textures: { particle: path(name), wall: path(name), lid: path(name + '_top') },
    elements: [
      box([0, 0, 0], [16, 10, 16], 'wall', { up: 'lid', down: 'lid' }),
      box([2, 10, 2], [14, 12, 14], 'wall', { up: 'lid', down: null }),
      box([4, 12, 4], [12, capHeight, 12], 'wall',
        { down: null, up: 'lid', north: side, east: side, south: side, west: side }),
    ],
  })
}
item(key)
saveJSON('blockstates/' + key, { variants: {
  'powered=false': { model: path(key) },
  'powered=true': { model: path(key + '_on') },
} })
