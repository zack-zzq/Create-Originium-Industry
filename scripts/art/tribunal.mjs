import { pair, rig } from './rigging.mjs'

// IB02. The bowed guard doubles as a four-port injection manifold. The
// needle pistons go out, the venom returns along the spine to the edge.
{
  const { rod, arm, bar, gear, rim, dial, finishModel, blue, iron, edge, brass, gold, leather,
    copper: amber, nut, pin, lens, glass, slot } =
    rig('iberian_destreza', [10, 2, 0], '71330c b0690e ec9f0c ffc73d fff4a1',
      '100f19 19171f 26242c 35323a 474350 666572 918e90',
      '481a0b 722e0a a14709 cc6608 e08c17 f7b837 ffe46e',
      '15151c 222229 36303c 463e47 655969 776e77 a196a3')
  rod(-7.375, -5, 1, iron)
  rod(-6, -5.25, 1.4375, brass)
  rod(-5.25, 4, .9375, leather)
  rod(4, 6.5, 1.1875, iron)
  for (const x of [-4.5, 3]) rod(x, x + .625, 1.125, gold)
  // A pale hose doubles back around the grip, passing behind the black arc.
  for (const s of pair) {
    bar('steel', edge, -7.25, 1.5, s * .625, 1.125, 3.625, .75, -22.5)
    bar('steel', iron, -5.75, 3.625, s * .5625, 3.375, 1.125, .8125, 45)
    bar('steel', edge, -2, 4.5, s * .625, 5.125, .875, .75)
  }
  rim('steel', blue, .25, .25, 5.125, 1.625, 2.125, 5, 0)
  rim('steel', iron, .25, .25, 5.6875, .5625, 2.1875, 5, 0)
  for (const s of pair) {
    for (let i = 0; i < 2; i++) {
      const a = s * (i ? 22.5 : 45), k = i ? 1.625 : 4.375, r = i ? 4.875 : 3.125
      const p = (s > 0 ? 'right' : 'left') + i
      arm('steel', brass, .25 + s * k * .77, r * .8, 1.375, 2.875, 1.875, -a)
      arm('steel', glass, .25 + s * k * .63, r * .64, .875, 1.375, 2, -a)
      arm('steel', blue, .25 + s * k, r + .375, 2, 1.5, 2.5, -a, nut)
      arm(p, brass, .25 + s * k * 1.39, (i ? 7.6875 : 5.5), 1.375, 5, 1.625, -a)
      arm(p, blue, .25 + s * (i ? 2.125 : 5.875), i ? 7 : 5.25, .8125, 4, 1.75, -a)
      arm(p, amber, .25 + s * (i ? 3.375 : 8.25), i ? 10.375 : 7.625, .625, 2.875, .875, -a)
    }
  }
  gear('wheel', 5.875, .125, 2.125, 3.0625)
  dial('steel', blue, 5.875, .125, 1.375, 1.8125, slot, 45)
  dial('light', iron, 5.875, .125, .875, 1.9375, lens)
  arm('steel', blue, 14.875, .4375, 16.375, 3, 1.625)
  arm('steel', blue, 25.625, .9375, 7.125, 2, 1.375)
  arm('steel', blue, 8.875, 1.8125, 5.25, 1.5, 2.125, 22.5, slot)
  arm('steel', iron, 7.25, -.6875, 1, 5.375, 2.375, -22.5)
  arm('steel', brass, 13.375, -.875, 14.125, 1.125, 1.8125)
  arm('steel', amber, 21.75, -.3125, 5.5, 1, 1.6875, 22.5)
  arm('steel', amber, 26.5, .125, 5.75, .9375, 1.5)
  arm('steel', blue, 30.375, 1.75, 5.75, 1.5, 1, 22.5)
  arm('steel', gold, 30.875, 1.0625, 6, .6875, 1.125, 22.5)
  for (let i = 0; i < 3; i++) {
    const x = 11.5 + 5 * i, y = i === 2 ? .5 : 0
    arm('steel', amber, x, y - 1.4375, 1.1875, 1.1875, 1.375, 45)
    dial('venom', glass, x, y - 2.25, .5, .5, lens, 45)
    arm('light', glass, x, y - .625, 2.25, .4375, 1.875, 22.5)
  }
  finishModel(.441, 144, [14, 197], [], [.5625, -.375, 0])
}

