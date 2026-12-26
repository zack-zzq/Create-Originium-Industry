import { saveModel } from './assets.mjs'
import { alloy, block, brass, casing, frame, iron, item, path, write } from './workshop.mjs'
import { crystal, sprite } from './swatches.mjs'

// Chipped matrix held in the alloy collar. The bright seam sits directly below
// the base of a bud, leaving smaller veins visible around a mature cluster.
const bed = 'originium_crystal_bed'
const plate = frame(sprite([
  '0000000000000000',
  '0000000000000000',
  '0000000000000000',
  '0003444321033000',
  '000234321a143100',
  '000211210b033200',
  '00130a01bc016400',
  '001541bdfdb02100',
  '0024310ce011ab00',
  '0021120d10a01400',
  '001361c014321300',
  '00351b0134431200',
  '0004013255321000',
  '0012244554322100',
  '0000000000000000',
  '0000000000000000',
], crystal), alloy)
for (const x of [1, 12]) for (const y of [1, 12]) {
  plate.rect(x, y, 3, 3, brass[2]).rect(x, y, 3, 1, brass[6])
    .rect(x, y + 1, 2, 1, brass[4]).dot(x + 1, y + 1, alloy[1]).dot(x, y + 2, brass[3])
}
block(bed + '_top', plate)

// Air enters through louvres between the jaws. Matching posts continue up
// from the timber sleeve so the edge of a long growing row reads as one rail.
const side = casing(alloy)
side.rect(2, 2, 12, 7, alloy[0]).rect(2, 9, 12, 1, alloy[2])
for (const y of [3, 6]) {
  side.rect(3, y, 10, 1, iron[4]).rect(3, y + 1, 10, 1, iron[2])
    .rect(4, y, 4, 1, iron[5]).dot(10, y, iron[6])
}
side.rect(0, 8, 16, 1, alloy[4]).rect(0, 9, 16, 1, alloy[2])
for (const x of [1, 12]) {
  side.rect(x, 0, 3, 11, brass[1]).rect(x, 0, 2, 10, brass[3])
    .rect(x, 1, 1, 8, brass[5]).rect(x, 0, 3, 1, brass[6])
    .dot(x + 1, 2, alloy[1]).dot(x + 1, 8, alloy[1]).dot(x, 9, brass[4])
}
block(bed, side)
write(bed, {
  parent: path('template/machine'),
  textures: {
    front: path(bed), back: '#front', side: '#front',
    top: path(bed + '_top'), bottom: path('casing_lid'),
  },
})
item(bed)
saveModel('blockstates/' + bed, { variants: { '': { model: path(bed) } } })
