import { saveModel } from './assets.mjs'
import { sprite, workshop, ramp } from './swatches.mjs'
import { face, box } from './workshop.mjs'

export const pose = (rotation, translation, scale) => ({ rotation, translation, scale: [scale, scale, scale] })

// The same four strips as the workshop tools. Keep one texel wide highlights,
// hard dark edges, and four by four inspection caps legible in a hotbar slot.
export function armoury(name, center, glass, finish = {}) {
  const skin = 'create_originium_industry:item/' + name
  sprite([
    'hklhbeeaBFEC1573',
    'iljhdgfCEGED3674',
    'klihcefbCFDC2573',
    'hkjibdecDFCB1342',
    'hklhceebCEDB2463',
    'jkihbddbBDCB2562',
    'ljihbccaBCCB1342',
    'hjihabbaABBA1221',
    '66898876HJJH1bb1',
    '78999876JLKJbdca',
    '67787654IKJHaced',
    '45564333HHIH1aa1',
    '1vw1vwwvHMMH1341',
    'wxywxyxwJNNJ4762',
    'vxzwyzyxIMLJ3562',
    '1wv1wwvvHHIH1221',
  ], {
    ...workshop,
    ...ramp('HIJKLMN', '121823 182632 2b3545 394c60 51647a 587786 779dae'),
    ...ramp('vwxyz', glass),
    ...finish,
  }).save('item/' + name)

  const tile = (u, v, w = 4, h = 4) => face('skin', [u, v, u + w, v + h])
  const metal = {
    leather: tile(0, 0, 4, 8), brass: tile(4, 0, 4, 8),
    copper: tile(8, 0, 4, 8), iron: tile(12, 0, 4, 8),
    edge: tile(0, 8, 8), blue: tile(8, 8), nut: tile(12, 8),
    lens: tile(0, 12), glass: tile(4, 12), slot: tile(8, 12), pin: tile(12, 12),
  }
  const local = p => p.map((x, i) => x + 8 - center[i])
  function block(from, to, material, overrides = {}, pivot, angle, axis = 'z') {
    const rotation = angle ? { origin: local(pivot), axis, angle } : undefined
    if (![...local(from), ...local(to)].every(x => x >= -16 && x <= 32)) throw Error('Oversized ' + name)
    return box(local(from), local(to), material, overrides, rotation)
  }
  // A shared grip-space origin keeps the baked inventory assembly and all
  // moving pieces in register, including a resource pack's replacement skin.
  function bake(pieces, { gui, ground, fixed, third, first }, visible) {
    const children = Object.fromEntries(Object.entries(pieces).map(([part, elements]) => [
      part, { parent: 'minecraft:block/block', textures: { skin, particle: skin }, elements },
    ]))
    saveModel('models/item/' + name, {
      loader: 'neoforge:composite', textures: { particle: skin }, children, item_render_order: visible,
      display: { gui, ground, fixed,
        thirdperson_righthand: third, thirdperson_lefthand: third,
        firstperson_righthand: first, firstperson_lefthand: first },
    })
  }
  return { block, bake, ...metal }
}
