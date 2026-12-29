import { saveModel } from './assets.mjs'
import { ramp, sprite, workshop } from './swatches.mjs'

const colours = {
  ...workshop,
  ...ramp('opqrstuv', '0b1820 122d37 1c4548 28625c 308583 4db9ae 88e7d7 d9fff2'),
  ...ramp('wxyz', '273d74 4c74b0 74c7fa ebffff'),
  ...ramp('HIJKLMN', '462033 802c32 c0452f e46b27 ffa835 ffdd73 fff9d5'),
}

function salvage(id, pixels) {
  sprite(pixels, colours).save('item/' + id)
  saveModel('models/item/' + id, {
    parent: 'minecraft:item/generated',
    textures: { layer0: 'create_originium_industry:item/' + id },
  })
}

// Layered pressure plates with a raised lip and three peened copper rivets.
salvage('aegir_pressure_scute', [
  '................',
  '......oo........',
  '.....ovuo..ooo..',
  '...ootsquooFDC0.',
  '..outFErtr0EC0..',
  '.ovsrDCqsrqpso..',
  '.otrrrqprrotuqo.',
  '.oprqpstuutrrso.',
  '.otstuusqqFErqo.',
  '.ousrFEqqrDCqp0.',
  '..otqDCrrqpp0C0.',
  '..osrqqqpp0DE0..',
  '...oppqp0DE00...',
  '...0BC0DE00.....',
  '....0BD00.......',
  '.....00.........',
])

// The bell's luminous core is suspended between the two halves of a membrane.
salvage('aegir_resonant_marrow', [
  '................',
  '.......oo.......',
  '.....oovuo......',
  '....ovuwxuo.....',
  '...ouyxxwyuo....',
  '..ouyxwuvwyxo...',
  '..oywwvzzvwxuoo.',
  '.ouwwvzuuzvwuso.',
  '.otuvzyttyzvuqo.',
  '.oprtuvyyvutro..',
  '..owxrtvvtqwo...',
  '...opoquuooxo...',
  '...oqoovuooso...',
  '......otuoo.....',
  '.....oto........',
  '................',
])

// Wound spring, square arbor and the hound's red enamel retaining clip.
salvage('iberian_winch_spring', [
  '................',
  '.....00000...00.',
  '...0078987000e0.',
  '..0785000578e0..',
  '.07520888720570.',
  '.08208600580260.',
  '0750860fe038050.',
  '082050edc082080.',
  '070050dc0082070.',
  '075038000782070.',
  '.06026788720560.',
  '.0570000000570..',
  '..037766667JH0..',
  '...0023340JI0...',
  '.....0000IH0....',
  '.........00.....',
])

// A white-hot filament caught in a brass lantern collar.
salvage('iberian_everburning_wick', [
  '.........H......',
  '........HJH.....',
  '......HHJKH.....',
  '.....HJKLKHH.H..',
  '.....HKLMKJHHJH.',
  '...HHKLMNLKJJKH.',
  '...HJLNMNLKLLH..',
  '...HJMNNMLLJH...',
  '...0dJLMLJH0....',
  '..0ebegLJ0f0....',
  '.0f4c0efeec0....',
  '.0c82cecc0......',
  '..0f8dc00.......',
  '..0c0e0.........',
  '...000..........',
  '................',
])

// A swept hydrofoil, with two brass hinge bolts on the salvaged root.
salvage('aegir_trim_fin', [
  '................',
  '.............oo.',
  '...........oovo.',
  '.........oovuo..',
  '.......oovutro..',
  '......ovutsoo...',
  '.....ovuturo....',
  '....ovutuqro....',
  '...oututoqoro...',
  '..outuroo...o...',
  '..otsroo........',
  '.0DGs0FE0.......',
  '.0CDB0DB0.......',
  '..0D00B0........',
  '...00.0.........',
  '................',
])

// Forked bell reed with a bob-weight. Retain a dark gap between the tines.
salvage('iberian_echo_reed', [
  '................',
  '...........0a0..',
  '..........0gfa..',
  '.........0fea0..',
  '........0fea.0f0',
  '.......0fea.0gea',
  '......0gea.0fea0',
  '.....0gea.0fea0.',
  '.....0gea0fea0..',
  '......0Lgba00...',
  '....0ea00ba.....',
  '...0ga...0......',
  '..0Ggc0.........',
  '.0DMKda.........',
  '..0BC0..........',
  '................',
])
