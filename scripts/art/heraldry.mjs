// Site insignia. Banners use a 20 by 40 cloth and shields a 10 by 20 inset.
// The halves below are drawn independently at both resolutions so the voids stay legible.
import { Tile, pal } from './pixel.mjs'
import { brass } from './workshop.mjs'
import { saveJSON } from './assets.mjs'

const paper = pal('372735 614333 976444 b98858 d3ac72 e5c28b f3d9a2 ffe9c0')
const teal = pal('113441 1d5360 2a7374 46b4ac 9de3ca')
const claret = pal('471d2d 6b2935 993a46 c85853 f99564')
const thread = pal('d7d7d7 dfdfdf e8e8e8 f2f2f2 f9f9f9 ffffff')

function cloth(rows, size) {
  const [w, h] = size
  const tile = new Tile(w, h)
  const start = Math.floor((h - rows.length) / 2)
  if (start < 0) throw Error('Insignia exceeds the cloth')
  for (const [y, row] of rows.entries()) {
    if (row.length !== w / 2 || /[^.#]/.test(row)) throw Error('Bad half row ' + row)
    for (let x = 0; x < row.length; x++) {
      if (row[x] === '.') continue
      const ink = thread[(x * 11 + y * 17 + (y >> 1) * 3) % thread.length]
      tile.dot(x, y + start, ink).dot(w - x - 1, y + start, ink)
    }
  }
  return tile
}

function scroll(id, motif, ink) {
  const tile = new Tile()
  // Curled corners, alternating parchment folds, a coloured tail and a crimped brass end.
  tile.rect(3, 1, 10, 13, paper[0]).rect(2, 2, 12, 12, paper[0])
  tile.rect(3, 3, 10, 10, paper[4]).rect(4, 3, 8, 10, paper[6])
  tile.rect(4, 4, 1, 7, paper[5]).rect(5, 5, 1, 5, paper[7])
  tile.rect(10, 4, 1, 7, paper[5]).rect(11, 4, 1, 8, paper[4])
  for (const y of [1, 11]) {
    tile.rect(2, y, 12, 4, paper[1]).rect(1, y + 1, 14, 2, paper[0])
    tile.rect(2, y + 1, 12, 2, paper[3]).rect(3, y + 1, 10, 1, paper[7])
    tile.rect(4, y + 2, 9, 1, paper[5]).dot(2, y + 1, paper[5]).dot(13, y + 2, paper[1])
    tile.rect(4, y, 2, 4, ink[1]).rect(4, y + 1, 2, 1, ink[3]).dot(4, y + 1, ink[4])
    tile.rect(11, y, 1, 4, brass[2]).dot(11, y + 1, brass[7]).dot(11, y + 2, brass[4])
  }
  tile.rect(10, 12, 3, 3, ink[0]).dot(10, 15, ink[1]).dot(12, 15, ink[1])
  tile.rect(10, 11, 3, 3, brass[1]).rect(11, 10, 1, 5, ink[1]).rect(9, 12, 5, 1, ink[1])
  tile.rect(10, 11, 3, 2, ink[2]).dot(11, 11, brass[7]).dot(11, 12, brass[5]).dot(10, 12, ink[3])
  tile.sprite(5, 5, motif, { '#': ink[0], '+': ink[2], o: paper[3] })
  const item = id + '_banner_pattern'
  tile.save('item/' + item)
  saveJSON('models/item/' + item, {
    parent: 'minecraft:item/generated',
    textures: { layer0: 'create_originium_industry:item/' + item },
  })
}

function insignia(id, banner, shield, motif) {
  const clothMask = cloth(banner, [20, 40])
  // Cloth folds around the pole. Both outside faces use the same mirrored crest.
  new Tile(64).put(clothMask, 1, 1).put(clothMask, 22, 1).save('entity/banner/' + id)
  new Tile(64).put(cloth(shield, [10, 20]), 2, 2).save('entity/shield/' + id)
  scroll(id, motif, id.startsWith('aegir_') ? teal : claret)
}

// The dial has two broken concentric circles, calibration teeth and a central needle.
insignia('aegir_tide_dial', [
  '.........#',
  '.........#',
  '........##',
  '.........#',
  '.....#####',
  '....######',
  '...##....#',
  '..##.....#',
  '.##...##.#',
  '.##..##..#',
  '.##.##..##',
  '..#.##.###',
  '####..###.',
  '####..###.',
  '..#.##.###',
  '.##.##..##',
  '.##..##..#',
  '.##...##.#',
  '..##.....#',
  '...##....#',
  '....######',
  '.....#####',
  '.........#',
  '........##',
  '.........#',
  '.........#',
], [
  '....#',
  '....#',
  '..###',
  '.#..#',
  '#...#',
  '#.##.',
  '##..#',
  '##..#',
  '#.##.',
  '#...#',
  '.#..#',
  '..###',
  '....#',
  '....#',
], ['..##..', '.#..#.', '#.++.#', '#.++.#', '.#..#.', '..##..'])

// A keystone pulled free of its arch, a hanging droplet and two reflected currents.
insignia('aegir_split_arch', [
  '.........#',
  '........##',
  '.......###',
  '........##',
  '.....##..#',
  '....###...',
  '...###....',
  '..###....#',
  '.###.....#',
  '.##.....##',
  '.##.....##',
  '.##....###',
  '.##....###',
  '####...###',
  '.##.....##',
  '.##......#',
  '.##.......',
  '.##.......',
  '####....##',
  '#####..###',
  '....####..',
  '..........',
  '...##...##',
  '....####..',
], [
  '....#',
  '...##',
  '..#.#',
  '.##..',
  '##..#',
  '#...#',
  '#..##',
  '##.##',
  '#...#',
  '#....',
  '##..#',
  '..##.',
  '....#',
  '..##.',
], ['.####.', '.#..#.', '#.++.#', '#.++.#', '#....#', '.+##+.'])

// The light is cut out of a solid lantern room, with the same stepped cap as the beacon.
insignia('iberian_last_light', [
  '.........#',
  '.........#',
  '........##',
  '.......###',
  '......####',
  '.....#####',
  '....######',
  '......#...',
  '..#...#..#',
  '...##.#.##',
  '......#..#',
  '####..#...',
  '......####',
  '...#######',
  '....######',
  '......###.',
  '......###.',
  '......####',
  '......####',
  '.....###..',
  '.....###..',
  '.....#####',
  '.....#####',
  '....######',
  '...#######',
  '..........',
  '.###....##',
  '...######.',
], [
  '....#',
  '....#',
  '...##',
  '..###',
  '...#.',
  '##.#.',
  '...##',
  '..###',
  '...#.',
  '...##',
  '...##',
  '..##.',
  '..###',
  '.####',
  '.....',
  '.##.#',
], ['..++..', '.####.', '+.##.+', '..##..', '.#..#.', '.####.'])

// Eight panes around an empty quatrefoil, flanked by the tall points of the gable.
insignia('iberian_salt_rose', [
  '.........#',
  '.........#',
  '........##',
  '.........#',
  '...#....##',
  '...###.###',
  '...####..#',
  '....###..#',
  '..#..###.#',
  '.###..####',
  '..####.##.',
  '....####..',
  '.#####.#..',
  '.#####.#..',
  '....####..',
  '..####.##.',
  '.###..####',
  '..#..###.#',
  '....###..#',
  '...####..#',
  '...###.###',
  '...#....##',
  '.........#',
  '........##',
  '.........#',
  '.........#',
], [
  '....#',
  '....#',
  '.#.##',
  '.##.#',
  '..###',
  '##.#.',
  '.##..',
  '.##..',
  '##.#.',
  '..###',
  '.##.#',
  '.#.##',
  '....#',
  '....#',
], ['+.##.+', '.####.', '##..##', '##..##', '.####.', '+.##.+'])

// The pressure well seen through the half-closed iris of the sunken city.
insignia('aegir_oculus', [
  '.........#',
  '........##',
  '........##',
  '...#...##.',
  '...##..##.',
  '....####..',
  '.....#....',
  '......####',
  '....######',
  '...###....',
  '..##...###',
  '.##...##.#',
  '##...##..#',
  '#...##..##',
  '##..##..##',
  '.##..##..#',
  '..##..##.#',
  '...##..###',
  '....###...',
  '.....#####',
  '...#...###',
  '..##......',
  '...##.####',
  '....###..#',
  '......##.#',
  '.......###',
  '........##',
  '.........#',
  '.........#',
], [
  '....#', '..#.#', '...#.', '...##', '..#..', '.#.##', '#.#.#', '#.#.#', '.#.##',
  '..#..', '...##', '.#...', '..###', '....#',
], ['..++..', '.####.', '#.##.#', '.####.', '..++..', '..##..'])

// A pair of bells and clappers suspended from the broken arch of the west front.
insignia('iberian_vespers', [
  '.........#',
  '........##',
  '.......##.',
  '......##..',
  '.....##..#',
  '....##..##',
  '...##....#',
  '..##.....#',
  '..#.......',
  '.#########',
  '.#########',
  '.....##...',
  '....####..',
  '...##..##.',
  '...#....#.',
  '...#....#.',
  '...#....#.',
  '..##....##',
  '..#......#',
  '.#########',
  '.....##...',
  '.....##...',
  '..........',
  '..##......',
  '...###....',
  '.....###..',
  '........##',
  '.........#',
], [
  '....#', '...#.', '..#.#', '.#..#', '#####', '..#..', '.###.', '.#.#.', '.#.#.', '#...#',
  '#####', '..#..', '.....', '.#...', '..##.', '....#',
], ['..##..', '.#..#.', '######', '.#..#.', '#.##.#', '.#..#.'])