// IB03. A five-digit quicksilver gauntlet with a ring astrolabe at the
// knuckles. The telescoping silver sword normally lies inside the cuff.
{
  const { rod, arm, bar, gear, rim, dial, finishModel, blue, iron, edge, brass, gold, leather,
    copper: pearl, nut, pin, lens, glass, slot } =
    rig('iberian_lodestar', [5, 1, 0], '3a3d79 767abf b1b2ef e1d9ff fffcea',
      '171829 262840 434963 62657f 8789a6 a6b3ce d3d9e8',
      '494457 726882 9c8598 bda4ad e1c7bc f5e2cb fffbe9')
  rod(-9.375, -8.375, 2.875, blue)
  rod(-8.375, -7.5, 3.125, brass)
  rod(-7.5, -3, 2.75, leather)
  rod(-6.5, -5.625, 3.0625, iron)
  rod(-4.75, -3.875, 3.0625, edge)
  rod(-3, -1.5, 2.875, blue)
  rod(-1.5, -.875, 3.125, pearl)
  rod(-.875, 3.375, 2.875, iron)
  rod(3, 3.75, 2.875, gold)
  for (const s of pair) {
    bar('steel', blue, -5.75, .8125, s * 2.9375, 6, 1.5625, .625, 22.5, slot)
    bar('steel', edge, -4, .25, s * 3.25, 6, .5625, .5, 22.5)
    bar('steel', edge, -8.5, 2.9375, s * 1.25, 6.375, .9375, 1.625, -22.5)
    bar('steel', iron, -10.75, 4, s * 1.25, 3.75, .75, 1.1875, -22.5)
    bar('steel', blue, .75, 2.8125, s * 1.75, 3.875, .8125, 1.0625, 0, slot)
  }
  gear('wheel', .5, 0, 2.875, 6.875)
  dial('steel', blue, .5, 0, 1.9375, 3.5625, slot, 45)
  dial('light', iron, .5, 0, 1.25, 3.6875, lens)
  for (let i = 0; i < 4; ++i) {
    const p = 'finger' + i, z = (i - 1.5) * 1.5
    bar('steel', blue, 4.1875, -1.3125, z, 2, 1.375, 1.375)
    bar(p, edge, 5.875, -1.1875, z, 2.625, 1.25, 1.25, 22.5)
    bar(p, blue, 6.875, -.6875, z, 1.25, 1.375, 1.3125, 0, pin)
    bar(p, pearl, 7.9375, .3125, z, 2.375 - i * .1875, 1.125, 1.125, 45)
  }
  bar('thumb', blue, 3.4375, 1.125, -2.875, 2.8125, 1.625, 1.5625, 45, nut)
  bar('thumb', edge, 5.0625, 2.125, -2.875, 2.125, 1.25, 1.375, 22.5)
  // The brass coin is the centre of the planetary train.
  rim('orbit', brass, 8.5, 5.25, 3.25, .625, .8125)
  dial('satellite', blue, 8.5, 5.25, 1.6875, .875, slot, 45)
  dial('satellite', gold, 8.5, 5.25, 1.375, 1, nut)
  dial('satellite', pearl, 8.5, 5.25, .6875, 1.125, pin, 45)
  for (let i = 0; i < 4; i++) {
    const p = 'droplet' + i, x = 8.5 + [0, 4.75, 0, -4.75][i], y = 5.25 + [4.75, 0, -4.75, 0][i]
    dial(p, edge, x, y, 1.0625, 1.0625, glass, 45)
    arm(p, pearl, x + .75, y + .9375, .6875, 2, 1, -45)
  }
  rod(3.75, 7.125, .6875, iron, 'sword')
  rod(7, 8.125, .875, blue, 'sword')
  arm('sword', iron, 8, 0, 1, 6.5, .875)
  arm('sword', brass, 8, 0, 1, 5.375, 1, 45)
  rod(8.125, 21.75, .6875, edge, 'sword')
  rod(21.75, 25.0625, .375, pearl, 'sword')
  finishModel(.59, 147, [18, 195], ['sword'], [-.8125, 2.125, 0])
}

