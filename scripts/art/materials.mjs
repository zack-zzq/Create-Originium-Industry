import { Tile, pal, mod } from './pixel.mjs'
import { crystal, sprite } from './swatches.mjs'
import { saveJSON } from './assets.mjs'

// Gangue remains on the rough ore. The split shard has a long, cool cleavage face.
sprite([
  '................',
  '........00000...',
  '......00356640..',
  '....00364544320.',
  '...035543223320.',
  '..0354321bc2210.',
  '..044321cecb120.',
  '.01322abda11330.',
  '.01cb0043211220.',
  '.01203565400010.',
  '..00354443a120..',
  '.0244332bda00...',
  '.03322abc10.....',
  '..01111220......',
  '....00000.......',
  '................',
], crystal).save('item/raw_originium')

sprite([
  '................',
  '...00...........',
  '..06400.........',
  '..075430........',
  '..04654300......',
  '..024655420.....',
  '...024543220....',
  '...012432b210...',
  '....0221bd120...',
  '....011bd1210...',
  '.....0ce12210...',
  '.....0b122230...',
  '......012320....',
  '.......0110.....',
  '........00......',
  '................',
], crystal).save('item/originium_shard')

sprite([
  '................',
  '................',
  '................',
  '.......11.......',
  '......1541......',
  '.....164331.....',
  '....14443231....',
  '...15324b2221...',
  '..134432223321..',
  '.14432443222321.',
  '.1332c322132211.',
  '.12232112211111.',
  '..111111111111..',
  '....11111111....',
  '................',
  '................',
], crystal).save('item/originium_dust')

// A squat, faceted crystal. A narrow amber seam runs along the broken edge.
sprite([
  '................',
  '......000.......',
  '....0067540.....',
  '...036645540....',
  '..03554334540...',
  '..054422234430..',
  '..043232212230..',
  '..04322211bc30..',
  '..032211bcda20..',
  '..0221bceca120..',
  '...01bdda1120...',
  '....0ba11120....',
  '.....001120.....',
  '.......000......',
  '................',
  '................',
], crystal).save('item/originium')

// Same cut after purification. A single reflection travels along the upper left facet.
const gem = sprite([
  '.......aa.......',
  '......afda......',
  '.....agfeca.....',
  '....agfeedca....',
  '...affefeddba...',
  '..afeefeedcba...',
  '..afefeedccba...',
  '..aeddeddccba...',
  '..adddeedccba...',
  '...acddedcba....',
  '...acccddcba....',
  '....abccddba....',
  '.....abccba.....',
  '......abba......',
  '.......aa.......',
  '................',
], crystal)
const sheet = new Tile(16, 16 * 20)
for (let i = 0; i < 20; i++) {
  const frame = new Tile(16).put(gem)
  if (i < 9) {
    frame.map((x, y, c) => {
      const face = 'defg'.split('').findIndex((k) => c === crystal[k])
      const d = Math.abs(x + 4 - y - i)
      if (face >= 0 && y < 10 && d <= 1)
        return crystal['efgg'[Math.min(face + 1 - d, 3)]]
    })
  }
  sheet.put(frame, 0, i * 16)
}
sheet.save('item/purest_originium', 3)

sprite([
  '................',
  '................',
  '........00000...',
  '......00677750..',
  '....00566665640.',
  '.00556566554430.',
  '045655555443320.',
  '034554433223320.',
  '034433322232110.',
  '023222223332100.',
  '0223ba3221100...',
  '.012cba1100.....',
  '..01b1100.......',
  '...0000.........',
  '................',
  '................',
], crystal).save('item/originium_alloy_ingot')

sprite([
  '...........aaa..',
  '..........afgfa.',
  '.........ae23ea.',
  '........ae464a..',
  '.......ae454a...',
  '......afd33a....',
  '......ageba.....',
  '.....hkaaa......',
  '....hkjh........',
  '...hkjh.........',
  '..hljh..........',
  '.hljh...........',
  'aecj............',
  'afda............',
  '.aa.............',
  '................',
]).save('item/originium_debug_wand')
saveJSON('models/item/originium_debug_wand', {
  parent: 'minecraft:item/handheld',
  textures: { layer0: 'create_originium_industry:item/originium_debug_wand' },
})

