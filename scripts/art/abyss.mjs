import { pair, rig } from './rigging.mjs'

// AG01. A hollow counterspike, forked silk telltale and red gear-rose. The
// straight, telescoping central needle passes between two pairs of hooked vanes.
{
  const { rod, arm, bar, gear, dial, finishModel, blue, iron, edge, brass, gold, leather,
    copper: silk, nut, pin, lens, glass, slot } =
    rig('aegir_marlin', [11, 0, 0], '641525 942239 d22e45 ff5c62 ffdec9',
      '111526 1b1c33 2a2d46 414965 636d8a 8190af b2bccd',
      '4c121a 722032 9c2539 b43644 d4394d f05a64 ffa493',
      '151420 232138 3b3043 51445a 756074 978296 b4959c')
  rod(-11.375, -10, .4375, edge)
  for (const s of pair) arm('steel', iron, -9, .775 * s, 3.625, .6875, .875, s * 22.5)
  rod(-7.875, -7.0625, 1.6875, brass)
  rod(-7.0625, -5.75, 1, blue)
  rod(-5.75, -4.75, 1.25, iron)
  rod(-4.75, 4.75, .875, leather)
  rod(-.375, .375, .96, gold)
  rod(4.75, 5.625, 1.25, iron)
  rod(5.625, 12, .875, blue)
  rod(11.5, 12.5, 1.3125, brass)
  rod(12.5, 17.5, .9375, blue)
  rod(17, 18.125, 1.4375, iron)
  rod(18.125, 19, 1.625, brass)
  rod(19, 22.875, 1.6875, blue)
  rod(22.875, 23.75, 1.5, iron)
  // The rose's metal petals rotate around a stationary red inspection lens.
  gear('wheel', 7.25, 0, 1.9375, 2.5, true, silk)
  dial('steel', gold, 7.25, 0, 1.125, 1.5, nut, 45)
  dial('light', blue, 7.25, 0, .75, 1.625, lens)
  for (const s of pair) {
    bar('slide', edge, 15.5, 0, s, 5, .625, .625)
    bar('steel', iron, 13.5, 0, s, 1.75, 1, .875, 0, slot)
    // Two stays make an open triangle around the needle.
    const p = s > 0 ? 'upper' : 'lower'
    arm(p, iron, 19.25, s * 2.375, 4.75, 1.375, 1.75, s * 45)
    arm(p, blue, 21.875, s * 3.75, 4.75, 1.875, 1.625, -s * 22.5)
    arm(p, edge, 22.8125, s * 4.1875, 5.25, .9375, 1.1875, -s * 22.5)
    arm(p, edge, 26.375, s * 3.25, 3.25, .75, .875)
    arm(p, iron, 23.75, s * 2, 2.875, .875, 1.625, -s * 45)
    arm(p, blue, 17.75, s * 3.375, 2.875, .8125, 1, s * 22.5)
    arm(p, edge, 16.125, s * 2.3125, 2.0625, .625, .75, s * 45)
    dial(p, brass, 20.375, s * 3.9375, .875, 1, pin)
    arm('steel', gold, 21.375, s * 1.25, 3.5, .75, 3.5, -s * 22.5)
  }
  dial('steel', brass, 20.75, 0, 1.5625, 1.9375, nut, 45)
  dial('light', silk, 20.75, 0, .8125, 2.0625, lens, 45)
  arm('slide', edge, 26.25, 0, 8, 1.75, .875)
  arm('slide', iron, 26.125, 0, 7.5, .625, 1)
  arm('slide', edge, 31, 0, 4.5, 1.125, .75)
  arm('slide', edge, 33.875, 0, 2.25, .625, .5)
  arm('silk', blue, -6.25, -2.625, 1.5, 4.25, 1, 22.5)
  arm('silk', blue, -4, -5.25, 5, 2, .875, -22.5)
  arm('silk', silk, -3.375, -5.875, 4.5, .75, .9375, -22.5)
  arm('fringe', blue, .375, -5.75, 4.875, 1.625, .8125, 22.5)
  arm('fringe', silk, -.125, -6.25, 4.375, .75, .9375, 22.5)
  arm('fringe', blue, 3.375, -5, 3.625, 1.1875, .6875, -22.5)
  arm('fringe', silk, 3.25, -7, 3.25, .625, .5)
  finishModel(.432, 137)
}