// IB04. The petrel's head and beak slide free of a brass-lined scabbard.
// The staggered trailing feathers pivot independently of the hidden blade.
{
  const { rod, arm, bar, gear, dial, finishModel, blue, iron, edge, brass, gold, leather,
    copper: violet, nut, pin, lens, glass, slot } =
    rig('iberian_petrel', [8, -1, 0], '371d64 654097 a56aea e7beff fff0ed',
      '161429 261e41 373051 423865 605481 8277a5 d5bad8',
      '290f48 422258 573174 784a8b 965ba5 c580d3 f8b6f6')
  rod(-13, -10.25, .4375, gold)
  rod(-10.25, -8.125, .75, brass)
  rod(-8.125, -5.125, 1.25, blue)
  rod(-6.75, -5.875, 1.5625, iron)
  rod(-5.125, 3.875, .9375, leather)
  for (const x of [-5.25, 3.5]) rod(x, x + .625, 1.4375, brass)
  arm('steel', brass, -5.125, -1.9375, 1.1875, 4.5, 1.4375, 22.5)
  arm('steel', gold, -2.75, -3.875, 4, 1.375, 1.5)
  arm('steel', brass, .8125, -3.25, 4.75, 1, 1.375, 22.5)
  arm('steel', blue, -5, 1.875, 4.375, 3, 2, -22.5)
  arm('steel', blue, -2.125, 3.375, 6.5, 2.9375, 1.9375, 22.5)
  arm('steel', iron, -.3125, 5.0625, 6.25, .6875, 2.0625, 22.5)
  dial('light', violet, -5.75, 2.1875, .9375, 1.3125, lens, 45)
  for (let i = 0; i < 4; i++) {
    const p = 'wing' + i
    arm(p, i % 2 ? blue : violet, -2 + i * 1.625, 2.625 + .75 * i, 1.75, 3.375 - .5 * i, 2.125, 22.5, slot)
    arm(p, gold, -2 + i * 1.625, 2.375 + .75 * i, .5, 2.8125 - .5 * i, 2.25, 22.5)
  }
  arm('wing3', blue, 5.125, 5.375, 6.125, 1.375, 1.625, 0, slot)
  arm('wing3', blue, 9.375, 4.75, 3.375, .75, 1.125, -22.5)
  arm('steel', blue, 4.125, -1.125, 5.125, 2.375, 1.9375, -22.5)
  arm('steel', gold, 6.75, -.6875, 2.875, .75, 1.25, 22.5)
  gear('wheel', 4.5, -.6875, 1.875, 2.875)
  dial('steel', blue, 4.5, -.6875, 1.4375, 1.625, nut, 45)
  dial('light', iron, 4.5, -.6875, .9375, 1.8125, lens)
  rod(4.875, 24.875, .6875, edge, 'sword')
  rod(24.875, 30.125, .4375, iron, 'sword')
  rod(5.1875, 26.875, 1.0625, blue, 'case')
  rod(5.1875, 7.25, 1.5, iron, 'case')
  rod(7.25, 8, 1.625, brass, 'case')
  for (const x of [9, 24.125]) rod(x, x + .625, 1.25, gold, 'case')
  rod(26.875, 27.75, 1.25, brass, 'case')
  for (const s of pair) arm('case', gold, 29.25, s * .5625, 4.5, .6875, .9375, -s * 22.5)
  rod(30.125, 31.875, .375, gold, 'case')
  arm('silk', violet, 3.875, -3.4375, 3.875, 1.125, .875, -45)
  arm('fringe', violet, 7.5625, -4.8125, 5.125, 1, .625)
  arm('fringe', violet, 10, -5.375, 2.875, .6875, .5, -22.5)
  finishModel(.454, 134, [15, 200], ['sword'])
}

