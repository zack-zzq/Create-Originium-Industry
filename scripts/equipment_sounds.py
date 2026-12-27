#!/usr/bin/env python3
"""Mix recorded equipment sounds locally, or check the packaged effects without downloading anything."""

import argparse
from collections import defaultdict
from functools import lru_cache
from hashlib import sha256
import json
from pathlib import Path
import re
import subprocess

import numpy as np
from scipy import signal


ROOT = Path(__file__).resolve().parents[1]
NAMESPACE = 'create_originium_industry'
RESOURCES = ROOT / 'src/main/resources'
ASSETS = RESOURCES / 'assets' / NAMESPACE
PACKS = json.loads(Path(__file__).with_name('foley_sources.json').read_text(encoding='utf8'))
CREDITS = RESOURCES / 'COI-SOUND-CREDITS.txt'
FFMPEG = ['ffmpeg', '-nostdin', '-v', 'error', '-threads', '1']
RECORDINGS = {}


def locate(folder):
    """Match unmodified originals by content. File names may vary between mirrors."""
    wanted = {info['sha256']: name for name, info in PACKS['takes'].items()}
    for path in folder.rglob('*'):
        if path.suffix.lower() not in ('.wav', '.flac', '.ogg') or not path.is_file():
            continue
        name = wanted.pop(sha256(path.read_bytes()).hexdigest(), None)
        if name:
            RECORDINGS[name] = path
    if wanted:
        paths = (PACKS['takes'][name]['path'] for name in wanted.values())
        raise ValueError('Missing or changed recording(s)\n' + '\n'.join(paths))


def decode(args, data=None):
    output = subprocess.check_output([*FFMPEG, *args, '-map', '0:a:0', '-ac', '1', '-ar', str(RATE),
                                      '-f', 'f32le', '-'], input=data)
    return np.frombuffer(output, '<f4').astype(float)


@lru_cache(maxsize=20)
def recording(name):
    return decode(['-i', str(RECORDINGS[name])])


def variant(name, index):
    return name if index == 0 else f'{name}_{index + 1}'


RATE = 48000
MS = RATE // 1000


def db(level):
    return 10 ** (level / 20)


def peak(sample):
    return np.max(np.abs(sample))


def loudest_window(sample, ms=40):
    # A sliding window captures the initial contact even when the file has a long tail.
    size = min(len(sample), ms * MS)
    sums = np.concatenate(([0.], np.cumsum(sample * sample)))
    return np.sqrt(np.max(sums[size:] - sums[:-size]) / size)


class Cue:
    """Place short takes on a timeline. All source and timeline offsets are in milliseconds."""

    def __init__(self, name, duration, level=-14.5):
        self.name = name
        self.event = re.sub(r"_\d+$", "", name)
        self.takes = set()
        self.level = level
        self.wave = np.zeros(duration * MS)

    def add(self, take, gain, at, start, end, speed=100, hp=65, lp=13000, attack=2, release=25):
        self.takes.add(take)
        if not RECORDINGS:
            return
        source = recording(take)
        part = source[start * MS:end * MS]
        if len(part) == 0 or end * MS > len(source) + MS:
            raise ValueError(f"Invalid cut {take} {start}..{end} ({len(source) / MS:.1f} ms)")
        part = signal.resample_poly(part, 100, speed)
        part = signal.sosfilt(signal.butter(2, [hp, lp], 'bandpass', fs=RATE, output='sos'), part)
        start = at * MS
        part = part[:len(self.wave) - start]
        for buf, fade in ((part, attack), (part[::-1], release)):
            count = min(len(part), round(fade * MS))
            buf[:count] *= np.linspace(0, 1, count) ** 1.5
        self.wave[start:start + len(part)] += part * db(gain) / peak(part)

    def master(self):
        x = self.wave.copy()
        x *= min(db(self.level) / loudest_window(x), 1.3 / peak(x))
        # A soft knee catches stray pin strikes. Preserve the body and the quiet decay.
        headroom = .68
        delta = np.maximum(np.abs(x) - headroom, 0)
        x = np.where(delta > 0, np.sign(x) * (headroom + .13 * delta / (.13 + delta)), x)
        x[-480:] *= np.linspace(1, 0, 480) ** 2
        return x.astype('<f4')


