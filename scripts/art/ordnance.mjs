import { pair, rig } from './rigging.mjs'

// All receivers keep their master grip at (0,0,0). Cartridges seat at the
// same local points that the free wrist visits during the reload clock.
function pistol(m, short = false) {
  const { arm, dial, blue, brass, gold, leather, iron, pin, nut } = m
  arm('steel', blue, .125, .125, 2.625, 6.625, 2.375, -22.5)
  arm('steel', leather, -.25, -.5, 2.6875, 4.375, 2.6875, -22.5, nut)
  arm('steel', brass, -1, -2.625, 3.0625, .875, 2.9375, -22.5)
  arm('steel', iron, -1.375, -3.375, 3.125, .875, 2.8125, -22.5)
  dial('steel', gold, .25, 1.0625, .6875, 1.4375, pin)
  arm('steel', blue, 3.125, -.4375, 4.6875, .5625, .875)
  arm('steel', iron, 5.25, .5625, .625, 2.4375, .9375, -22.5)
  arm('trigger', gold, 2.9375, 1.0625, .75, 1.625, .625, 22.5)
  arm('steel', blue, short ? 4.625 : 7, 2.875, short ? 14 : 19, 2.75, 2.5, 0, m.slot)
  arm('steel', iron, short ? 5 : 7, 4.25, short ? 13.125 : 18, .5625, 2.625)
  dial('steel', brass, -.6875, 2.75, 1.1875, 1.5625, nut, 45)
}
function cell(m, x, y, d, liquid = false) {
  const { arm, bar, blue, brass, iron, glass, slot, lens } = m
  arm('mag', blue, x, y, d, 4.5, 2.25, 0, slot)
  arm('mag', brass, x, y - 1.5, d + .1875, .5, 2.375)
  arm('mag', iron, x, y - 2.1875, d + .3125, .75, 2.625)
  const total = liquid ? 2 : 1
  for (let i = 0; i < total; ++i)
    bar('charge', glass, x + (i + .5 - total / 2) * 1.75, y, 0, 1.0625, 2.125, 2.5, 0, lens)
}

// AG07. Long naval ink rifle. Recessed cheekpiece, two hinged dust caps,
// open-frame stock, squid charm and a deployable folding bipod.
{
  const m = rig('aegir_inkfall', [9, 2, 0], '351e63 6536b3 8a67ed c8acff ffe8ff',
    '101222 19192d 27243e 36344e 514d6f 68618b a2a0c9',
    '26154a 41245f 5f3799 714ab4 9464d6 c399fa ddc2ff')
  const { arm, bar, gear, dial, finishModel, blue, iron, edge, leather, brass, gold,
    copper: indigo, nut, pin, glass, lens, slot } = m
  pistol(m, true)
  arm('steel', blue, -7.875, 3.1875, 11.875, 2.6875, 2.8125, 0, slot)
  arm('steel', leather, -9.25, 4.5625, 8.75, 1.3125, 2.9375)
  arm('steel', blue, -12.875, .75, 2.875, 5.125, 2.9375)
  arm('steel', iron, -14.25, 1, 1.125, 7.5, 3.1875)
  arm('steel', blue, -7.375, -.75, 9.75, 1.5, 2.625, -22.5)
  arm('steel', blue, -3.375, -2, 3.5, 1.625, 2.5)
  arm('steel', indigo, -11.25, 2, 3.125, .6875, 2.9375, -45)
  arm('steel', iron, -4.5, 1.125, 3.75, 1.6875, 2.5, 45)
  arm('steel', blue, 14, 2.875, 7.25, 1.875, 2.1875)
  arm('steel', brass, 11.75, 3.0625, 1.0625, 2.6875, 2.875)
  arm('barrel', iron, 20.875, 3.375, 17.875, 1.375, 1.375)
  arm('barrel', blue, 29.875, 3.375, 5.625, 2.125, 2.125, 0, { east: slot })
  arm('barrel', brass, 27.875, 3.375, .6875, 2.25, 2.25)
  arm('barrel', iron, 32.375, 3.375, .9375, 2.25, 2.25, 0, { east: lens })
  for (const i of [-.75, 6.625]) {
    arm('steel', brass, i, 5, 1.125, 1.875, 1.875)
    arm('steel', iron, i, 6.625, 1.125, 3.25, 3.1875, 0, nut)
  }
  arm('steel', blue, 3, 6.625, 13.625, 2.5, 2.5)
  for (const x of [-3, 9.125]) {
    arm('steel', blue, x, 6.625, 2.625, 3.75, 3.75)
    const s = x < 0 ? -1 : 1
    arm('light', glass, x + s * 1.3125, 6.625, .5, 3, 3, 0, { east: lens, west: lens })
    arm(s < 0 ? 'rear' : 'front', iron, x + s * 1.625, 8.6875, 1.1875, 1, 2.625, 0, pin)
    arm(s < 0 ? 'rear' : 'front', blue, x + s * 2.875, 9.6875, 3.4375, .6875, 3.625, s * 22.5, slot)
  }
  gear('wheel', 3, 6.625, 1.4375, 3.25)
  dial('steel', iron, 3, 6.625, .9375, 1.75, nut, 45)
  arm('bolt', iron, 4.875, 3.125, 5.375, 1, 2.875, 0, slot)
  bar('bolt', brass, 2.625, 3, 2.125, .75, .875, 2)
  bar('bolt', blue, 2.625, 3, 3.25, 1.375, 1.375, 1.375, 45, nut)
  cell(m, 8.125, .5, 3.375)
  for (const s of pair) {
    const p = s > 0 ? 'port' : 'starboard'
    bar(p, blue, 18.625, 1.25, s * 1.125, 7.875, .875, .875, 0, slot)
    bar(p, iron, 22.375, 1.25, s * 1.125, 1.25, 1.3125, 1.375)
    bar('steel', brass, 15, 1.4375, s * 1.25, 1.75, 1.75, 1.0625, 0, nut)
  }
  arm('charm', brass, -9.5, -1.75, .5, 2.875, .5)
  dial('charm', edge, -9.5, -3.4375, 1.0625, .9375, lens, 45)
  for (const x of [-1, 0, 1])
    arm('charm', indigo, -9.5 + x * .75, -4.625, .4375, 1.6875, .5625, x * 22.5)
  arm('flash', glass, 32.625, 3.375, .625, 1.875, 1.875, 0, { east: lens })
  finishModel(.426, 143, [12, 198], ['flash'])
}

