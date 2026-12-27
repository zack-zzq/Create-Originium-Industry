import { saveModel } from './assets.mjs'

const item = name => 'create_originium_industry:item/' + name
const hands = ['firstperson_righthand', 'firstperson_lefthand', 'thirdperson_righthand', 'thirdperson_lefthand']

// Keep the complete model for the inventory, item frames and drops. Only a
// held item delegates to the moving parts renderer, preserving the same grip.
export function held(name, base, display, overrides) {
  const textures = { particle: item(name) }
  const perspectives = Object.fromEntries(hands.map(context => [
    context, { parent: 'minecraft:builtin/entity', textures, display: { [context]: display[context] } }
  ]))
  saveModel('models/item/' + name, {
    loader: 'neoforge:separate_transforms', textures, base, perspectives, overrides,
  })
}

export function motion(name, skin, elements) {
  saveModel('models/item/motion/' + name, {
    parent: 'minecraft:block/block', textures: { skin: item(skin), particle: '#skin' }, elements,
  })
}