def tools():
    # Overlap the steady spindle bed between consecutive work cues.
    for fast in (False, True):
        for i, (air, motor, knocks, heads) in enumerate((
                (0, 1435, (228, 645, 1092), (624, 1040, 1820)),
                (3050, 2030, (1520, 1938, 2347), (2634, 3056, 3459)),
                (6062, 2860, (2766, 3190, 228), (3854, 2219, 624)))):
            drill = Cue(variant('drill_overdrive' if fast else 'drill_work', i), 385 if fast else 591, -15)
            drill.add('pneumatic', -11, 0, air, air + 503, 127 if fast else 83, 150, 5100, 17, 95)
            drill.add('drill_long', -6, 0, motor, motor + 501, 92 if fast else 67, 110, 4600, 35, 71)
            for j, (strike, knock) in enumerate(zip(knocks, heads)):
                at = (2, 99, 201)[j] if fast else (2, 168, 334)[j]
                accent = (0, -3, -1)[(j+i) % 3]
                drill.add('dull_hammering', accent, at, strike, strike + 156, 134 if fast else 112, 102, 4400, 2, 48)
                drill.add('low_hammering', -6 + accent, at, knock, knock + 165, 128 if fast else 102, 62, 1710, 2, 52)
                drill.add('metal_hammering', -11 + accent, at + 1, 718, 837, 68 if fast else 54, 460, 6400, 3, 84)
            yield drill

    for fast in (False, True):
        for i, (motor, teeth, split, start) in enumerate((
                (5620, 328, 'crack01', 178), (5710, 780, 'crack02', 397), (5780, 1500, 'crack03', 131))):
            saw = Cue(variant('saw_overdrive' if fast else 'saw_work', i), 407 if fast else 515, -15)
            saw.add('chainsaw', -4, 0, motor, motor + 456, 105 if fast else 80, 98, 5800, 32, 86)
            saw.add('saw', -2, 8, teeth, teeth + 568, 137 if fast else 108, 135, 5400, 16, 79)
            saw.add(split, 0, 4, start, start + 454, 117 if fast else 92, 80, 6700, 10, 83)
            yield saw

    for i, key in enumerate(('singlewind1', 'singlewind2', 'singlewind3')):
        probe = Cue(variant('probe_tick', i), 233, -15)
        probe.add(key, 0, 0, 9, 143, 111, 78, 6800)
        probe.add('dull_ping', -10, 10, 218, 393, 59, 400, 7800, 3, 72)
        yield probe

    engage = Cue('clutch_in', 376)
    engage.add('multiwind1', -6, 0, 64, 399, 125, 85, 6000)
    engage.add('lock_turn_03', -1, 6, 283, 669, 114, 145, 8100)
    engage.add('dull_hammering', 0, 102, 645, 881, 99, 55, 1200)
    yield engage

    release = Cue('clutch_out', 421)
    release.add('lock_insert_02', 0, 0, 219, 615, 105, 106, 8200)
    release.add('multiwind1', -3, 94, 546, 988, 135, 86, 5800)
    release.add('low_hammering', -2, 70, 631, 881, 83, 55, 1050)
    yield release


