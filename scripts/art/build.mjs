import { execFileSync } from 'node:child_process'
import { existsSync, mkdirSync, readdirSync, readFileSync, writeFileSync } from 'node:fs'
import { dirname, join, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'
import { assets } from './assets.mjs'

const target = process.argv[2]
if (process.argv.length !== 3 || (target.startsWith('-') && target !== '--check')) {
  console.error('Run node scripts/art/build.mjs --check or specify an empty output directory.')
  process.exit(2)
}
const verify = target === '--check'
const root = verify
  ? fileURLToPath(new URL('../../src/main/resources/assets/create_originium_industry/', import.meta.url))
  : resolve(target)
if (!verify && existsSync(root) && readdirSync(root).length)
  throw new Error('Choose an empty output directory.')

for (const module of ['coast', 'heraldry', 'relics', 'sentinels', 'crystal', 'infection', 'grass', 'bed', 'machines', 'models', 'meter', 'cooler', 'condenser', 'reactor', 'vessel', 'tools', 'tidesplitter', 'watchlight', 'rapier', 'lantern', 'whalefall', 'daybreak', 'abyss', 'tribunal', 'ordnance', 'materials', 'wear', 'liquids']) {
  await import('./' + module + '.mjs')
}

const differences = []
const reencoded = []
for (const [name, bytes] of assets) {
  const path = join(root, name)
  if (verify) {
    if (!existsSync(path)) differences.push('Missing ' + name)
    else {
      const existing = readFileSync(path)
      if (bytes.equals(existing)) continue
      if (name.endsWith('.png')) {
        reencoded.push(name + '\t' + bytes.toString('base64'))
      } else if (existing.toString().replaceAll('\r\n', '\n') !== bytes.toString()) {
        differences.push('Changed ' + name)
      }
    }
  } else {
    mkdirSync(dirname(path), { recursive: true })
    writeFileSync(path, bytes, { flag: 'wx' })
  }
}
// ImgBot may repack the exact same pixels. Decode all such files in one JVM.
if (reencoded.length) {
  const verifier = fileURLToPath(new URL('./VerifyPng.java', import.meta.url))
  const changed = execFileSync('java', ['-Djava.awt.headless=true', verifier, root], {
    encoding: 'utf8',
    input: reencoded.join('\n') + '\n\n',
    timeout: 30000,
  })
  if (changed.trim()) differences.push(changed.trim())
}
if (differences.length) {
  console.error(differences.join('\n'))
  process.exitCode = 1
} else {
  console.log((verify ? 'Verified ' : 'Generated ') + assets.size + ' assets in ' + root)
}