// AG04. A pressure lamp hung in the mouth of a sounding fish. Three brass
// diaphragms resonate in sequence. Each tooth moves with its parent jaw.
{
  const { rod, arm, bar, gear, rim, dial, finishModel, blue, iron, edge, brass, gold, leather,
    copper: silk, nut, pin, lens, glass, slot } =
    rig('aegir_threnody', [9, 0, 0], '083346 0f808e 15c5c1 8df9ea f5ffe3',
      '111321 1d1f2e 293142 3b4351 53596a 867c7a b0a2a2',
      '340f1b 611331 921e33 ac2139 d53f4e e96255 ffa777')
  rod(-14.5, -11, .4375, edge)
  rod(-11.5, -7.25, .6875, blue)
  rim('tail', iron, -9, 0, 2.125, .56, .75)
  dial('tail', brass, -9, 0, 1.18, 1.1875, lens, 45)
  rod(-7.25, -6.25, 1.5, gold)
  rod(-6.25, 4.5, .875, leather)
  rod(4.5, 15.625, .875, blue)
  for (const x of [-5.125, 4.5, 9, 14.25]) rod(x, x + .625, 1.1875, brass)
  for (const x of [6.375, 11.25])
    arm('steel', iron, x, 1.25, 2.375, .625, .875, -45)
  rod(15, 16.125, 1.75, silk)
  rod(16.125, 18.625, 2, iron)
  rod(16.5, 17.25, 2.375, gold)
  rod(18.625, 21, 2.25, blue)
  rod(21, 27.75, 1.4375, glass, 'light')
  arm('light', glass, 23.75, 0, 4.75, 4.75, 4.125, 45, lens)
  arm('light', glass, 26.625, 0, 3.75, 2.125, 2.5, 0, lens)
  rod(28, 30.25, .6875, glass, 'light')
  gear('wheel', 19.25, 0, 2.625, 5)
  dial('steel', blue, 19.25, 0, 1.6875, 2.8125, nut)
  dial('light', iron, 19.25, 0, 1, 2.9375, lens, 45)
  for (let i = 0; i < 3; ++i) {
    const r = [4.25, 4.625, 3.875][i]
    const part = ['rib', 'heart', 'throat'][i]
    for (const s of pair) {
      const x = 21.625 + 2.25 * i
      bar(part, i === 1 ? brass : iron, x, 0, 2.75 * s, .625, r * 1.38, .625, 22.5)
      for (const t of pair)
        bar(part, blue, x - t * 1.35, r * .74 * t, s * 1.5, .75, 3.625, .875,
          -s * t * 45, null, 'x')
    }
  }
  for (const s of pair) {
    const p = s > 0 ? 'upper' : 'lower'
    arm(p, blue, 20.125, 3.375 * s, 6.625, 1.875, 2.25, s * 45, slot)
    arm(p, iron, 23.125, 5.25 * s, 5.5, 1.5, 2)
    arm(p, blue, 26.5, 4.5625 * s, 5, 1.6875, 2.375, -22.5 * s)
    arm(p, iron, 29.75, 3.75 * s, 3.75, 1.25, 1.5625)
    arm(p, blue, 31.625, 3.125 * s, 2.375, .875, 1.0625, -22.5 * s)
    for (let i = 0; i < 3; ++i) {
      arm(p, i === 0 ? iron : blue, 19 + i * 2.625, (5 + i * .85) * s, 1.125, 4.75 - i, 1.125, -22.5 * s)
      arm(p, edge, 26.375 + i * 1.875, (3.3125 - i * .25) * s, .6875, 2.3125 - i * .25, .9375, 22.5 * s)
    }
    dial(p, gold, 22.625, 5.25 * s, .9375, 1.375, pin, 45)
    arm(p, glass, 26.5, 4.625 * s, 3.25, .5625, 2.5, -22.5 * s)
  }
  arm('silk', silk, 14, -2.125, 3.75, 1.5, .625, 45)
  arm('silk', silk, 10.75, -4.1875, 5.375, 2.5, .75, 22.5)
  arm('fringe', silk, 6.5, -4.875, 4.75, 2, .6875, -22.5)
  arm('fringe', silk, 2.25, -4.875, 5, 1.625, .5625, 22.5)
  arm('fringe', silk, -1.25, -6.25, 3.5, .75, .5)
  arm('fringe', silk, 6, -6.875, 5, .875, .5)
  finishModel(.42, 136)
}