def blades():
    for i, (blade, ratchet) in enumerate((('blade_scrape_03', 370), ('blade_scrape_04', 1107))):
        draw = Cue(variant('tide_draw', i), 790)
        draw.add('leather', -2, 0, 34, 272, 90, 86, 5100, 4, 89)
        draw.add('ratchet1', -9, 29, ratchet, ratchet + 229, 34, 220, 6400, 4, 95)
        draw.add(blade, -3, 21, 68, 745, 59, 135, 6400, 14, 253)
        draw.add('dull_hammering', 0, 277, 1525, 1838, 80, 55, 940)
        yield draw

    # Align the crest of each sweep to the edge contact three ticks later.
    for i, (wind, swish, start) in enumerate(((1320, 'swish_1', 246), (2380, 'swish_3', 342), (3400, 'swish_6', 463))):
        swing = Cue(variant('tide_swing', i), 466, -14)
        swing.add('whoosh', -2, 0, wind - 135, wind + 263, 97 + 3 * i, 58, 3800, 91, 176)
        swing.add(swish, -4, 70, 4, 124, 61 + 4 * i, 57, 1450, 18, 50)
        swing.add('steel_scrape_03', -14, 43, start, start + 186, 48, 480, 6000, 74, 220)
        yield swing

    for i, (wave, rise, impact, hit_at, clang, blow) in enumerate((
            ('wave_02', 474, 'impact_1', 202, 'clash_07', 228),
            ('wave_03', 930, 'impact_7', 259, 'clash_18', 645),
            ('wave_04', 656, 'impact_3', 331, 'clash_42', 1090))):
        wave_hit = Cue(variant('tide_impact', i), 977, -13.5)
        wave_hit.add(wave, (-7, -10, -8)[i], 8, rise, rise + 920, 102, 142, 7780, 18, 416)
        wave_hit.add(impact, -1, 0, hit_at, hit_at + 255, 72 + 4 * i, 80, 5000, 2, 79)
        wave_hit.add('dull_hammering', 0, 0, blow, blow + 316, 77, 51, 830)
        wave_hit.add(clang, -6, 0, (61, 16, 48)[i], 479, 36, 360, 6800, 2, 550)
        yield wave_hit

    for i, blade in enumerate(('blade_scrape_02', 'blade_scrape_01')):
        draw = Cue(variant('rapier_draw', i), 682, -15)
        draw.add('seax_unsheathe_03', -2, 0, 72, 295, 104, 82, 4100)
        draw.add(blade, -2, 0, (35, 142)[i], 1143, 124 + 12 * i, 225, 9790, 12, 290)
        yield draw

    for i, (wind, hiss, swish) in enumerate(((260, 244, 'swish_9'), (4500, 473, 'swish_4'), (1320, 715, 'swish_8'))):
        thrust = Cue(variant('rapier_thrust', i), 270, -15)
        thrust.add('whoosh', 0, 0, wind - 155, wind + 223, 165, 155, 5800, 66, 103)
        thrust.add('steel_scrape_01', -9, 4, hiss, hiss + 211, 83, 380, 8700, 48, 140)
        thrust.add(swish, -5, 40, 6, 119, 124, 175, 2100)
        yield thrust

    # A normal thrust ends in a short muted catch. The mark lets the steel ring.
    for marked in (False, True):
        for i, (impact, hit_at, edge, start) in enumerate((
                ('impact_9', 444, 'clash_07', 57), ('impact_10', 202, 'clash_18', 25), ('impact_2', 127, 'clash_42', 49))):
            name = 'rapier_mark' if marked else 'rapier_strike'
            stab = Cue(variant(name, i), 627 if marked else 308, -15)
            stab.add(impact, 0, 0, hit_at, hit_at + 249, 106, 80, 5100, 2, 56)
            end = 480 if marked else start + 101
            stab.add(edge, -7, 0, start, end, 52 + i * 3, 580, 7450, 2, 212 if marked else 111)
            if marked:
                stab.add('steel_hit_01', -5, 8, 75, 701, 93 + 4 * i, 705, 8600, 3, 356)
            yield stab


def lantern():
    for i, (ring, vial) in enumerate((('belt_buckle_03', 'vials_01'), ('belt_buckle_04', 'vials_02'))):
        handle = Cue(variant('lantern_chain', i), 521, -16)
        handle.add(ring, -2, 0, (38, 5)[i], (282, 271)[i], 44, 105, 8000, 3, 117)
        handle.add(vial, -1, 76, (214, 41)[i], (458, 302)[i], 69, 115, 8120, 4, 94)
        handle.add('jingle4', -12, 77, 176, 437, 47, 350, 6780, 3, 226)
        handle.add('vial_glass_small_drop_01', -8, 0, 25, 132, 82, 80, 1760)
        yield handle

    # A soft swell of air followed by the high and low partials of the brass ring.
    for i, (wind, bell, start, chink) in enumerate((
            (1320, 'ping', 180, 'vials_04'), (2380, 'ping2', 284, 'vials_05'), (3400, 'ping', 188, 'vials_03'))):
        glow = Cue(variant('lantern_reveal', i), 1100, -19)
        glow.add('whoosh', -10, 0, wind - 124, wind + 307, 66, 408, 3950, 138, 354)
        glow.add(bell, -13, 174, start, start + 286, 30, 422, 4650, 81, 712)
        glow.add('steel_hit_01', -12, 48, 82, 612, 79, 804, 4570, 30, 530)
        glow.add(chink, 0, 0, (15, 24, 238)[i], (271, 262, 452)[i], 56, 298, 5850, 4, 115)
        yield glow


