import { path, box, face, surround, write, item } from './workshop.mjs'

write('template/machine', {
  parent: 'minecraft:block/cube',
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

for (const id of ['core_housing', 'alloy_casing']) {
  const name = 'originium_' + id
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
  item(name)
}

// A bored-out centre leaves room for Create's rotating shaft, even at 45°.
// The metal rim and the timber case have distinct depths.
const filter = 'originium_dust_filter'
const filterParts = [box([0, 0, 2], [16, 16, 14], 'side',
  { north: 'front', south: 'back', up: 'top', down: 'bottom' })]
for (const end of ['front', 'back']) {
  const front = end === 'front'
  const plates = surround(0, 16, 5, front ? 0 : 14, front ? 2 : 16, 'side')
  for (const part of plates) {
    part.faces[front ? 'north' : 'south'] = face(end)
    delete part.faces[front ? 'south' : 'north']
    if (part.from[1] === 0) part.faces.down = face('bottom')
    if (part.to[1] === 16) part.faces.up = face('top')
    filterParts.push(part)
  }
}
write(filter, {
  parent: 'minecraft:block/block',
  textures: {
    front: path(filter), back: path('shaft_port'), side: path('filter_grille'),
    top: path('air_intake'), bottom: path('enamel_panel'), particle: '#side',
  },
  elements: filterParts,
})
item(filter, { elements: [
  ...filterParts,
  box([6, 6, 0], [10, 10, 16], 'side', { north: face('back', [0, 0, 4, 4]), south: face('back', [0, 0, 4, 4]) }),
] })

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
// The cloth is recessed behind a two-pixel rim. Its cutouts reveal the basin.
write('template/attachment', {
  parent: 'minecraft:block/block',
  render_type: 'minecraft:cutout',
  display: attachmentDisplay(7, 16, 155, 0.93),
  textures: { particle: '#front', edge: path('attachment_edge') },
  elements: [
    ...surround(1, 15, 2, 14, 16, 'edge', 'front'),
    box([3, 3, 15], [13, 13, 16], 'front', { up: null, down: null, east: null, west: null }),
  ],
})
for (const id of ['dust_sieve', 'alloy_sieve']) {
  const name = 'originium_' + id
  write(name, { parent: path('template/attachment'), textures: { front: path(name) } })
  item(name)
}

// Match the outer lip, neck and sleeve to the fan nozzle's collision shape.
const nozzle = 'originium_dust_nozzle'
write(nozzle, {
  parent: 'minecraft:block/block',
  render_type: 'minecraft:cutout',
  display: attachmentDisplay(0.5, 22, 140, 0.72),
  textures: {
    particle: '#edge', front: path(nozzle), side: path('nozzle_barrel'),
    edge: path('nozzle_rim'), back: path('attachment_edge'),
  },
  elements: [
    ...surround(1, 15, 2, 1, 3, 'edge', 'front'),
    ...surround(2, 14, 1, 3, 14, 'side', 'back'),
    ...surround(2, 14, 2, 14, 16, 'back'),
    box([3, 3, 4], [13, 13, 4], 'front', { up: null, down: null, west: null, east: null }),
  ],
})
item(nozzle)
