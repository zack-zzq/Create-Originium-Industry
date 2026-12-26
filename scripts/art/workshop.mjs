import { pal, Tile } from './pixel.mjs'
import { saveModel } from './assets.mjs'

// Metal ramps used on the broad faces of a block. Save pure white for specular highlights.
export const iron = pal('282828 393937 52524f 65655f 797974 8a8b85 a5a59c c7c7bb')
export const alloy = pal('201d1e 302c2d 3e3839 504a4b 60595b 746e70 8c8787 a79f9e')
export const brass = pal('46271d 663c26 905631 ae7140 c99151 deaa61 edc378 f8d792')
export const copper = pal('4c281f 682f24 853d2a 9f5039 b96547 cf7956 dd916e ebb290')
export const wood = pal('302117 402a19 523621 624229 714f31 825c3a 946f49 a37f59')
export const canvas = pal('473632 695749 8e7e6a a49980 b4aa95 c6bca7 d4cbb7 e6dece')
export const frost = pal('1f3544 2c5062 447087 5994ae 79bdd8 96d3e5 b9e8f0 e7f7f5')
export const block = (name, t) => t.save('block/' + name)

export function frame(t, p, edge = 0) {
  const n = 16 - edge * 2
  t.rect(edge, edge, n, 1, p[5]).rect(edge, edge + 1, n, 1, p[3])
  t.rect(edge, 14 - edge, n, 1, p[4]).rect(edge, 15 - edge, n, 1, p[2])
  t.rect(edge, 1 + edge, 1, n - 2, p[4]).rect(edge + 1, edge + 1, 1, n - 2, p[3])
  t.rect(14 - edge, edge + 1, 1, n - 2, p[3]).rect(15 - edge, edge + 1, 1, n - 2, p[2])
  for (const x of [edge, 14 - edge]) {
    t.rect(x, edge, 2, 1, p[6]).rect(x, 15 - edge, 2, 1, p[3])
    t.dot(x, edge + 1, p[5]).dot(x, 14 - edge, p[4])
  }
  return t
}

// Boards in shadow immediately inside the two-pixel frame, occasional split grain.
export function casing(rim, panel = wood, turn = false) {
  const grain = [2, 2, 4, 3, 4, 5, 3, 4, 3, 2, 4, 3, 5, 3, 4, 2]
  const t = new Tile(16).map((x, y) => {
    const [u, v] = turn ? [y, x] : [x, y]
    let i = grain[u]
    if ((u === 4 && v > 9) || (u === 11 && v < 9) || (u === 7 && v < 6)) i--
    if ((u === 8 && v > 7) || (u === 3 && v < 8)) i++
    if (x === 2 || x === 13 || y === 13) i--
    if (y === 2) i = 1
    return panel[Math.max(i, 0)]
  })
  return frame(t, rim)
}

export const path = (id) => 'create_originium_industry:block/' + id
export const write = (id, data) => saveModel('models/block/' + id, data)
export const item = (id, options = {}) => saveModel('models/item/' + id, { parent: path(id), ...options })
export const face = (texture, uv, rotation = 0) => ({
  texture: '#' + texture,
  ...(uv && { uv }),
  ...(rotation && { rotation }),
})

// Leave UVs at Minecraft's unit scale unless a face samples a specific patch.
// A null face removes the hidden side of an adjoining part.
export function box(from, to, texture, overrides = {}, rotation) {
  const faces = {}
  for (const side of ['north', 'south', 'east', 'west', 'up', 'down']) {
    const material = side in overrides ? overrides[side] : texture
    if (material) faces[side] = typeof material === 'string' ? face(material) : material
  }
  return { from, to, faces, ...(rotation && { rotation }) }
}

// North-facing square frame with a real opening.
export function surround(start, end, width, z, back, material, front = material) {
  const a = start + width
  const b = end - width
  return [
    box([start, b, z], [end, end, back], material, { north: front }),
    box([start, start, z], [end, a, back], material, { north: front }),
    box([start, a, z], [a, b, back], material, { north: front, down: null, up: null }),
    box([b, a, z], [end, b, back], material, { north: front, down: null, up: null }),
  ]
}

export function horizontal(name, property, values) {
  const variants = {}
  for (const [i, value] of values.entries()) {
    const model = path(i ? name + '_' + value : name)
    for (const [facing, y] of Object.entries({ north: 0, south: 180, west: 270, east: 90 }))
      variants['facing=' + facing + ',' + property + '=' + value] = { model, ...(y && { y }) }
  }
  saveModel('blockstates/' + name, { variants })
}
