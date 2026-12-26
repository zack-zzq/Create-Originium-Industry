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
export const [ink, night] = pal('151320 0c0c17')
export const iron = pal('151320 232332 323345 43475b 5d667b 808ba0 b5c4cd e4ebe6 fff7dc')
export const brass = pal('31192a 593024 874224 ad6029 d78b34 f3b94c ffe18a fff5c5 fffff0')
export const copper = pal('331a26 602931 8c3d2e b35538 d67547 ef9964 ffc599 ffe6bf fffae4')
export const teal = pal('101a27 142b35 214049 2a5958 3b7469 5c9985 82bca3 b4e0ba e1ffe0')
export const porcelain = pal('252131 544148 77625e 9d836f bba487 dcc6a3 f4e4c4 fff6db fffff8')
export const ice = pal('0b162c 11324e 175371 0c8190 21b8bf 48e7df 93fff7 d8fffb ffffff')
export const amber = pal('361425 641b24 992523 c74117 f87317 ffaf24 ffdb65 fff5b0 fffff9')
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
  constructor(w = 32, h = w, c = 0) {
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
  poly(points, c) {
    return this.map((x, y) => {
      let hit = false
      for (let i = 0, j = points.length - 2; i < points.length; j = i, i += 2) {
        const x0 = points[i],
          y0 = points[i + 1],
          x1 = points[j],
          y1 = points[j + 1]
        // Crossing an edge flips the fill parity for the current scanline.
        const crosses = y0 > y !== y1 > y
        if (crosses && x < ((x1 - x0) * (y - y0)) / (y1 - y0) + x0) hit = !hit
      }
      if (hit) return c
    })
  }
  disk(x, y, r, c) {
    return this.map((i, j) => (Math.hypot(i - x, j - y) <= r ? c : undefined))
  }
  outline(c = ink) {
    const copy = this.data.slice()
    return this.map((x, y, v) => {
      if (
        !v &&
        ((x > 0 && copy[y * this.w + x - 1]) ||
          (x + 1 < this.w && copy[y * this.w + x + 1]) ||
          copy[(y - 1) * this.w + x] ||
          copy[(y + 1) * this.w + x])
      )
        return c
    })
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