// IB05. Purple branching coral grows along the back of a collapsible
// crescent blade. The edge folds at the brass spindle and ends in pale glass.
{
  const { rod, arm, bar, gear, dial, finishModel, blue, iron, edge, brass, gold, leather,
    copper: violet, nut, pin, lens, glass, slot } =
    rig('iberian_undertide', [7, -6, 0], '292e78 4154ba 7598fe b1ddff f2f6ff',
      '141426 1d1b38 34324c 413e63 656689 9892b3 bdb7e6',
      '33174d 4e2269 713191 8540bf a062db c18cf2 eabbff')
  rod(-13.5, -11.875, 1.5, iron)
  rod(-11.875, -5, .9375, blue)
  rod(-5, 4.75, .875, leather)
  rod(4.75, 20, .9375, blue)
  for (const x of [-12.125, -5.25, 4.25, 15.75, 17]) rod(x, x + .6875, 1.25, gold)
  rod(18, 22.5, 1.75, blue)
  rod(22.5, 23.625, 1.375, brass)
  arm('steel', iron, 24.25, 1.875, 5.125, 1.875, 2.125, 45)
  arm('steel', blue, 26.5, 3, 4, 1.25, 2)
  arm('steel', edge, 28.75, 2.5, 2.375, .6875, .875, -22.5)
  dial('steel', iron, 20.875, 0, 2.875, 1.625, null, 45)
  gear('wheel', 20.875, 0, 2.9375, 3.75)
  dial('steel', blue, 20.875, 0, 2.125, 2.125, slot, 45)
  dial('light', violet, 20.875, 0, 1.375, 2.375, lens)
  // The edge is on the inside (-X), the haft points along +X.
  arm('blade', blue, 21, -5.625, 5.875, 9.75, 2.6875, -22.5)
  arm('blade', violet, 18.625, -7.6875, 4.25, 9.875, 2.375, -22.5)
  arm('blade', glass, 16.75, -9.3125, 2.4375, 11.375, 1.875, -22.5)
  arm('blade', edge, 15.875, -8.1875, .8125, 10.6875, 1.0625, -22.5)
  arm('blade', blue, 15.5625, -14.375, 3.625, 9.125, 2, -45)
  arm('blade', glass, 13.875, -14.625, 2.5, 8.875, 1.6875, -45)
  arm('blade', edge, 13.125, -14.125, .625, 8.375, .9375, -45)
  arm('blade', glass, 9, -18.4375, 9.1875, 1.9375, 1.375, 22.5)
  arm('blade', edge, 8.875, -17.6875, 8.5625, .625, 1.125, 22.5)
  arm('blade', glass, 1.4375, -20.375, 7, 1.1875, .875)
  arm('blade', edge, -3, -20.0625, 4.25, .625, .6875)
  for (let i = 0; i < 4; i++) {
    const x = 23.125 - i * 1.625, y = -2.875 - i * 3.125
    arm('coral', violet, x, y, 1, 5.75, 3.0625, -22.5)
    arm('coral', violet, x + 1.625, y - 1.875, 4.5, .875, 1.1875, -22.5)
    arm('coral', violet, x + 3.25, y - 2.75, 1, 2.5, 1, 45)
    dial('coral', violet, x + 4.125, y - 2, .75, .75, lens, 45)
  }
  arm('silk', blue, -11.75, -2.25, 1.375, 4.75, .75, 22.5)
  arm('fringe', violet, -8.9375, -4.8125, 5, 1.25, .6875, -22.5)
  arm('fringe', blue, -5, -5.3125, 4.25, 1.125, .625, 22.5)
  finishModel(.384, 144, [12, 198], [], [.8125, 1.25, 0])
}