// AG08. A squid curls round the ink feed. The bristles compress at the
// ferrule and release the bead on the very tip, rather than a muzzle flash.
{
  const { rod, arm, bar, gear, rim, dial, finishModel, blue, iron, edge, brass, gold, leather,
    copper: violet, nut, pin, lens, glass, slot } =
    rig('aegir_palimpsest', [10, 0, 0], '083776 046eb4 00bcdb 3eeffe cefff7',
      '10132a 161e49 202754 353c71 494a97 6e66b8 9e95de',
      '241240 39145b 572398 6c36ad 8852c0 b56ff7 dfabff',
      '12162f 1a1d3a 292948 3f3760 544971 82749e b09dcc')
  rod(-11.875, -5.5, 1, blue)
  rod(-6.375, -5.75, 1.75, iron)
  rod(-5.75, 4.75, .9375, leather)
  rod(4.75, 13.875, 1, blue)
  for (const x of [-11.5, -5.25, .25, 4.625, 12.5, 13.5]) rod(x, x + .5, 1.375, gold)
  dial('steel', iron, -11.375, 0, 1.6875, 1.625, nut, 45)
  dial('light', blue, -11.375, 0, 1.1875, 1.75, lens, 45)
  rod(13.875, 17.875, 1.5625, iron)
  rod(17.75, 19.125, 2.5, gold)
  rod(19.125, 21.125, 2.6875, iron)
  rod(20, 20.625, 2.9375, brass)
  gear('wheel', 16.5, 0, 2.25, 3.625, true, blue)
  dial('steel', iron, 16.5, 0, 1.5, 2.125, nut, 45)
  dial('light', brass, 16.5, 0, .9375, 2.3125, lens)
  for (const s of pair) {
    const p = s === 1 ? 'upper' : 'lower'
    arm(p, blue, 21.9375, 1.5 * s, 3.125, 1.5625, 3.625, 22.5 * s)
    arm(p, violet, 24.625, 1.8125 * s, 4.25, 1.5625, 3.375, -22.5 * s)
    arm(p, glass, 27.75, .875 * s, 4.5, .875, 2.125, -22.5 * s)
    bar('steel', gold, 14.75, 1.1875 * s, 0, 3.125, .75, 3.3125, 22.5 * s)
    // One winding arm on either side of the handle. Stagger the suckers.
    bar('steel', violet, -7.0625, 0, s * 1.25, 4, 1.375, 1, -45 * s)
    bar('steel', blue, -4.25, -s * 1.3125, s * 1.125, 4, 1.5, 1.125)
    for (let i = 0; i < 3; ++i)
      bar('steel', glass, -5.75 + i * 1.25, -s * 1.375, s * 1.75, .8125, .875, .5, 0, lens)
  }
  rod(21, 24.5, 2, violet, 'bristles')
  rod(24.5, 26.5, 1.9375, { ...glass, uv: [4, 12, 6, 14] }, 'bristles')
  rod(26.5, 28.5, 1.4375, glass, 'bristles')
  rod(28.5, 30.75, .75, glass, 'bristles')
  arm('bristles', glass, 31.125, -.4375, 2.25, .8125, .875, -22.5)
  dial('bead', glass, 32, -1.6875, .9375, .875, lens, 45)
  rim('curl', blue, -8.5, 2.25, 2.25, 1, 1.5, 6, 0)
  arm('curl', violet, -10.125, 1.25, 1, 1.75, 1.625, 22.5)
  dial('curl', violet, -9.5, 2.25, .8125, .9375, glass)
  finishModel(.453, 138)
}

// AG09. Sextant with an open sighting quadrant. The engraved arc is fixed,
// the vernier, stopcock and concentric bore all have different travel.
{
  const { rod, arm, bar, gear, rim, dial, finishModel, blue, iron, edge, brass, gold, leather,
    copper: sky, nut, pin, lens, glass, slot } =
    rig('aegir_astrolabe', [11, 0, 0], '1c3b6e 387bc5 6bc1f6 aee6fe f5ffff',
      '0c1727 1a2941 34405b 4c5e72 7b8eac a9bdd1 d8e3e5',
      '101739 1b2b54 233f81 315491 4779bb 7ea7e1 adc4ec')
  rod(-12.5, -8.375, .4375, edge)
  rod(-8.375, -6.25, .75, iron)
  rod(-6.25, -4.75, 1.125, blue)
  rod(-4.75, 4.875, .8125, leather)
  rod(4.875, 17, .8125, iron)
  for (const x of [-8.5, -5, 4.625, 9, 16]) rod(x, x + .6875, 1.125, gold)
  rod(16.75, 20.375, 1.5625, blue)
  rod(20.375, 22.5, 1.8125, iron)
  rod(22.5, 23.375, 1.875, brass)
  rim('steel', brass, 18, 0, 6.25, 1.0625, 1.5625, 5, 2)
  for (let i = 3; i <= 13; ++i) {
    const a = Math.PI * i / 8
    arm('steel', i % 2 ? blue : edge, 18 + Math.cos(a) * 6.1875, Math.sin(a) * 6.1875,
      .625, .625, 1.75, 0, i % 2 ? null : pin)
  }
  for (const s of pair) {
    arm('steel', blue, 15.625, s * 2.125, 6.125, .6875, 1.125, -45 * s)
    dial('steel', iron, 19.625, s * 6.125, .875, 1.125, pin, 45)
    arm('steel', blue, 20.875, s * 3.1875, 1.6875, 4.25, 2.875, s * 22.5)
    const p = s > 0 ? 'upper' : 'lower'
    arm(p, iron, 23.125, 4.1875 * s, 6.5, 1.25, 2, -s * 22.5)
    arm(p, gold, 27.75, 2.25 * s, 5, .8125, 1.5, -s * 22.5)
    arm(p, edge, 31.75, 1.25 * s, 4.8125, .75, 1.125)
    arm(p, blue, 24.625, s * 1.875, 4.625, 1.375, 2.25, -s * 22.5, slot)
    dial(p, brass, 21.375, s * 4.9375, .9375, 1.75, nut)
  }
  gear('wheel', 18, 0, 2.125, 3.5)
  arm('pointer', gold, 18, 2.875, .625, 5.375, 3.75)
  dial('pointer', blue, 18, 5.625, .875, 2, lens, 45)
  dial('steel', blue, 18, 0, 1.625, 2.125, nut, 45)
  dial('light', iron, 18, 0, 1.125, 2.3125, lens)
  rod(23.375, 27.125, 1.3125, sky, 'slide')
  rod(27, 32.375, .8125, glass, 'slide')
  rod(32, 33.125, .9375, iron, 'slide')
  rod(33.125, 34.9375, .5625, glass, 'slide', lens)
  arm('steel', blue, 8.5, -1.25, 1.875, 1.75, 1.625)
  arm('flask', brass, 8.5, -2.125, 2.25, 1.25, 1.875)
  arm('flask', iron, 8.5, -4.1875, 3.375, 3.25, 2.1875)
  arm('liquid', sky, 8.5, -4.5, 2.75, 2, 2.375, 0, glass)
  arm('flask', blue, 8.5, -5.9375, 3.625, .6875, 2.375)
  finishModel(.417, 136)
}