def revolver():
    draw = Cue('watchlight_draw', 390)
    draw.add('leather', -6, 0, 22, 274, 112, 112, 4400, 9, 64)
    draw.add('seax_unsheathe_01', 0, 49, 37, 320, 95, 70, 7700)
    draw.add('singlewind1', -10, 150, 4, 125, 83, 450, 8200)
    yield draw

    # Free the crane, roll it out and let the heavy frame stop against the yoke.
    opening = Cue('watchlight_open', 332)
    opening.add('lock_unlock_05', 0, 0, 14, 367, 115, 140, 9200)
    opening.add('lightclunk2', -3, 36, 23, 270, 85, 90, 5200)
    opening.add('clipload2', -8, 9, 42, 178, 72, 500, 10000)
    yield opening

    eject = Cue('watchlight_eject', 526)
    eject.add('singlebullet1', 0, 0, 40, 219, 112, 125, 9600)
    eject.add('mechanical2', -3, 0, 23, 190, 87, 68, 5000)
    eject.add('nails', -2, 56, 2890, 3190, 81, 325, 8000, 10, 96)
    eject.add('metal_drop', -10, 43, 167, 299, 39, 500, 8500, 2, 122)
    eject.add('metal_drop_3', -15, 163, 275, 418, 47, 575, 8400, 4, 107)
    eject.add('jingle4', -9, 211, 181, 540, 59, 700, 8600, 6, 131)
    yield eject

    # Topping up after a single shot gets one empty casing instead of a spill.
    single = Cue('watchlight_eject_one', 404, -16)
    single.add('singlebullet1', 0, 0, 40, 219, 112, 125, 9600)
    single.add('mechanical2', -4, 0, 23, 190, 87, 68, 5000)
    single.add('metal_drop', -10, 86, 167, 299, 44, 420, 7420, 3, 164)
    yield single

    seat = Cue('watchlight_seat', 366)
    seat.add('nails', -8, 0, 1622, 1826, 123, 270, 8200, 7, 36)
    seat.add('clipload2', -2, 19, 39, 191, 89, 180, 10000)
    seat.add('clipload1', 0, 68, 25, 250, 82, 90, 9000)
    yield seat

    lock = Cue('watchlight_close', 333)
    lock.add('lock_turn_01', 0, 0, 412, 732, 116, 90, 8500)
    lock.add('mechanical1', -2, 1, 289, 540, 94, 180, 10700)
    lock.add('lightclunk2', -2, 4, 58, 249, 69, 75, 3200)
    yield lock

    focus = Cue('watchlight_focus', 225, -15.5)
    focus.add('lock_unlock_01', 0, 0, 111, 410, 139, 130, 11500)
    focus.add('singlebullet1', -8, 6, 72, 224, 89, 580, 10100)
    yield focus

    for i, (index, start, slow, layer, second) in enumerate((
            ('sw642_a', 665, 86, 'model1917_b', 1302),
            ('model1917_a', 5987, 90, 'sw642_b', 797),
            ('sw642_a', 5491, 89, 'model1917_b', 6732))):
        fire = Cue(variant('watchlight_fire', i), 935, -10.5)
        fire.add(index, 0, 0, start, start + 800, slow, 65, 10800, 3, 440)
        fire.add(layer, -1, 4, second, second + 391, 73, 44, 720, 4, 245)
        fire.add('clipload1', -11, 75, 68, 200, 105, 520, 8500)
        fire.add('singlebullet1', -12, 105, 102, 230, 103, 500, 9100)
        yield fire

    for i, (shard, speed) in enumerate((('clink1', 82), ('clink3', 66), ('clink2', 56))):
        hit = Cue(variant('watchlight_impact', i), 410, -15)
        hit.add('glass_breaking', -5, 0, 0, 360, 117 + 5 * i, 180, 6300, .6, 176)
        hit.add(shard, -6, 5, (120, 243, 350)[i], (389, 585, 651)[i], speed, 340, 7400, 3, 128)
        start = (264, 264, 155)[i]
        hit.add(('impact_6', 'impact_7', 'impact_8')[i], 0, 0, start, start + 247, 81 + i * 4, 85, 3600)
        yield hit