// IB08. Two opposed amethyst cones. A weighted glass grain shuttles between
// them when the stop at the spindle is released.
{
  const { rod, arm, bar, gear, dial, rim, finishModel, blue, iron, edge, brass, gold, leather,
    copper: violet, nut, pin, lens, glass, slot } =
    rig('iberian_eventide', [10, 0, 0], '491456 822999 cb57df f2afff fff1f3',
      '171622 241e32 353149 514459 66576c 857188 a28ea3',
      '301346 59195f 7c2490 9631aa b449c8 d976f4 f5a6ff')
  rod(-12.8125, -10, .5, edge)
  rod(-10.375, -9.5, 1.25, gold)
  rod(-9.5, -4.25, .9375, blue)
  rod(-4.5, 4.875, .875, leather)
  rod(4.875, 15.625, .8125, blue)
  for (const x of [-5.375, 4.875, 12.75, 14.375]) rod(x, x + .6875, 1.1875, iron)
  rod(15, 18.5, 1.625, blue)
  rod(16.25, 17, 1.9375, gold)
  rod(18.5, 19.625, 3.125, iron)
  // A broken clock rim with four black finials, a latch and a long minute hand.
  rim('steel', blue, 24.625, 0, 6.625, 1.3125, 1.9375, 5, 0)
  rim('steel', iron, 24.625, 0, 6.0625, .5, 2.125, 5, 0)
  for (const x of [20.5, 28.75]) {
    const s = x < 23 ? 1 : -1
    arm('steel', iron, x, 5.4375, 1.25, 4.375, 1.375, s * 45)
    arm('steel', brass, x - s * 1.5, 6.875, .6875, 2.125, .875, s * 45)
    dial('steel', blue, x, 4.875, 1, 1.4375, nut)
  }
  for (const x of [23.25, 26]) arm('steel', blue, x, 7.75, .875, 3.5, 1.0625, x < 24 ? 22.5 : -22.5)
  arm('steel', blue, 31.25, -.875, 1.5, 8.25, 1.9375, 0, slot)
  arm('steel', edge, 31.875, -2.375, .625, 7.375, 1.375)
  arm('steel', blue, 18.625, -3.25, 1.375, 5.5, 1.875, -22.5)
  arm('steel', iron, 16.875, -6.375, .75, 3.375, 1.375, -22.5)
  gear('wheel', 24.625, 6.625, 1.75, 2.75)
  dial('steel', brass, 24.625, 6.625, 1.125, 1.5, nut)
  dial('light', blue, 24.625, 6.625, .625, 1.6875, lens, 45)
  arm('pointer', gold, 24.625, 3.25, .5625, 6.75, .6875)
  // Glass is faceted with nested square sections that turn end-for-end as a unit.
  for (const s of pair) {
    for (let i = 0; i < 4; i++) {
      const width = 1.125 + i * 1.0625
      const x = 24.625 + s * (.6875 + i * 1.1875)
      bar('sand', i < 2 || s === 1 ? glass : violet, x, 0, 0, 1.25, width, width, 45, null, 'x')
    }
    bar('sand', brass, 24.625 + 5 * s, 0, 0, .6875, 4.875, 4.875)
  }
  for (const z of pair) bar('grain', glass, 24.625, 0, z * 1.5, 1.1875, 1.1875, .875, 45, lens)
  finishModel(.424, 136)
}