function ore(deep) {
  const p = deep
    ? pal('262628 333338 414143 4d4d50 5b5b5e 676769 747477')
    : pal('575757 696969 717171 7d7d7d 858585 909090 969696')
  const base = deep
    ? [
        '2344321233433321',
        '3444321233443332',
        '1122311122211111',
        '4331112433212344',
        '3443213443213433',
        '3333213222211132',
        '1122112111132111',
        '2344331123443332',
        '3443321344432332',
        '2211121233221111',
        '1334432132112343',
        '1244322112234332',
        '1122321112132331',
        '2431113433232111',
        '3433233332231332',
        '1222212222211211',
      ]
    : [
        '2233433353333233',
        '2333333443322233',
        '3343323333223334',
        '4333222333333344',
        '3333233445333333',
        '3223333443333433',
        '3323233333323333',
        '3443333322233233',
        '3433322333342223',
        '3333223333443333',
        '2322233334433343',
        '3233334423333343',
        '3333443432333333',
        '3333333333223344',
        '3343332233232333',
        '2333333223333333',
      ]
  const path = (deep ? 'deepslate_' : '') + 'raw_originium_ore'
  const loc = 'create_originium_industry:block/' + path
  const variants = []
  // Mineral pockets cross the bedding at different angles. Neighbouring stone catches
  // a one-texel lip beneath each pocket. Only a few of them reveal the orange seam.
  const stones = [
    [
      [1, 1, ['hh.', '43h', '23b', '.cl']],
      [6, 2, ['.hh.', 'h432', '321l', '2l..']],
      [12, 1, ['h.', '43', '2l']],
      [10, 6, ['..hh', '.h43', 'h322', '32dl', '.cl.']],
      [1, 7, ['.h.', 'h43', '32l', '1l.']],
      [5, 10, ['hh..', '434h', '2cb2', '.2ll']],
      [2, 12, ['3', 'l']],
      [11, 12, ['h.', '43', '2l']],
    ],
    [
      [1, 2, ['h.', '43', '22', 'l.']],
      [6, 1, ['.hh', 'h43', '32b', '.cl']],
      [12, 3, ['.h.', 'h43', '32l', 'bl.']],
      [3, 6, ['hh..', '433h', '2dc2', '.2ll']],
      [8, 8, ['h.', '43', '21', 'l.']],
      [11, 11, ['h..', '43h', '132', '.bl']],
      [1, 12, ['.h', '43', '2l']],
      [6, 13, ['32', '.l']],
    ],
    [
      [2, 1, ['.h.', 'h43', '32l', '2l.']],
      [10, 1, ['hh..', '434h', '23b2', '.cdl']],
      [6, 4, ['h.', '42', '2l']],
      [1, 7, ['hh.', '43h', '23c', '.dl']],
      [8, 7, ['.hh', 'h43', '32l', '1l.']],
      [13, 8, ['3', 'l']],
      [4, 11, ['.hh.', 'h432', '321l', '2l..']],
      [11, 12, ['.h.', 'h43', '2cl']],
    ],
  ]
  const mask = {
    ...crystal,
    4: crystal[deep ? 5 : 4], h: p[deep ? 0 : 1], l: p[5],
  }
  for (const [index, chips] of stones.entries()) {
    const t = new Tile(16)
    t.map((x, y) => p[+base[mod(y + index * 6, 16)][mod(x + index * 5, 16)]])
    chips.forEach(([x, y, rows]) => t.sprite(x, y, rows, mask))
    const suffix = ['', '_2', '_3'][index]
    t.save('block/' + path + suffix)
    saveJSON('models/block/' + path + suffix, {
      parent: 'minecraft:block/cube_all',
      textures: { all: loc + suffix },
    })
    variants.push({ model: loc + suffix })
  }
  saveJSON('blockstates/' + path, { variants: { '': variants } })
}
ore(false)
ore(true)

// A leather headband, a pair of brass goggles and two copper filter caps.
sprite([
  '................',
  '.....hhhhhh.....',
  '...hhklkkjkhh...',
  '..hkjhhhhhhjkh..',
  '.hjhh......hhjh.',
  '.aaaddaaaaedaaa.',
  'affffedccdeeffea',
  'afusrrdeedusrrda',
  'aestqqcbacsqqqca',
  '.adccbj22jbccba.',
  '.ABBBA3454ABBBA.',
  'AEGGFEA33AEFGGEA',
  'AD2D2DA43AD2D2DA',
  '.ACCCBA22ABCCCA.',
  '..AAA..00..AAA..',
  '................',
]).save('item/originium_respirator')

// Both canisters expose their valve and back plate in three-quarter view.
sprite([
  '................',
  '......aaaa......',
  '.....aefdda.....',
  '....AAabaA000...',
  '...AEFFFFEA560..',
  '..AEGFFEEDCA40..',
  '..AfeddcbaaA30..',
  '..ABBCBBAAA430..',
  '..AD454530A420..',
  '..AD434320A320..',
  '..AEAAAAAAC20...',
  '..Adeffedca20...',
  '..ABCDDDDCA0....',
  '...ABCCCBA......',
  '....AAAAA.......',
  '................',
]).save('item/originium_filter_canister')

sprite([
  '................',
  '......aaaa......',
  '.....aefdda.....',
  '....00aba0000...',
  '...05665540560..',
  '..067755433040..',
  '..0feedcbaa030..',
  '..0bcbbaaaa430..',
  '..045aeec20320..',
  '..034afca20320..',
  '..0333aa22220...',
  '..0feeddcba20...',
  '..0abcddcba0....',
  '...0123320......',
  '....00000.......',
  '................',
]).save('item/originium_sealed_canister')

// The status icon fits Minecraft's 18px effect slot.
sprite([
  '..................',
  '.......0000.......',
  '.......0340.......',
  '.......0340.......',
  '....0000320000....',
  '...065324325640...',
  '..06423200234540..',
  '..042130..013320..',
  '.053bd20..0324200.',
  '.043dc20..0223cb0.',
  '.0322420..032cd20.',
  '.0223210..0212320.',
  '.0132100..0012220.',
  '.01200......00110.',
  '..00..........00..',
  '..................',
  '..................',
  '..................',
], crystal, 18).save('mob_effect/ori_dust_sickness')
