import { held, motion } from './held.mjs'
import { sprite, ramp, workshop } from './swatches.mjs'
import { box, face } from './workshop.mjs'

const name = 'aegir_tidesplitter'
const item = 'create_originium_industry:item/' + name
const palette = {
  ...workshop,
  ...ramp('HIJKLMN', '101721 172634 233c50 2f5565 427681 559ba0 84c8bf'),
  ...ramp('OPQRSTU', '36414b 617780 81969b acbfc0 d1dcda e5eeea fffff2'),
  ...ramp('VWXYZ', '087078 1eafb1 67e4db b8ffef effff6'),
  ...ramp('vwxyz', '46212a 772332 a33640 c85045 e07a54'),
}
sprite([
  'HKJIQRSTSTUSvxyw',
  'IJJHPQSSRTSTwxzw',
  'HKJIPOQRRTSTvxww',
  'IJIHQSTRSTUSwyxv',
  'IKJIPQRQRTSRwxww',
  'HJIIOQQRRTSTvwxv',
  'IKJHPQQSQSTSvxyw',
  'HIIIOPQRRTSRwxxv',
  'JLLJbefcVWXVHPOH',
  'ILLKdfgeWYYXQSRP',
  'HKKJcefdXZZYQUTQ',
  'HJIJbdccVWXWHPQH',
  'HHIHIJKILNMKHbdH',
  'HJKHKMMJMNMLbeeb',
  'IKLJKLLKMNMLcefb',
  'HHIHIJKILNMKHbdH',
], palette).save('item/' + name)

const swatch = (u, v, w = 4, h = 8) => face('skin', [u, v, u + w, v + h])
const dark = swatch(0, 0), steel = swatch(4, 0), white = swatch(8, 0), wrap = swatch(12, 0)
const enamel = swatch(0, 8, 4, 4), gold = swatch(4, 8, 4, 4), surf = swatch(8, 8, 4, 4)
const bolt = swatch(12, 8, 4, 4), dial = swatch(12, 12, 4, 4)
const tilted = (a, b, texture, pivot, angle) =>
  box(a, b, texture, {}, { origin: [...pivot, 8], axis: 'z', angle })
const ring = (y, h, r, skin, cap = bolt) => box(
  [8 - r, y, 8 - r], [8 + r, y + h, 8 + r], skin, { up: cap, down: cap })
const body = [
  // Counterweight, braided binding, bronze stops.
  ring(-.625, 1.125, 1.375, dark),
  ring(.5, .5, 1.125, gold),
  ring(1, 5.25, .9375, wrap),
  ring(3.25, .5, 1, dark),
  ring(5.75, .625, 1.125, gold),
  // Swept flukes leave clearance for the hand below the brass pivot.
  tilted([2.5, 6.25, 7], [7.125, 7.875, 9], dark, [7, 7], -22.5),
  tilted([8.875, 6.25, 7], [13.5, 7.875, 9], dark, [9, 7], 22.5),
  tilted([2.25, 7.45, 6.875], [5.125, 8.25, 9.125], white, [7, 7], -22.5),
  tilted([10.875, 7.45, 6.875], [13.75, 8.25, 9.125], white, [9, 7], 22.5),
  box([6, 6.375, 6.5], [10, 9.75, 9.5], enamel),
  box([6.625, 6.75, 6.25], [9.375, 9.5, 9.75], gold, { north: dial, south: dial }),
  // A pale, single-edged outer blade runs beside the dark keel.
  box([5.625, 9.5, 7.1875], [10.625, 22.75, 8.8125], steel),
  box([5.75, 10, 6.875], [8.75, 22.5, 9.125], dark),
  box([5.125, 9.5, 7.125], [6.25, 23.5, 8.875], white),
  box([4.875, 11, 7.375], [5.25, 21.5, 8.625], steel),
  box([9.5, 9.25, 7.0625], [10.875, 22.875, 8.9375], white),
  box([10.875, 10.625, 7.4375], [11.5, 22.75, 8.5625], white),
  box([5.5, 22.375, 7.125], [9.125, 25.375, 8.875], enamel),
  box([6.25, 24.875, 7.3125], [8.25, 27.25, 8.6875], steel),
  // The hooked point is offset from the grip.
  tilted([9.375, 22.125, 7.25], [11.125, 28.5, 8.75], white, [10, 22.5], 22.5),
  tilted([5.125, 23.125, 7.0625], [6.625, 28.75, 8.9375], white, [6, 23.125], -22.5),
  box([7.45, 27.25, 7.5625], [8.65, 29.375, 8.4375], white),
  box([6.125, 10.75, 6.75], [8.5, 21.625, 9.25], enamel),
  box([5.375, 10.25, 6.625], [9.5, 11.125, 9.375], gold),
  box([5.375, 21.625, 6.75], [8.625, 22.25, 9.25], gold),
]

// Three tide marks rise through the keel as the spring returns.
const inlay = [0, 1, 2].map(i => {
  const y = 11.625 + 3.375 * i
  return box([6.75, y, 6.5], [7.875, y + 2.75, 9.5], surf)
})
const spring = [
  box([5.75, 8, 6.25], [6.5, 10.125, 9.75], steel),
  box([9.5, 8, 6.25], [10.25, 10.125, 9.75], steel),
  box([5.625, 9.75, 6.375], [10.375, 10.5, 9.625], dark, { north: bolt, south: bolt }),
  box([7.375, 7.5, 6.125], [8.625, 8.75, 9.875], surf),
]
motion('tide_body', name, body)
motion('tide_guard', name, spring)
for (let i = 0; i < 3; i++) motion('tide_channel_' + i, name, [inlay[i]])

const pose = (rotation, translation, scale) => ({ rotation, translation, scale: [scale, scale, scale] })
const display = {
  gui: pose([8, 194, 42], [-2.5, -2.875, 0], .615),
  ground: pose([0, 0, 0], [0, 1.5, 0], .345),
  fixed: pose([0, 180, 0], [0, -3, 0], .51),
  firstperson_righthand: pose([-24, 139, -16], [-.25, 1.64, -1], .52),
  firstperson_lefthand: pose([-24, 139, -16], [-.25, 1.64, -1], .52),
  thirdperson_righthand: pose([17, 100, 0], [0, 2.25, .75], .94),
  thirdperson_lefthand: pose([17, 100, 0], [0, 2.25, .75], .94),
}
held(name, {
  parent: 'minecraft:block/block', textures: { skin: item, particle: '#skin' },
  display, elements: [...body, ...spring, ...inlay],
}, display)
