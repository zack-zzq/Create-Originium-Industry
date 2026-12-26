// Original pixel art source, 1 coordinate = one output pixel. Node 22.2+
import { add, savePng } from './assets.mjs'

// Each swatch is an opaque RGBA integer. Zero is reserved for transparent pixels.
export const pal = (line) =>
  line
    .trim()
    .split(/\s+/)
    .map((hex) => {
      if (!/^[0-9a-f]{6}$/i.test(hex)) throw new Error('Invalid RGB colour ' + hex)
      return parseInt(hex + 'ff', 16)
    })
export const clamp = (v, lo, hi) => Math.min(hi, Math.max(lo, v))
export const mod = (v, d) => ((v % d) + d) % d
export const TAU = Math.PI * 2
export function rng(n = 1) {
  return () => {
    n = (Math.imul(n, 1664525) + 1013904223) >>> 0
    return n / 4294967296
  }
}

// All drawing coordinates refer to pixels. Chained strokes clip at the tile edges.
export class Tile {
  constructor(w = 16, h = w, c = 0) {
    this.w = w
    this.h = h
    this.data = new Uint32Array(w * h).fill(c)
  }
  get(x, y) {
    return x < 0 || y < 0 || x >= this.w || y >= this.h ? 0 : this.data[y * this.w + x]
  }
  dot(x, y, c) {
    if (!Number.isInteger(c)) throw new Error('Missing palette entry at ' + x + ', ' + y)
    x = Math.round(x)
    y = Math.round(y)
    if (x >= 0 && y >= 0 && x < this.w && y < this.h) this.data[y * this.w + x] = c
    return this
  }
  rect(x, y, w, h, c) {
    for (let j = y; j < y + h; j++) for (let i = x; i < x + w; i++) this.dot(i, j, c)
    return this
  }
  line(x, y, X, Y, c, r = 0) {
    const n = Math.max(Math.abs(x - X), Math.abs(y - Y), 1)
    for (let i = 0; i <= n; i++)
      this.rect(
        Math.round(x + ((X - x) * i) / n) - r,
        Math.round(y + ((Y - y) * i) / n) - r,
        2 * r + 1,
        2 * r + 1,
        c,
      )
    return this
  }
  map(f) {
    for (let y = 0; y < this.h; y++)
      for (let x = 0; x < this.w; x++) {
        const c = f(x, y, this.get(x, y))
        if (c !== undefined) this.dot(x, y, c)
      }
    return this
  }
  put(tile, x = 0, y = 0) {
    tile.map((i, j, c) => {
      if (c) this.dot(x + i, y + j, c)
    })
    return this
  }
  sprite(x, y, src, colors) {
    src.forEach((row, j) =>
      [...row].forEach((s, i) => {
        if (s === '.' || s === ' ') return
        if (!(s in colors)) throw Error('Unknown symbol ' + s)
        this.dot(x + i, y + j, colors[s])
      }),
    )
    return this
  }
  save(name, frameTime) {
    if (frameTime !== undefined) {
      if (this.h % this.w !== 0 || !Number.isInteger(frameTime) || frameTime <= 0) {
        throw new Error('Invalid animation strip for ' + name)
      }
      const meta = { animation: { frametime: frameTime } }
      add('textures/' + name + '.png.mcmeta', JSON.stringify(meta, null, 2) + '\n')
    }
    const { w, h } = this,
      stride = w * 4 + 1,
      buf = Buffer.alloc(stride * h)
    this.map((x, y, c) => {
      buf.writeUInt32BE(c, stride * y + 1 + x * 4)
    })
    savePng(name, w, h, buf)
  }
}
