import { crystal, sprite } from './swatches.mjs'
import { saveJSON } from './assets.mjs'

// Match the silhouette of crystals in the overworld and the 13-high outline box.
// The same sprite works on a wall, in the player's hand and in a recipe viewer.
const name = 'originium_crystal_cluster'
const texture = 'create_originium_industry:block/' + name
sprite([
  '................',
  '................',
  '................',
  '.......5........',
  '......764.......',
  '.....76543......',
  '.6...655433.....',
  '.753.654323...5.',
  '.6543544322.674.',
  '.45434332206542.',
  '..34333321a5432.',
  '..34322aba3432..',
  '...32aecd322b2..',
  '...2acdb22ac2...',
  '..221a211bc22...',
  '..11111111111...',
], crystal).save('block/' + name)

saveJSON('models/block/' + name, {
  parent: 'minecraft:block/cross',
  render_type: 'minecraft:cutout',
  textures: { cross: texture },
})
saveJSON('models/item/' + name, {
  parent: 'minecraft:item/generated',
  textures: { layer0: texture },
})
