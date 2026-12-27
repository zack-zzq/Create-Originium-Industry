import { Tile } from './pixel.mjs'
import { crystal } from './swatches.mjs'

// Two strips of fractured black shale. Cube UVs start at different depths,
// so veins branch across the caps and continue around the exposed edges.
const rock = [
  '1324344211103243',
  '12455321bca13322',
  '1234310bd1245411',
  '134310de11443210',
  '01321egc02432102',
  '0bdb1fd0b12310ab',
  '431cec01ac0aba11',
  '3241d1120df01432',
  '12101b1100b23542',
  '34210ac123403421',
  '453210d034412211',
  '320110cb131312ba',
  '301cb10d1041bc01',
  '10ba0acfacb10231',
  'a012431c00123543',
  '0124321012344321',
]
const sheet = new Tile(64, 32)
sheet.map((x, y) => {
  if (y >= 16) return crystal['dedecfcg'[(x + y * 3) & 7]]
  const u = x < 32 ? x % 16 : 15 - x % 16
  const v = x < 32 ? y : (y + 5) % 16
  return crystal[rock[v][u]]
})

// Large shaft (3×4×3), shoulder (2×2×2), tip (1×1×1) and stub (2×3×2).
// A pale edge faces the light. The amber vein widens towards the root.
sheet.sprite(0, 16, [
  '113566453210' + '14545321' + '3652' + '13554221',
  '135443532210' + '13434210' + '4631' + '12433210',
  '134342421110' + '13532411' + '1311' + '12443410',
  '253462135220' + '23412310' + '1111' + '214d1320',
  '14535125d210' + '12312310' + '1111' + '3be21dc1',
  '151d31df120a' + '11111111' + '1111' + '11111111',
  '1ce101fe01dc' + '11111111' + '1111' + '11111111',
], crystal)
sheet.save('entity/originium_infection')