// IB09. A pair of independently suspended brass bells and a vented,
// counter-rotating incense basket on a short leather loop.
{
  const { rod, arm, bar, gear, dial, rim, finishModel, blue, iron, edge, brass, gold, leather,
    copper: rose, nut, pin, lens, glass, slot } =
    rig('iberian_saffron', [8, 0, 0], '88391d d25c24 fa9836 ffd17b fff5d4',
      '281c1a 40231f 643831 78473b 95614a b8835f caa573',
      '542221 802c24 9e442c c24f30 e77753 f99978 ffc696')
  rod(-4.5, 4.125, 1.125, leather)
  for (const x of [-5.25, 3.625]) rod(x, x + 1, 1.5, brass)
  rod(4.625, 6, .9375, iron)
  rim('steel', brass, 6.625, 0, 1.75, .8125, 1.5)
  arm('steel', rose, -.125, 3.1875, 8.5, 1.125, 1.125)
  for (const s of pair) {
    arm('steel', gold, .25 + s * 4.375, 1.8125, 1.375, 3.1875, 1.375, s * 22.5)
    arm('steel', blue, .25 + s * 4.5, 1.0625, 1.125, 2.75, 1.75, 0, nut)
  }
  rod(7.5, 10.25, 1.4375, blue, 'lid')
  rod(9.125, 10.125, 2.0625, brass, 'lid')
  for (const s of pair) {
    arm('lid', blue, 11, 2.9375 * s, 1.6875, 5.6875, 4.5, s * 45, slot)
    arm('lid', gold, 12.375, 3.6875 * s, 1.375, 5.125, 4.625, s * 45)
    arm('lid', brass, 13.625, 5.25 * s, 1, 3, 3, s * 22.5)
    const bell = s === 1 ? 'right' : 'left'
    bar('lid', leather, 8.625, s * 2.875, 0, .6875, 6.375, 1, -s * 45)
    dial('lid', gold, 10.125, s * 5.5625, .9375, 1.125, pin, 45)
    arm(bell, brass, 11.75, 6.9375 * s, 3, 2.8125, 2.875, -s * 22.5, nut)
    arm(bell, gold, 13, 7.375 * s, .8125, 3.75, 3.125, -s * 22.5)
    dial(bell, blue, 13.875, 7.75 * s, .625, .625, pin)
  }
  rod(13.25, 14.125, 4.4375, brass, 'lid')
  rod(14, 20.125, 4.1875, blue, 'pot')
  rod(20, 21.125, 3.875, brass, 'pot')
  rod(21.125, 22.625, 2.625, blue, 'pot', slot)
  rod(22.625, 23.4375, 2.875, gold, 'pot', nut)
  for (const s of pair) {
    bar('pot', brass, 17, 0, s * 4.25, 6.125, 6.125, .875, 45, slot)
    bar('coal', glass, 17, 0, s * 4.8125, 4.625, 4.625, .5, 45, lens)
  }
  rim('gate', gold, 17, 0, 3.75, .8125, 10.25)
  for (let i = 0; i < 3; ++i) {
    const a = i * Math.PI * 2 / 3
    for (const s of pair) {
      const x = 17 + Math.cos(a) * 1.9375, y = Math.sin(a) * 1.9375
      bar('gate', brass, x, y, s * 5.1875, 2.6875, 1.25, .625, [45, 0, -45][i])
      bar('gate', blue, x, y, s * 5.5625, 1.125, 1.125, .375, 45, nut)
    }
  }
  dial('gate', gold, 17, 0, .875, 5.625, pin, 45)
  finishModel(.51, 98, [9, 197], [], [0, .25, 0])
}