// AG10. A hollow hand bow formed from a single bent strip, spiral-wound
// hilt and a stack of sliding crystal plates on a narrow brass spine.
{
  const { rod, arm, bar, gear, dial, finishModel, blue, iron, edge, brass, gold, leather,
    copper: lapis, nut, pin, lens, glass, slot } =
    rig('aegir_lucent', [11, 0, 0], '16307d 224fc5 588fff abdeff fffff3',
      '1c1727 312c45 464566 656887 8b8caa bbbddb dadbec',
      '121b49 203073 354699 415fc7 5b83ea 839dfd b0d2fa',
      '191725 25233a 333452 474d6e 696c8a 978fae bdb3b6')
  rod(-6.25, -4.375, 1.25, brass)
  dial('steel', gold, -6.375, 0, 1.5, 1.5625, nut, 45)
  dial('light', blue, -6.375, 0, .875, 1.625, lens, 45)
  rod(-4.375, 4.25, 1, leather)
  for (const x of [-3.25, -.75, 1.75, 4]) {
    for (const s of pair) bar('steel', gold, x, 0, s, .5625, 2.5, .3125, -45 * s)
  }
  arm('steel', gold, -6.875, -2.375, .875, 4.125, 1, -22.5)
  arm('steel', brass, -5.375, -4.75, 4.25, 1, 1.125, -22.5)
  arm('steel', gold, -.875, -5.375, 5.75, 1.125, 1.375)
  arm('steel', brass, 3.125, -4.25, 4.625, 1.125, 1.25, 45)
  dial('steel', brass, -3.375, -5.375, 1, .875, pin, 45)
  arm('steel', gold, -5.875, 2.75, 1.375, 4.125, 1.125, -22.5)
  arm('steel', brass, -4.5, 4.625, 2, .625, .6875, 22.5)
  rod(4, 6, 1.375, gold)
  rod(5.75, 9, 1.875, blue)
  for (const s of pair) {
    const p = s > 0 ? 'upper' : 'lower'
    arm(p, brass, 6.125, s * 2.9375, 2.25, 4.875, 2, s * 22.5)
    arm(p, gold, 4.6875, s * 5, 3.375, .9375, 1.625, s * 22.5)
    arm(p, gold, 8.625, s * 2, 4.875, .9375, 1.75, -s * 22.5)
    for (let i = 0; i < 3; ++i) {
      const x = 12.25 + 7.125 * i, w = 1.5 - i * .375
      arm(p, lapis, x, s * w * .61, 7.25, w * 1.25, 1.25 - i * .125)
      arm(p, s === 1 ? edge : glass, x, s * (w * 1.25 + .1875), 7.375, .375, .8125 - i * .0625)
    }
  }
  rod(8, 29.875, .375, gold, 'slide')
  rod(29.75, 32.375, .6875, glass, 'slide')
  rod(32.375, 34.5625, .375, edge, 'slide')
  gear('wheel', 6.125, 0, 2.4375, 3.9375)
  dial('steel', gold, 6.125, 0, 1.8125, 2.125, nut, 45)
  dial('light', iron, 6.125, 0, 1.125, 2.3125, lens, 45)
  finishModel(.457, 135, [13, 198], [], [.875, -.9375, 0])
}