def credits(script):
    by_pack = defaultdict(set)
    for cue in script:
        for take in cue.takes:
            by_pack[PACKS['takes'][take]['library']].add(cue.event)
    lines = [
        'Create Originium Industry | Field equipment sound credits', '',
        'The equipment effects were edited, layered, filtered and mixed in mono.',
        'Sources are CC0 1.0 Universal except where marked Public domain.',
        'https://creativecommons.org/publicdomain/zero/1.0/', '',
        'For source paths, SHA-256 digests and the mix for each variation, see',
        'scripts/foley_sources.json and scripts/equipment_sounds.py in the source tree.', '',
    ]
    for name, pack in PACKS['libraries'].items():
        lines.extend([pack['title'], pack['author'] + ' (' + pack['license'] + ')', pack['url'],
                      'Used in ' + ', '.join(sorted(by_pack[name])), ''])
    return '\n'.join(lines)


def check(cue, ogg, expected=None):
    if (ogg[:4] != b'OggS' or ogg[28:35] != b'\x01vorbis' or ogg[39] != 1
            or int.from_bytes(ogg[40:44], 'little') != RATE):
        raise ValueError(f'{cue.name} needs mono {RATE} Hz Vorbis')
    samples = decode(['-i', '-'], ogg)
    rms = np.sqrt(np.mean(samples ** 2))
    level = 20 * np.log10(loudest_window(samples))
    if (abs(len(samples) - len(cue.wave)) > 1024 or not .021 < rms < .21
            or not .20 < peak(samples) < .98 or abs(level - cue.level) > 3.0):
        raise ValueError(f'{cue.name} duration or levels: {len(samples)} samples, {rms} RMS, '
                         f'{peak(samples)} peak, {level} dBFS in loudest 40 ms')
    if peak(samples[:80 * MS]) < .015 or peak(samples[-3 * MS:]) > .05:
        raise ValueError(f'Check onset or release of {cue.name}')
    if expected is not None:
        n = min(len(samples), len(expected))
        if not np.corrcoef(samples[:n], expected[:n])[0, 1] > .94:
            raise ValueError(f'{cue.name} differs from its mix')
    return sha256(samples.tobytes()).hexdigest()


def run(verify):
    script = [*tools(), *blades(), *lantern(), *revolver()]
    by_event = defaultdict(list)
    files = {}
    seen = set()
    for cue in script:
        file = ASSETS / 'sounds' / (cue.name + '.ogg')
        by_event[cue.event].append(NAMESPACE + ':' + cue.name)
        pcm = cue.master() if RECORDINGS else None
        if verify:
            ogg = file.read_bytes()
        else:
            ogg = subprocess.check_output([*FFMPEG, '-f', 'f32le', '-ar', str(RATE), '-ac', '1', '-i', '-',
                                           '-c:a', 'libvorbis', '-q:a', '6', '-fflags', '+bitexact',
                                           '-f', 'ogg', '-'], input=pcm.tobytes())
        digest = check(cue, ogg, pcm)
        if digest in seen:
            raise ValueError(f'Duplicate audio for {cue.name}')
        seen.add(digest)
        files[file] = ogg

    takes = set().union(*(cue.takes for cue in script))
    if takes != PACKS['takes'].keys():
        raise ValueError('Unaccounted recordings ' + str(takes ^ PACKS['takes'].keys()))
    events = ASSETS / 'sounds.json'
    sounds = json.loads(events.read_text(encoding='utf8'))
    for event, files_for_event in by_event.items():
        sounds[event] = dict(subtitle=f'subtitles.{NAMESPACE}.{event}', sounds=files_for_event)
    files[events] = (json.dumps(sounds, indent=2) + '\n').encode()
    files[CREDITS] = credits(script).encode()
    # Only update resources after all takes have decoded and passed validation.
    for path, data in files.items():
        if verify:
            if path.read_bytes() != data:
                raise ValueError(f'Out of date: {path}')
        else:
            path.write_bytes(data)
    print(f'Checked {len(script)} effects for {len(by_event)} events from {len(takes)} sources.')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true', help='verify the checked-in effects without writing')
    parser.add_argument('--recordings', type=Path, help='folder of unpacked original recordings')
    args = parser.parse_args()
    if args.recordings:
        locate(args.recordings)
    elif not args.check:
        parser.error('Use --recordings DIRECTORY to remix or --check to validate offline')
    run(args.check)