// IB10. White enamel rangefinder. The small satellite and the larger
// gimballed scanner share the same red optic but follow different orbits.
{
  const { rod, arm, bar, gear, dial, rim, finishModel, blue, iron, edge, brass, gold, leather,
    copper: pearl, nut, pin, lens, glass, slot } =
    rig('iberian_waypoint', [7, 2, 0], '7e0d2e ce2348 fe4664 ff8e8d fff3e3',
      '1d1e2b 353748 515567 63657a 8287a0 b0bad1 e5e9fc',
      '4e5365 747586 a09eac b6b4bc cac4c6 e3dce1 fff7e9')
  rod(-6.125, -5.25, 2.875, blue)
  rod(-5.25, -4.375, 2.9375, pearl)
  rod(-4.375, -.75, 2.5625, leather)
  rod(-2.875, -2.0625, 2.875, gold)
  rod(-.75, 2.875, 2.625, pearl)
  rod(2.875, 3.5, 2.8125, iron)
  for (const s of pair) {
    bar('steel', pearl, -2, .625, s * 2.75, 5.25, 2, 1.0625, -22.5, slot)
    bar('steel', blue, .75, 0, s * 3.125, 3.5, 1.875, 1, 0, nut)
    bar('steel', edge, -3, 2.5, s * 1.625, 7.1875, .8125, 1.125, 0, slot)
    bar('steel', blue, 3.5625, -1.125, s * 1.9375, 3.5, 1.125, 1.5, 22.5)
    bar('steel', pearl, 6.125, .125, s * 1.9375, 2.75, 1.125, 1.3125, 22.5)
    bar('steel', blue, 7.6875, 1.0625, s * 1.9375, 1.8125, 1, 1, 45)
    bar('steel', leather, 7.375, -1.4375, s * .5, 5, .5625, .5625, -22.5)
    bar('steel', leather, 11.25, -1.4375, s * .5, 3.8125, .5625, .5625, 22.5)
  }
  gear('wheel', 1.75, 0, 1.875, 7.375)
  dial('light', iron, 1.75, 0, 1.125, 3.875, lens, 45)
  arm('steel', iron, 12.875, .25, 1.125, 3.8125, 1.375)
  arm('steel', brass, 12.875, -1.25, 1.625, .75, 1.625)
  arm('steel', iron, 12.875, -3.125, .6875, 3.375, .6875)
  arm('steel', glass, 12.875, .75, 1.375, 1.25, 1.5)
  // A stepped sphere built around two perpendicular inspection rings.
  dial('globe', pearl, 13, 6.625, 4.25, 3.125, null, 45)
  dial('globe', pearl, 13, 6.625, 4.875, 2.6875)
  dial('globe', edge, 13, 6.625, 3.625, 3.75)
  rim('globe', blue, 13, 6.625, 3.5625, .625, 7.8125)
  dial('globe', blue, 13, 6.625, 2.9375, 4, slot, 45)
  dial('globe', pearl, 13, 6.625, 2.0625, 4.125, nut)
  for (const s of pair) {
    bar('globe', iron, 12.875, 6.625, s * 4.4375, 3.5, .8125, .75, 22.5)
    bar('globe', blue, 16, 4.5, s * 3.6875, 1.625, 1.625, 1.25, 45, nut)
  }
  dial('focus', iron, 13, 6.625, 1.375, 5, lens, 45)
  arm('globe', blue, 17.875, 6.625, 1.875, 5, 5)
  bar('focus', glass, 19.125, 6.625, 0, 1.125, 3.125, 3.125, 45, { east: lens }, 'x')
  arm('satellite', pearl, 21.875, 12.125, 4.5, 4.5, 3.5)
  dial('satellite', iron, 21.875, 12.125, 1.875, 2.1875, slot, 45)
  dial('beacon', blue, 21.875, 12.125, 1, 2.3125, lens)
  bar('satellite', blue, 24, 12.125, 0, 1, 1.5, 1.5, 0, { east: lens })
  finishModel(.531, 165, [22, 201], [], [.625, -.75, 0])
}

