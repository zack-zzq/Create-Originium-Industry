import { saveModel } from './assets.mjs'
import { Tile } from './pixel.mjs'
import { alloy, block, box, brass, copper, frame, frost, iron, item, path, write } from './workshop.mjs'

// The same 16 px grid as the tank jacket. Three copper fins stand proud of
// the dark evaporator, with a brass and glass inspection tube on each face.
const id = 'originium_condenser'
const side = new Tile(16, 16, alloy[1])
for (const [y, p] of [[0, brass], [4, copper], [7, copper], [10, copper], [13, alloy]]) {
  const w = y === 0 ? 3 : y === 13 ? 0 : 1
  side.rect(w, y, 16 - w * 2, 1, p[5]).rect(w, y + 1, 16 - w * 2, 1, p[3])
    .rect(w + 1, y, 2, 1, p[7]).dot(w, y + 1, p[4])
    .dot(15 - w, y, p[4]).dot(14 - w, y + 1, p[2])
}
side.rect(4, 2, 8, 1, alloy[3]).rect(5, 3, 6, 1, iron[2]).dot(5, 2, iron[6])
for (const x of [1, 13]) side.rect(x, 13, 2, 2, iron[1]).dot(x, 13, iron[6]).dot(x, 14, iron[3])
block(id, side)

const lid = frame(frame(frame(new Tile(16, 16, alloy[0]), iron), copper, 1), brass, 3)
for (const x of [3, 11]) for (const y of [3, 11]) {
  lid.rect(x, y, 2, 2, brass[3]).dot(x, y, brass[7]).dot(x + 1, y + 1, brass[2])
}
lid.rect(5, 5, 6, 6, alloy[1]).rect(6, 6, 4, 4, alloy[0]).rect(5, 10, 6, 1, copper[2])
block(id + '_top', lid)

const glass = new Tile(16, 16, brass[1])
glass.rect(6, 3, 4, 10, brass[4]).rect(6, 3, 4, 1, brass[7]).rect(6, 12, 4, 1, brass[2])
  .rect(9, 4, 1, 8, brass[3]).rect(7, 4, 2, 8, frost[0]).rect(7, 5, 2, 6, frost[2])
  .rect(7, 5, 1, 5, frost[5]).dot(7, 6, frost[7]).rect(7, 8, 2, 3, brass[5])
  .dot(7, 8, brass[7]).dot(8, 10, copper[4]).dot(6, 4, brass[6]).dot(6, 11, brass[6])
block(id + '_glass', glass)

const parts = [
  box([0, 0, 0], [16, 3, 16], 'side', { up: 'lid', down: 'bottom' }),
  box([3, 3, 3], [13, 12, 13], 'side', { up: null, down: null }),
  box([4, 12, 4], [12, 14, 12], 'side', { up: null, down: null }),
  box([3, 14, 3], [13, 16, 13], 'side', { up: 'lid', down: 'lid' }),
]
for (const y of [4, 7, 10])
  parts.push(box([1, y, 1], [15, y + 2, 15], 'side', { up: 'lid', down: 'lid' }))
for (const z of [0, 14]) {
  parts.push(box([6, 3, z], [10, 13, z + 2], 'glass', { down: null }))
  parts.push(box([z, 3, 6], [z + 2, 13, 10], 'glass', { down: null }))
}
write(id, {
  parent: 'minecraft:block/block',
  textures: {
    side: path(id), lid: path(id + '_top'), glass: path(id + '_glass'),
    particle: '#side', bottom: path('casing_lid'),
  },
  elements: parts,
})
item(id)
saveModel('blockstates/' + id, { variants: { '': { model: path(id) } } })
