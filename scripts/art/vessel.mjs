import { Tile, pal } from './pixel.mjs'
import { alloy, brass, copper, iron, path, write } from './workshop.mjs'

// The shell is one pressure vessel. Edge bits match ReactorShell.tile.
// A 4 x 4 sheet holds all junctions at the normal 16 texels per block.
const steel = pal('1b191b 272527 302f33 39383d 44434a 514f54 605d60 736e6d 99918a')
const sheet = new Tile(64)
const lid = new Tile(64)
const pits = [
  '4544455544445444',
  '5544454444444445',
  '4455444444443444',
  '4444444434443334',
  '4443444344444444',
  '4433444444544454',
  '4444445444554444',
  '5444455444444444',
  '5444444434444445',
  '4444344433344444',
  '4443344444444444',
  '4444344454443444',
  '5444444455444435',
  '4454444444444444',
  '4554444434444444',
  '4444444433444444',
]

function rivet(t, x, y, p = iron) {
  t.rect(x, y, 2, 2, p[1]).dot(x, y, p[6]).dot(x + 1, y, p[4]).dot(x, y + 1, p[3])
}

// A folded copper lip grips a recessed iron shell. On the long faces the
// light runs through the join. Only the outermost columns carry corner posts.
function wall(left, right, top, bottom) {
  const t = new Tile().map((x, y) => {
    let shade = Number(pits[y][x])
    if (left && x < 5) shade -= x < 4 ? 2 : 1
    if (right && x > 9) shade -= x > 11 ? 2 : 1
    if (top && y < 6) shade--
    if (bottom && y > 10) shade--
    return steel[Math.max(1, shade)]
  })
  // A narrow, dark rolled joint joins two courses of plate.
  if (!top) t.rect(0, 0, 16, 1, steel[6]).rect(0, 1, 16, 1, steel[3])
  if (!bottom) t.rect(0, 15, 16, 1, steel[1]).rect(0, 14, 16, 1, steel[3])
  if (!left) t.rect(0, 0, 1, 15, steel[5])
  if (!right) t.rect(15, 0, 1, 15, steel[2])

  for (const side of [0, 1]) {
    if (side ? !right : !left) continue
    for (let i = 0; i < 4; i++) {
      const x = side ? 15 - i : i
      const value = (side ? [2, 3, 5, 0] : [5, 4, 2, 0])[i]
      t.rect(x, 0, 1, 16, i === 3 ? steel[1] : copper[value])
      if (i === 1) t.rect(x, 6, 1, 4, copper[value + 1])
    }
    const start = side ? 12 : 0
    if (!top) {
      t.rect(start, 0, 4, 2, alloy[3]).rect(start, 0, 4, 1, alloy[6])
      rivet(t, start + 1, 0)
    }
    if (!bottom) t.rect(start, 14, 4, 2, alloy[1]).rect(start, 14, 4, 1, alloy[4])
  }

  for (const foot of [false, true]) {
    if (foot ? !bottom : !top) continue
    const edge = foot ? 11 : 0
    const ramps = foot ? [0, 5, 3, 2, 1] : [6, 4, 3, 1, 0]
    ramps.forEach((index, y) => t.rect(0, edge + y, 16, 1, index ? copper[index] : steel[0]))
    t.rect(4, edge + (foot ? 1 : 0), 6, 1, copper[foot ? 6 : 7])
    t.rect(5, edge + 2, 3, 1, copper[4])
    for (const x of [0, 12]) {
      if (x ? !right : !left) continue
      t.rect(x, edge, 4, 5, brass[1]).rect(x, edge, 4, 1, brass[6])
        .rect(x, edge + 1, 4, 2, brass[4]).rect(x, edge + 3, 4, 1, brass[3])
      rivet(t, x + 1, edge + 1)
    }
    if (!left) {
      t.rect(0, edge, 1, 4, copper[3])
      t.dot(0, edge, copper[5])
    }
    if (!right) t.rect(15, edge, 1, 4, copper[1])
  }
  return t
}

function cap(left, right, top, bottom) {
  const t = new Tile().map((x, y) => {
    const edge = Math.min(left ? x : 16, right ? 15 - x : 16, top ? y : 16, bottom ? 15 - y : 16)
    if (edge < 3) return copper[(x + y < 15 ? [6, 4, 2] : [3, 4, 1])[edge]]
    if (edge === 3) return steel[1]
    if (x === 15 || y === 15) return steel[2]
    if (x === 0 || y === 0) return steel[6]
    return steel[Number(pits[x][y])]
  })
  for (const x of [0, 12]) for (const y of [0, 12]) {
    if (!(x ? right : left) || !(y ? bottom : top)) continue
    t.rect(x, y, 4, 4, brass[2]).rect(x, y, 4, 3, brass[4]).rect(x, y, 4, 1, brass[6])
    rivet(t, x + 1, y + 1)
  }
  // Inspection plug on a single-column tank or in the centre of a 3×3 roof.
  if (left === right && top === bottom) {
    t.rect(5, 4, 6, 8, steel[0]).rect(4, 5, 8, 6, steel[0])
      .rect(6, 5, 4, 6, brass[3]).rect(5, 6, 6, 4, brass[4])
      .rect(6, 5, 4, 1, brass[6]).rect(6, 7, 4, 2, brass[1]).rect(6, 9, 4, 1, brass[5])
  }
  return t
}

for (let mask = 0; mask < 16; mask++) {
  const edges = [1, 2, 4, 8].map((bit) => !!(mask & bit))
  const u = (mask & 3) * 16
  const v = (mask >> 2) * 16
  sheet.put(wall(...edges), u, v)
  lid.put(cap(...edges), u, v)
}
sheet.save('block/reactor/vessel_side')
lid.save('block/reactor/vessel_cap')
write('reactor/vessel', {
  parent: 'minecraft:block/cube_bottom_top',
  textures: {
    side: path('reactor/vessel_side'),
    top: path('reactor/vessel_cap'),
    bottom: '#top',
    particle: '#side',
  },
})