// IB11, IB12. Eight ribs share a spindle. The inventory models show the
// brass sunshade deployed and the jellyfish furled. In hand each rib turns
// in its own radial plane, carrying both cloth and hem with it.
function canopy(name, jelly) {
  const { rod, arm, bar, gear, dial, rim, finishModel, blue, iron, edge, brass, gold, leather,
    copper: silk, nut, pin, lens, glass, slot } = jelly
    ? rig(name, [10, 0, 0], '35246d 5243ad 8c82eb cdb8ff fff4fb',
      '11101f 1a1931 272744 343859 53517a 746f9a b1aac2',
      '262545 423c65 625e88 7b78ac 9494c5 babcde efe6f5')
    : rig(name, [11, 0, 0], '145679 379dd0 76ebf5 c7fff7 ffffdc',
      '0c172a 102447 1c3d6d 23538c 336bab 579ec2 96d8eb',
      '13294e 184274 236592 2b82b3 339dc8 5cd1ef a9e5ed')
  rod(-5, 4.75, .9375, leather)
  rod(4.75, 26.375, .6875, jelly ? iron : brass)
  for (const x of [-5.25, 4.25, 7.75, 23.875]) rod(x, x + .75, 1.1875, jelly ? iron : gold)
  rod(25, 27, 1.6875, blue)
  rod(26.625, 27.8125, 1.875, jelly ? iron : brass)
  rod(27.8125, 30, .8125, jelly ? iron : gold)
  rod(30, 32.625, .4375, edge)
  if (jelly) {
    rim('steel', blue, -5.25, -2.625, 2.625, 1.625, 1.6875, 5, 2)
    arm('steel', iron, -3.125, -5.25, 2.375, 1.625, 1.6875)
    arm('steel', gold, -8, -2.625, 1.75, .625, 1.875)
    arm('streamer', glass, 7.625, -3.6875, 1.5, 5.25, .875, 22.5, slot)
    arm('fringe', silk, 11.1875, -6.375, 6, .875, .6875, -22.5)
    arm('fringe', silk, 16.125, -6.1875, 4.875, .6875, .625, 22.5)
    dial('streamer', blue, 8.125, -4.75, 1.3125, .625, lens, 45)
  } else {
    rod(-7.625, -4.875, 1.25, gold)
    rod(-8.75, -7.625, 1.625, brass)
    rim('steel', gold, -5.375, -2.3125, 1.3125, .5, .6875)
    arm('pendant', brass, -5.25, -4.5625, 2.9375, 3.75, 2.625, 0, slot)
    arm('pendant', glass, -5.25, -4.5625, 2, 2.375, 2.75, 0, lens)
    arm('pendant', blue, -5.25, -6.125, 3.375, .9375, 2.9375)
  }
  gear('wheel', 8, 0, 1.875, 2.625, true, jelly ? iron : brass)
  dial('light', blue, 8, 0, 1, 1.6875, lens)
  rod(10, 12.25, 1.4375, jelly ? iron : gold, 'runner')
  // Folded lobes are axial, open ones transverse. Every panel is stepped
  // along X, with a wider distal edge and a bright, one-texel selvage.
  for (let i = 0; i < 8; i++) {
    const side = (i < 4 ? 1 : -1) * (i % 4 === 3 ? -1 : 1)
    const a = [0, 45, 0, -45][i % 4]
    const alongZ = i % 4 === 2
    const panel = 'panel' + i
    function seam(skin, x, y, dx, dy, dz) {
      // For the two 90 degree quadrants exchange Y and Z rather than asking
      // the baked model loader for a rotation beyond its 45 degree limit.
      if (alongZ) bar(panel, skin, x, 0, side * y, dx, dz, dy)
      else bar(panel, skin, x, side * y, 0, dx, dy, dz, a, null, 'x', [x, 0, 0])
    }
    if (jelly) {
      for (let k = 0; k < 4; k++) {
        const y = 1.5 + k * .4375, x = 23.875 - k * 4
        seam((i + k) % 2 ? blue : silk, x, y, 4.125, 1.25, y * .86)
        seam(k === 3 ? edge : blue, x + 1, y + .625, .4375, .5, y * .83)
      }
      seam(blue, 10.25, 3.25, 2.375, 2.125, 3.25)
      seam(i % 2 ? silk : blue, i % 2 ? 9.4375 : 9, 4, 1.125, 1.4375, 3)
      seam(iron, 18, 1.875, 15.875, .4375, .4375)
    } else {
      for (let k = 0; k < 4; k++) {
        const y = 2.25 + k * 4.125, x = 25.75 - k * k * .49
        const skin = (k + i) % 3 === 0 ? silk : blue
        seam(skin, x, y, 1.375 + k * .55, 4.375, .82 * (y + 2))
        seam(gold, x - .75 - k * .28, y, .75, 4.375, .625)
        if (k === 2 && !(i % 2)) {
          seam(glass, x - 1.375, y, .75, 2.3125, 1.375)
          seam(gold, x - 1.5, y - 1.4375, .875, 1, 2.125)
        }
      }
      seam(brass, 20.375, 16.5625, 1.625, 1.375, 1.25)
      seam(gold, 20.3125, 15.9375, 1.25, .8125, 13.3125)
    }
  }
  finishModel(jelly ? .465 : .381, jelly ? 138 : 152, jelly ? [12, 198] : [16, 207], [],
    jelly ? [.4375, -.3125, 0] : [.375, -.1875, 0])
}
canopy('iberian_haven', false)
canopy('iberian_lethe', true)
