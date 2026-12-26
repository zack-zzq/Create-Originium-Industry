import { Tile, pal } from './pixel.mjs'

// Compact indexed sprites. Each character describes one texel, from shadow to light.
export function ramp(keys, colours) {
  const values = pal(colours)
  if (keys.length !== values.length) throw Error('Incomplete ramp ' + keys)
  return Object.fromEntries([...keys].map((k, i) => [k, values[i]]))
}

export const crystal = {
  ...ramp('01234567', '161317 231e20 342d2f 453f42 585357 726f72 939094 bdb9b9'),
  ...ramp('abcdefg', '522919 8b3d1e ba5e22 ea8c32 f7b748 ffdf85 fff8cf'),
}

export const workshop = {
  ...ramp('0123456789', '191819 2a2828 3e3d3c 515151 696969 878888 a2a29f c1c0bd e0dfd9 f6f5ed'),
  ...ramp('abcdefg', '48271c 6a3924 8b522d a97842 d29f59 ebc579 f9e7b1'), // brass
  ...ramp('ABCDEFG', '3b221d 602f23 84402f a4553a c16e4e e1926e f9bb90'), // copper
  ...ramp('hijklmn', '302119 493020 66432b 845834 a17446 be9159 e3bb81'), // leather
  ...ramp('pqrstu', '1b292a 293e3f 3c5d61 65888b 99b9b7 d4e1d4'), // tinted glass
}

export function sprite(rows, colours = workshop, size = 16) {
  if (rows.length !== size || rows.some((r) => r.length !== size)) {
    throw Error('Expected ' + size + ' × ' + size + ', got ' + rows.length + ' rows. Check ' + rows.filter((r) => r.length !== size))
  }
  return new Tile(size).sprite(0, 0, rows, colours)
}
