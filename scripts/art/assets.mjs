import { deflateSync, crc32 } from 'node:zlib'

// Assemble every asset in memory so a failed render cannot partially update the project.
export const assets = new Map()

export function add(path, content) {
  if (!/^(?:[a-z0-9_]+\/)+[a-z0-9_]+\.(json|png|png\.mcmeta)$/.test(path))
    throw new Error('Invalid asset path ' + path)
  if (assets.has(path)) throw new Error('Duplicate asset ' + path)
  assets.set(path, Buffer.from(content))
}

export function saveJSON(path, data) {
  add(path + '.json', JSON.stringify(data, null, 2) + '\n')
}

// Keep model vectors, UV rectangles and single-property faces readable in diffs.
export function saveModel(path, data) {
  const compact = JSON.stringify(data, null, 2)
    .replace(
      /\[\n[ ,\n.\d-]+\]/g,
      (s) => '[ ' + s.replace(/\s+/g, '').slice(1, -1).split(',').join(', ') + ' ]',
    )
    .replace(/\{\n\s+"(texture|uv|model|rotation)": [^{}]+?\n\s+\}/g, (s) => s.replace(/\s+/g, ' '))
  add(path + '.json', compact + '\n')
}

const u32 = (n) => {
  const b = Buffer.alloc(4)
  b.writeUInt32BE(n)
  return b
}
function chunk(name, data) {
  const b = Buffer.concat([Buffer.from(name), data])
  return Buffer.concat([u32(data.length), b, u32(crc32(b))])
}

// Every scanline starts with a zero filter byte. The cluster atlas is RGB, the other sprites RGBA.
export function savePng(name, width, height, pixels, channels = 4) {
  if (pixels.length !== height * (1 + width * channels) || ![3, 4].includes(channels))
    throw new Error('Unexpected pixel layout for ' + name)
  const header = Buffer.concat([u32(width), u32(height), Buffer.of(8, channels === 3 ? 2 : 6, 0, 0, 0)])
  add(
    'textures/' + name + '.png',
    Buffer.concat([
      Buffer.from('89504e470d0a1a0a', 'hex'),
      chunk('IHDR', header),
      chunk('IDAT', deflateSync(pixels, { level: 9 })),
      chunk('IEND', Buffer.alloc(0)),
    ]),
  )
}