// AG11. A fan of ivory fins and a separate nacre buckler for the other
// wrist. The inventory groups the pair together, under-barrel for clarity.
{
  const m = rig('aegir_lionfish', [8, 0, 0], '482f8d 784dc4 b482ff e9bbff fff2ff',
    '14152b 202339 292d48 3a4060 515975 73799c a7acc8',
    '685f70 8f8594 b0abc2 c5c2d6 dad6e2 f4eaf4 fffcea')
  const { arm, bar, gear, dial, finishModel, blue, iron, edge, brass, gold,
    copper: pearl, nut, pin, lens, glass, slot } = m
  pistol(m, true)
  // Lower armour plate doubles as a knuckle guard.
  arm('steel', blue, 3.875, -3, 9.875, 1, 1.375, 0, slot)
  arm('steel', brass, 10, -.875, 1.125, 6.375, 1.375, -45)
  arm('steel', blue, 14.625, 2.5625, 10.25, 3.5, 2.6875)
  arm('steel', gold, 17.5, 1.4375, 9.625, .8125, 2.8125, 0, pin)
  arm('steel', blue, 20.375, 3.375, 7.5, 2.5, 2.3125, -22.5)
  arm('steel', brass, 23.5, 2.5, 4.625, .875, 2.4375, -22.5)
  arm('steel', pearl, 21.375, 3.3125, 6.5, .8125, 2.4375, -22.5)
  for (const s of pair) {
    bar('steel', pearl, 11.625, 3.875, s * 1.5, 11.125, 1.1875, .8125, -22.5)
    bar('steel', brass, 12.625, 3, s * 1.75, 5.5, .6875, .625, -22.5)
    bar('steel', blue, 16.6875, 2.875, s * 1.4375, 2.25, 2.25, .9375, 45, nut)
    bar('light', gold, 16.6875, 2.875, s * 2.0625, 1.25, 1.25, .5, 45, lens)
  }
  for (let i = 0; i < 3; i++) {
    const p = 'fin' + i
    arm(p, i === 1 ? pearl : blue, 7 - i * 1.375, 5.5 + i * 1.125, 8.75 + 1.25 * i, 1.625, 1.8125, -22.5)
    arm(p, gold, 5.375 - 2 * i, 6.9375 + i * 1.125, 6.5, .5625, 1.9375, -22.5)
    arm(p, pearl, 1.875 - 2 * i, 7.75 + i * 1.125, 3.4375, .75, 1.1875, -22.5)
  }
  gear('wheel', 10.875, 4.125, 2.1875, 4.4375)
  dial('steel', blue, 10.875, 4.125, 1.5625, 2.375, nut, 45)
  dial('light', iron, 10.875, 4.125, 1, 2.5, lens)
  arm('barrel', glass, 19.125, 2.1875, 11.375, .625, 2.625)
  arm('flash', glass, 26.25, 2, 3.5, 1.5625, 1.5)
  cell(m, 7.125, .4375, 2.875)
  // The radial fan folds out from a gold boss. Pivot in the compact
  // combined inventory presentation is (10,-8,0).
  arm('shield', blue, 10, -8, 14.375, 6.875, 2.5, 0, slot)
  arm('shield', pearl, 10, -8, 15.875, 5.9375, 2.75)
  arm('shield', pearl, 19, -8, 8.25, 4.375, 2.125)
  arm('shield', iron, 22.75, -8, 7.375, 2.25, 1.8125, 0, slot)
  arm('shield', edge, 26.625, -8, 3.6875, 1.0625, 1.125)
  arm('shield', gold, 16.25, -8, 11.375, .75, 3)
  for (const s of pair) {
    const p = s > 0 ? 'shield_top' : 'shield_bottom'
    arm(p, blue, 6.625, -8 + 3.1875 * s, 9.6875, 2.4375, 2.4375, 0, slot)
    arm(p, gold, 13.0625, -8 + 3.0625 * s, 5.125, 1, 2.625, -s * 22.5)
    arm(p, pearl, 16.4375, -8 + 2.5625 * s, 5.875, 1.0625, 2.375, -s * 22.5)
    for (let i = 0; i < 4; i++) {
      const x = 2.4375 + 2.1875 * i
      arm(p, pearl, x, -8 + s * (3.75 + .125 * i), 2.25, 3.875 - .25 * i, 1.6875, s * 45)
      arm(p, iron, x, -8 + s * (3.375 + .125 * i), .5625, 3.0625 - .25 * i, 1.875, s * 45)
    }
  }
  dial('shield', brass, 8, -8, 3, 1.75, nut, 45)
  dial('shield', pearl, 8, -8, 2.5625, 1.9375, pin)
  dial('shield_eye', gold, 8, -8, 1.6875, 2.1875, lens, 45)
  finishModel(.46, 156, [13, 200], ['flash'])
}

