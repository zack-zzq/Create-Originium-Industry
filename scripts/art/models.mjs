import { saveModel as save } from './assets.mjs'
const ns = 'create_originium_industry:'
const path = (id) => ns + 'block/' + id
const full = (s) => 'originium_' + s
const write = (key, data) => save('models/block/' + key, data)
const item = (key) => save('models/item/' + full(key), { parent: path(full(key)) })
const gui = (x, y, s) => ({ rotation: [x, y, 0], translation: [0, 0, 0], scale: [s, s, s] })
write('template/machine', {
  parent: 'minecraft:block/cube',
  gui_light: 'front',
  display: { gui: gui(24, 148, 0.656) },
  textures: {
    particle: '#side',
    north: '#front',
    south: '#back',
    west: '#side',
    east: '#side',
    up: '#top',
    down: '#bottom',
  },
})
function machine(name, side, top, back = 'shaft_port', bottom = 'enamel_panel') {
  const front = full(name)
  write(front, {
    parent: path('template/machine'),
    textures: {
      front: path(front),
      side: path(side),
      top: path(top),
      back: path(back),
      bottom: path(bottom),
    },
  })
  item(name)
}
machine('dust_filter', 'filter_grille', 'air_intake')
machine('dust_meter', 'meter_pipes', 'enamel_panel', 'enamel_panel')
machine('power_core', 'core_vents', 'core_hatch', 'shaft_port', 'core_hatch')
for (const id of ['core_housing', 'alloy_casing']) {
  const name = full(id)
  write(name, {
    parent: path('template/machine'),
    textures: {
      front: path(name),
      back: '#front',
      side: '#front',
      top: path(id === 'core_housing' ? 'core_hatch' : 'casing_lid'),
      bottom: '#top',
    },
  })
  item(id)
}
function states(id, property, values, side) {
  let variants = {}
  for (let i = 0; i < values.length; i++) {
    const base = full(id),
      model = i === 0 ? base : base + '_' + values[i]
    if (i > 0)
      write(model, {
        parent: path(base),
        textures: { front: path(model), ...(side ? { side: path(side + '_' + values[i]) } : {}) },
      })
    for (let [facing, y] of Object.entries({ north: 0, south: 180, west: 270, east: 90 })) {
      variants['facing=' + facing + ',' + property + '=' + values[i]] = {
        model: path(model),
        ...(y ? { y } : {}),
      }
    }
  }
  save('blockstates/' + full(id), { variants })
}
states('dust_meter', 'risk', ['safe', 'low', 'medium', 'high', 'critical'])
states('power_core', 'indicator', ['industrial', 'stable', 'alarm'], 'core_vents')
// Rotation about the physical centre of a rear-mounted part. Right/left hand transforms stay symmetrical.
function attachmentDisplay(d, x, y, s) {
  const rad = Math.PI / 180
  const view = (a, b, k, h = 0) => {
    const t = [
      -d * k * Math.sin(b * rad),
      h + d * k * Math.sin(a * rad) * Math.cos(b * rad),
      -d * k * Math.cos(a * rad) * Math.cos(b * rad),
    ]
    return { rotation: [a, b, 0], translation: t.map((n) => Math.round(n * 100) / 100), scale: [k, k, k] }
  }
  return {
    gui: view(x, y, s),
    ground: view(0, 180, 0.34, 3),
    fixed: view(0, 180, 0.65),
    thirdperson_righthand: view(40, 145, 0.42, 2.5),
    firstperson_righthand: view(0, 135, 0.48),
    firstperson_lefthand: view(0, 135, 0.48),
  }
}
const face = (tex, uv, rotation = 0, cullface = null) => ({
  uv,
  texture: '#' + tex,
  ...(rotation ? { rotation } : {}),
  ...(cullface ? { cullface } : {}),
})
const fulluv = [0, 0, 16, 16]
const sides = (tex, uv = fulluv) => ({
  west: face(tex, uv),
  east: face(tex, [uv[2], uv[1], uv[0], uv[3]]),
  up: face(tex, uv, 270),
  down: face(tex, uv, 90),
})
// North-facing coordinates. 14x14 plate standing two pixels proud of the support, including its lip.
function flanged(r, q, z, d, base, edge, side, back, port = false) {
  const l = 8 - r,
    h = 8 + r,
    a = l + q,
    b = h - q,
    u = (q * 8) / r,
    ms = 16 - u
  const parts = [
    {
      from: [8 - base, 8 - base, z + d],
      to: [8 + base, 8 + base, 16],
      faces: {
        north: face('front', port ? [2, 2, 14, 14] : fulluv),
        south: face(back, fulluv, 0, 'south'),
        ...sides(side),
      },
    },
  ]
  function rail(x1, y1, x2, y2, uv, axes) {
    const faces = { north: face('front', uv) }
    for (let dir of axes)
      faces[dir] = face(
        edge,
        dir === 'east' || dir === 'west' ? [0, uv[1], 16, uv[3]] : [0, 0, 16, 16],
        dir === 'down' ? 90 : dir === 'up' ? 270 : 0,
      )
    if (port) faces.south = face('front', uv)
    parts.push({ from: [x1, y1, z], to: [x2, y2, z + d], faces })
  }
  rail(l, b, h, h, [0, 0, 16, u], ['up', 'down', 'west', 'east'])
  rail(l, l, h, a, [0, ms, 16, 16], ['up', 'down', 'west', 'east'])
  rail(l, a, a, b, [ms, u, 16, ms], ['west', 'east'])
  rail(b, a, h, b, [0, u, u, ms], ['west', 'east'])
  return parts
}
write('template/attachment', {
  parent: 'minecraft:block/block',
  gui_light: 'front',
  display: attachmentDisplay(7, 18, 155, 0.94),
  textures: { particle: '#front', edge: path('attachment_edge') },
  elements: flanged(7, 1.75, 14, 0.5, 7, 'edge', 'edge', 'front'),
})
for (const key of ['dust_sieve', 'alloy_sieve', 'cooling_chamber', 'super_cooling_chamber']) {
  let name = full(key)
  write(name, { parent: path('template/attachment'), textures: { front: path(name) } })
  item(key)
}
write('originium_dust_nozzle', {
  parent: 'minecraft:block/block',
  gui_light: 'front',
  display: attachmentDisplay(0.5, 20, 144, 0.71),
  textures: {
    particle: '#side',
    front: path('originium_dust_nozzle'),
    side: path('nozzle_barrel'),
    edge: path('nozzle_rim'),
    back: path('air_intake'),
  },
  elements: flanged(7, 2, 1, 2, 6, 'edge', 'side', 'back', true),
})
item('dust_nozzle')
