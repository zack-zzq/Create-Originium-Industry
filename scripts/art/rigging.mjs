import { armoury, pose } from './armoury.mjs'
import { ramp } from './swatches.mjs'

// Work in grip coordinates. X follows the shaft, Y is the cutting plane and
// the two large faces look along Z. All moving groups stay in this same frame.
export const sides = skin => skin ? { north: skin, south: skin } : {}
export const caps = skin => skin ? { west: skin, east: skin } : {}
export const pair = [-1, 1]
export function rig(name, center, light, steel, inlay, hide) {
  const finish = {}
  if (steel) Object.assign(finish, ramp('HIJKLMN', steel))
  if (inlay) Object.assign(finish, ramp('ABCDEFG', inlay))
  if (hide) Object.assign(finish, ramp('hijklmn', hide))
  const m = armoury(name, center, light, finish)
  const pieces = { steel: [] }
  const gold = { ...m.brass, uv: [4, 0, 8, 4] }
  const tint = { ...m.glass, rotation: 90 }
  // Free-standing rectangular rivets, bezels and ribs. Dimensions are full widths.
  function bar(part, skin, x, y, z, w, h, d, a = 0, face, axis = 'z', pivot = [x, y, z]) {
    if (Math.min(w, h, d) <= 0 || ![0, -22.5, 22.5, 45, -45].includes(a))
      throw Error('Invalid geometry for ' + name + '/' + part)
    const stream = pieces[part] ??= []
    stream.push(m.block([x - w / 2, y - h / 2, z - d / 2],
      [x + w / 2, y + h / 2, z + d / 2], skin, face?.texture ? sides(face) : face ?? {}, pivot, a, axis))
  }
  const arm = (p, skin, x, y, w, h, d, a, face) => bar(p, skin, x, y, 0, w, h, d, a, face)
  const rod = (x, end, r, skin, p = 'steel', tip = m.pin) =>
    bar(p, { ...skin, rotation: 90 }, (x + end) / 2, 0, 0, end - x, 2 * r, 2 * r, 0, caps(tip))
  const dial = (p, skin, x, y, r, depth, face, a = 0) => arm(p, skin, x, y, 2 * r, 2 * r, 2 * depth, a, face)
  // Preserve the hole through the ring. Breaks in the circumference reveal the axle.
  function rim(p, skin, x, y, r, w, d, steps = 8, start = 0) {
    for (let k = start; k < steps + start; ++k) {
      const a = k * Math.PI / 4
      const dx = Math.cos(a), dy = Math.sin(a)
      const vertical = !(k % 4)
      const len = (r + w / 2) * .832
      arm(p, skin, x + dx * r, y + dy * r, vertical ? w : len, vertical ? len : w,
        d + (k % 2 ? .0625 : 0), k % 2 ? (k % 4 === 1 ? -45 : 45) : 0)
    }
  }
  function gear(p, x, y, r, depth, teeth = true, skin = m.brass) {
    dial(p, skin, x, y, r * .77, depth * .5, null, 45)
    dial(p, gold, x, y, r * .86, depth * .5 + .0625)
    if (teeth) for (const a of [0, 45]) for (const vertical of [true, false]) {
      arm(p, skin, x, y, r * (vertical ? .49 : 2.39), r * (vertical ? 2.39 : .49), depth - a / 240, a)
    }
  }
  function finishModel(scale, tilt = 135, view = [13, 198], hidden = [], adjust = [0, 0, 0]) {
    m.bake(pieces, {
      gui: pose([...view, tilt], adjust, scale),
      ground: pose([0, 0, 21], [0, 3, 0], Math.min(.53, scale * .67)),
      fixed: pose([0, 0, 180 - tilt], [0, 0, 0], scale),
      third: pose([0, 90, 74], [0, 7.8, -4], .83),
      first: pose([0, 64, 67], [0, 3, 0], .7),
    }, hidden.length ? Object.keys(pieces).filter(x => !hidden.includes(x)) : undefined)
  }
  return { ...m, gold, tint, bar, arm, rod, dial, rim, gear, finishModel }
}