// IB06. True transverse limbs. Two sliding string halves meet the nock
// when the lever cocks, and the vial rack moves with the loading hand.
{
  const m = rig('iberian_dartfrog', [9, 1, 0], '0c3879 1864c0 229efa 6cebff f4ffff',
    '0f142f 1d1e38 302a4e 3d3c60 535175 837b9f b5aec1',
    '372347 563164 784688 945da1 b473ad dd91bd f5c7df')
  const { arm, bar, gear, dial, finishModel, blue, iron, edge, brass, gold,
    copper: violet, nut, pin, lens, glass, slot } = m
  pistol(m)
  arm('steel', iron, 18, 3.375, 12.625, 2.375, 2.75, 0, slot)
  arm('steel', blue, 14.125, 1.375, 9.375, 1.6875, 2.5, 0, slot)
  arm('steel', blue, .9375, 5.5625, 4.375, .6875, 1.125)
  arm('steel', iron, -.8125, 4.875, .875, 1.8125, 1.1875, -22.5)
  arm('steel', brass, 2.5, 4.875, .6875, 1.625, 1.25)
  arm('steel', blue, 5.125, 6.1875, 6.375, 1.875, 1.875)
  for (const x of [2.875, 7.625]) arm('steel', brass, x, 6.1875, .8125, 2.3125, 2.3125)
  arm('light', glass, 8.5625, 6.1875, .875, 2, 2, 0, { east: lens })
  arm('light', glass, 1.9375, 6.1875, .625, 1.6875, 1.6875, 0, { west: lens })
  arm('bolt', violet, 18.875, 4.6875, 12.75, .75, .875)
  arm('tip', glass, 25.875, 4.6875, 2.75, .6875, .6875)
  arm('bolt', iron, 24.4375, 4.6875, 1.625, 1.375, 1.25)
  gear('wheel', 12.75, 3.375, 1.5625, 3.9375)
  dial('light', iron, 12.75, 3.375, 1, 2.125, lens)
  arm('steel', blue, 22.625, 3.4375, 2.875, 3.125, 5, 0, nut)
  for (const s of pair) {
    const p = s === 1 ? 'port' : 'starboard'
    bar(p, blue, 21.75, 3.625, s * 5.625, 1.625, 3.125, 8.75, -s * 22.5, slot, 'y')
    bar(p, iron, 20.5, 5.125, s * 5.875, 1.125, .625, 8, -s * 22.5, null, 'y')
    bar(p, blue, 18.75, 3.9375, s * 10.125, 1.625, 2.5, 5.75, -s * 45, null, 'y')
    bar(p, brass, 16.875, 4, s * 12, 1.9375, 3.25, 1.9375, 0, nut)
    bar(p, glass, 16.875, 5.8125, s * 12, 1.3125, .5625, 1.3125)
    bar('string' + s, edge, 14.45, 4.6875, s * 6, .3125, .3125, 13.125, s * 22.5, null, 'y')
  }
  cell(m, 8.375, .25, 4.125, true)
  finishModel(.526, 143, [25, 211])
}

// IB07. The top rail is an exposed pulse comb above a return conductor.
// A sliding armature races past the teeth and the rear tension loop flexes.
{
  const m = rig('iberian_fulgur', [9, 2, 0], '143390 205dd9 43abff 8af6ff f4feff',
    '111726 1c2031 282f42 394156 505c72 697796 98a8bf',
    '80550b b4800f d6981c eab425 fbd454 ffec92 fff4b7')
  const { arm, bar, gear, dial, finishModel, blue, iron, edge, brass, gold,
    copper: hazard, nut, pin, lens, glass, slot } = m
  pistol(m, true)
  arm('steel', blue, -6.625, 2.8125, 11, 1.3125, 1.5)
  arm('steel', iron, -4.0625, 2.8125, 5.125, 1.875, 2, 0, slot)
  arm('steel', brass, -9.3125, 2.8125, .875, 1.625, 1.875)
  arm('steel', blue, -12.375, 1.625, 3.25, 6.75, 3.625, -22.5, slot)
  arm('steel', iron, -13.25, 1.8125, 1, 7.25, 3.875, -22.5)
  arm('steel', hazard, -11.25, 3, 1.375, .6875, 3.6875)
  arm('steel', blue, -1.6875, 1.125, 1.4375, 4.625, 2.25, 22.5, nut)
  arm('steel', blue, 8.875, 3.25, 10.75, 5.0625, 4, 0, slot)
  arm('steel', iron, 12.625, 3.25, 2.25, 5.25, 4.375)
  arm('steel', hazard, 11.75, 3.25, .6875, 5.125, 4.25)
  arm('steel', blue, 8.5, 6.25, 6.5, 2.5, 3.0625, 0, slot)
  for (let i = 0; i < 4; i++)
    arm('steel', iron, 6.1875 + i * 1.5, 6.375, .6875, 2.6875, 3.25)
  arm('steel', hazard, 5.875, 4.25, 3.625, .625, 4.125, 0, pin)
  arm('steel', hazard, 10.1875, 1.625, 1.75, .625, 4.1875)
  arm('wire', blue, -.875, 5.8125, 3.9375, .6875, .8125, 45)
  arm('wire', hazard, 1.6875, 7.125, 2.75, .75, .875)
  arm('wire', blue, 4.0625, 6.125, 3.125, .6875, .8125, -45)
  gear('wheel', 7.875, 3.0625, 1.875, 4.625)
  dial('light', hazard, 7.875, 3.0625, 1.125, 2.5, lens, 45)
  arm('barrel', blue, 23.125, 2.875, 19.5, 2.4375, 2.5, 0, { east: slot })
  arm('barrel', iron, 14, 2.875, 1.25, 3, 3.0625)
  arm('barrel', brass, 30.375, 2.875, .875, 3, 3.125)
  arm('barrel', iron, 31.875, 2.875, 1.625, 2.75, 2.875, 0, { east: lens })
  for (const x of [14.625, 29.75]) {
    arm('steel', iron, x, 5.625, .875, 4.125, 1.125, 0, nut)
    dial('steel', gold, x, 6.6875, .875, 1.25, pin)
  }
  arm('steel', blue, 22.125, 6.75, 19.375, 1.0625, 1.1875)
  for (let i = 0; i < 13; ++i) {
    const x = 14 + i * 1.375
    bar('steel', edge, x, 6.75, 0, .5, i % 2 ? 2.25 : 3.125, 1.3125)
    bar('teeth', glass, x, 6.75, 0, .5625, .625, 1.4375)
  }
  arm('bolt', hazard, 15.75, 6.75, 1.25, 2.625, 1.875, 0, nut)
  arm('flash', glass, 32.625, 2.875, .6875, 2, 2, 0, { east: lens })
  cell(m, 8.25, -.75, 4.125, true)
  finishModel(.414, 139, [12, 196], ['flash'])
}
