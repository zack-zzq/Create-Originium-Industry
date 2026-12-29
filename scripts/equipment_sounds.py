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
    # Overlap the steady spindle bed. Each 10/6-tick revolution contains two cam strikes.
    for fast in (False, True):
        for i, (air, motor, knocks, heads) in enumerate((
                (0, 1435, (228, 645), (624, 1040)),
                (3050, 2030, (1520, 1938), (2634, 3056)),
                (6062, 2860, (2766, 3190), (3854, 2219)))):
            drill = Cue(variant('drill_overdrive' if fast else 'drill_work', i), 385 if fast else 591, -15)
            drill.add('pneumatic', -12, 0, air, air + 503, 127 if fast else 83, 150, 5100, 17, 95)
            drill.add('drill_long', -5, 0, motor, motor + 501, 92 if fast else 67, 110, 4600, 35, 71)
            for j, (strike, knock) in enumerate(zip(knocks, heads)):
                at = 3 + j * (150 if fast else 250)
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


def relics():
    # The steel anchor releases from its case, opens two jaws, then hits water.
    draw = Cue('anchor_draw', 753)
    draw.add('leather', -7, 0, 39, 257, 65, 110, 3900)
    draw.add('lock_insert_02', -3, 44, 223, 533, 81, 106, 6600)
    draw.add('ratchet1', -7, 89, 1107, 1272, 45, 485, 7500, 2, 132)
    draw.add('dull_hammering', 0, 283, 645, 911, 64, 57, 940, 2, 106)
    yield draw

    latch = Cue('anchor_latch', 551, -15)
    latch.add('lock_turn_03', -2, 0, 283, 565, 103, 181, 8340)
    latch.add('lightclunk2', 0, 87, 23, 267, 74, 93, 3400)
    latch.add('dull_ping', -13, 117, 218, 393, 49, 332, 6580, 2, 184)
    yield latch

    for i, (wind, start, water) in enumerate(((2380, 376, 474), (1320, 1030, 930), (3400, 944, 656))):
        wave = ('wave_02', 'wave_03', 'wave_04')[i]
        swing = Cue(variant('anchor_swing', i), 654, -14)
        swing.add('whoosh', 0, 0, wind - 175, wind + 283, 77 + i * 4, 50, 3500, 91, 271)
        swing.add(wave, -10, 91, water, water + 724, 138, 223, 5940, 45, 211)
        swing.add('ratchet1', -11, 25, start, start + 198, 59 + i * 5, 295, 8700, 3, 118)
        yield swing

        haul = Cue(variant('anchor_haul', i), 707, -14)
        haul.add('dull_hammering', 0, 0, 645, 881, 89 + i * 5, 64, 1780)
        haul.add('multiwind1', -4, 8, 64, 399, 84 + i * 3, 186, 9050, 3, 100)
        haul.add('ratchet1', -10, 35, start, start + 236, 53 + 4 * i, 240, 5950, 4, 153)
        haul.add(wave, -7, 56, water, water + 674, 106, 186, 7180, 28, 308)
        haul.add('metal_drop', -5, 276, 167, 299, 57 + i * 4, 127, 5530, 2, 147)
        yield haul

    plunge = Cue('anchor_plunge', 1316, -12)
    plunge.add('impact_3', -1, 0, 331, 586, 52, 57, 5200, 2, 176)
    plunge.add('low_hammering', 0, 5, 631, 881, 56, 46, 780, 2, 217)
    plunge.add('clash_07', -6, 2, 61, 479, 39, 180, 5510, 4, 547)
    plunge.add('wave_02', -5, 24, 474, 1394, 72, 105, 7410, 37, 461)
    plunge.add('wave_04', -9, 186, 656, 1576, 93, 255, 6960, 106, 402)
    yield plunge

    sweep = Cue('anchor_sweep', 1107, -13.5)
    sweep.add('whoosh', 0, 0, 2340, 2690, 72, 48, 4590, 16, 176)
    sweep.add('wave_03', -4, 9, 930, 1850, 91, 135, 6800, 12, 540)
    sweep.add('blade_scrape_03', -12, 21, 68, 745, 76, 217, 5880, 48, 472)
    sweep.add('whoosh', -4, 188, 3199, 3660, 85, 98, 6320, 100, 242)
    yield sweep

    # A shutter hinge and small glass lenses. Separate the release from the after-ring.
    draw = Cue('prism_draw', 531, -16)
    draw.add('leather', -3, 0, 34, 272, 113, 94, 5490)
    draw.add('vials_02', -4, 39, 41, 302, 78, 262, 8260, 2, 142)
    draw.add('lock_unlock_05', 0, 21, 14, 367, 88, 155, 6720, 2, 97)
    yield draw

    latch = Cue('prism_latch', 762, -16.5)
    latch.add('singlewind2', -4, 0, 9, 143, 81, 116, 7570)
    latch.add('vials_01', -3, 19, 214, 458, 85, 361, 7800, 2, 76)
    latch.add('ping2', -10, 99, 284, 570, 44, 410, 5240, 5, 400)
    latch.add('lock_turn_03', -1, 23, 283, 669, 151, 119, 7800)
    yield latch

    for i, (wind, bell, start, chink) in enumerate((
            (1320, 'ping', 180, 'vials_04'), (2380, 'ping2', 284, 'vials_05'), (3400, 'ping', 188, 'vials_03'))):
        swing = Cue(variant('prism_swing', i), 365, -16)
        swing.add('whoosh', 0, 0, wind - 116, wind + 244, 142 + i * 5, 123, 5800, 46, 131)
        swing.add('jingle4', -11, 17, 176, 418, 71 + i * 4, 458, 6800, 20, 140)
        swing.add(('swish_3', 'swish_1', 'swish_6')[i], -6, 18, 4, 124, 103, 86, 4100, 6, 66)
        yield swing

        ray = Cue(variant('prism_ray', i), 722, -16)
        ray.add('whoosh', -2, 0, wind - 66, wind + 216, 124, 89, 6610, 6, 125)
        ray.add(chink, 0, 0, (15, 24, 238)[i], (271, 262, 452)[i], 85 + i * 4, 118, 7490, 3, 115)
        ray.add(bell, -10, 24, start, start + 286, 49 + i * 2, 452, 5100, 8, 400)
        ray.add('dull_hammering', -6, 2, 645, 881, 146, 86, 1280, 4, 48)
        yield ray

    beam = Cue('prism_beam', 1154, -14)
    beam.add('impact_7', -3, 0, 259, 514, 67, 79, 4060, 2, 155)
    beam.add('steel_hit_01', -8, 4, 75, 701, 66, 507, 6800, 2, 491)
    beam.add('whoosh', 0, 0, 1270, 1627, 64, 71, 5400, 9, 333)
    beam.add('ping', -8, 78, 180, 466, 32, 310, 5020, 24, 675)
    beam.add('glass_breaking', -14, 44, 0, 360, 49, 370, 6480, 53, 337)
    yield beam

    ward = Cue('prism_vigil', 1402, -16)
    ward.add('low_hammering', 0, 0, 631, 881, 59, 70, 1330, 3, 280)
    ward.add('vials_01', -5, 0, 214, 458, 51, 208, 5230, 3, 283)
    ward.add('whoosh', -5, 0, 3182, 3681, 47, 121, 5100, 202, 624)
    ward.add('steel_hit_01', -7, 13, 75, 701, 48, 346, 5640, 12, 861)
    ward.add('ping2', -10, 146, 284, 570, 25, 215, 4010, 132, 792)
    yield ward


def assembly(name, take, speed, wind, second, lock, wet=False):
    """Keep the take's colour through draw, melee and the tactile charge click."""
    source, start, end = take
    draw = Cue(name + '_draw', 582, -16)
    draw.add('leather', -3, 0, 34, 268, speed, 105, 4600)
    draw.add(source, 0, 28, start, end, speed + 4, 140, 8200, 4, 166)
    draw.add('lightclunk2', -4, 167, 23, 267, speed - 8, 72, 3200)
    yield draw

    swing = Cue(name + '_swing', 475, -15)
    swing.add('whoosh', 0, 0, wind - 150, wind + 230, speed, 52, 4350, 78, 145)
    swing.add(second, -6, 48, 9, 119, speed - 15, 85, 2080, 14, 60)
    if wet:
        swing.add('wave_02', -9, 68, 474, 1014, 127, 160, 5550, 27, 242)
    else:
        swing.add(source, -14, 18, start, end, speed - 7, 413, 7100, 58, 248)
    yield swing

    latch = Cue(name + '_latch', 496, -16)
    latch.add(lock, -2, 0, 9, 143, speed, 125, 7000)
    latch.add(source, -7, 13, start, end, speed + 20, 355, 6400, 9, 190)
    latch.add('lock_turn_03', 0, 9, 283, 565, speed + 24, 120, 6140, 2, 84)
    yield latch


def deep_arms():
    # Barbed steel, wet line and a clockwork winch.
    yield from assembly('marlin', ('multiwind1', 64, 399), 101, 2380, 'swish_3', 'singlewind1')
    hook = Cue('marlin_silk_hook', 620)
    hook.add('singlewind2', -3, 1, 9, 143, 75)
    hook.add('whoosh', -3, 0, 3280, 3620, 128, 85, 5260, 27, 110)
    hook.add('ratchet1', -2, 41, 376, 687, 74, 254, 6650, 4, 142)
    hook.add('metal_drop', -1, 278, 167, 299, 78, 116, 6200)
    hook.add('dull_hammering', 0, 284, 645, 881, 76, 59, 1370)
    yield hook
    thrust = Cue('marlin_breakwater', 914, -13.5)
    thrust.add('impact_3', 0, 0, 331, 586, 87, 63, 3800)
    thrust.add('swish_4', -4, 8, 9, 119, 70, 70, 2400)
    thrust.add('whoosh', -1, 14, 1270, 1543, 76, 58, 5570, 35, 153)
    thrust.add('wave_04', -4, 54, 656, 1576, 115, 160, 6350, 45, 428)
    thrust.add('steel_scrape_03', -9, 52, 342, 658, 74, 280, 6100, 40, 240)
    yield thrust
    surge = Cue('marlin_abyssal_eye', 1616)
    surge.add('dull_hammering', 0, 0, 1525, 1838, 56, 54, 900)
    surge.add('wave_02', -3, 0, 474, 1394, 65, 85, 6600, 54, 616)
    surge.add('wave_03', -6, 403, 930, 1850, 84, 160, 4660, 88, 471)
    surge.add('multiwind1', -8, 27, 64, 399, 44, 225, 5120, 1, 311)
    surge.add('whoosh', -4, 641, 3182, 3681, 57, 52, 3290, 123, 415)
    yield surge

    # A resonant jaw, with air rushing across three different steel ribs.
    yield from assembly('threnody', ('steel_hit_01', 75, 701), 76, 3400, 'swish_1', 'singlewind3', True)
    hum = Cue('threnody_hum', 1081, -16)
    hum.add('lightclunk2', -3, 0, 23, 267, 59, 79, 1740)
    hum.add('steel_hit_01', -2, 7, 75, 701, 55, 215, 4200, 25, 608)
    hum.add('ping', -9, 26, 180, 466, 34, 170, 3900, 18, 579)
    hum.add('wave_02', -8, 0, 474, 1394, 89, 87, 6200, 52, 626)
    yield hum
    refrain = Cue('threnody_refrain', 1827, -16)
    refrain.add('wave_04', -3, 0, 656, 1576, 55, 115, 5160, 79, 673)
    refrain.add('dull_ping', -2, 0, 218, 393, 27, 142, 4980, 17, 361)
    refrain.add('steel_hit_01', 0, 2, 75, 701, 35, 193, 4540, 10, 887)
    refrain.add('whoosh', -4, 351, 3182, 3681, 43, 96, 3100, 256, 671)
    refrain.add('ping2', -9, 796, 284, 570, 22, 168, 3600, 75, 761)
    yield refrain
    song = Cue('threnody_swan_song', 1764, -15)
    song.add('clash_07', -5, 0, 61, 479, 34, 123, 4570, 12, 643)
    song.add('low_hammering', 0, 0, 631, 881, 52, 46, 680)
    song.add('steel_hit_01', -4, 12, 75, 701, 43, 204, 4820, 34, 705)
    song.add('ping', -8, 98, 180, 466, 23, 239, 3900, 41, 895)
    song.add('wave_03', -4, 153, 930, 1850, 58, 74, 5680, 181, 810)
    yield song

    yield from assembly('palimpsest', ('vials_02', 41, 302), 118, 1320, 'swish_6', 'singlewind2', True)
    dab = Cue('palimpsest_ink_dab', 516, -16)
    dab.add('swish_3', -2, 0, 4, 124, 117, 95, 3310)
    dab.add('wave_03', -1, 0, 930, 1580, 151, 160, 7550, 12, 283)
    dab.add('dull_ping', -9, 12, 218, 393, 83, 204, 5580)
    yield dab
    ink = Cue('palimpsest_kraken', 1352)
    ink.add('impact_3', -1, 0, 331, 586, 64, 61, 2800)
    ink.add('wave_04', -2, 24, 656, 1576, 74, 120, 7390, 24, 603)
    ink.add('whoosh', -3, 135, 1270, 1627, 60, 67, 4140, 103, 253)
    ink.add('swish_6', -3, 693, 4, 124, 41, 71, 3300)
    ink.add('wave_02', -5, 677, 474, 1118, 115, 149, 6810, 8, 306)
    yield ink
    veil = Cue('palimpsest_vanish', 985, -16)
    veil.add('whoosh', -2, 0, 2300, 2741, 114, 77, 5630, 27, 225)
    veil.add('wave_02', 0, 0, 474, 1394, 98, 130, 4000, 5, 530)
    veil.add('whoosh', -4, 182, 3182, 3681, 64, 64, 3120, 106, 532)
    yield veil

    yield from assembly('astrolabe', ('vials_01', 214, 458), 107, 4500, 'swish_9', 'singlewind1', True)
    mist = Cue('astrolabe_mist', 714, -16)
    mist.add('lock_turn_03', -3, 0, 283, 565, 152, 130, 6820)
    mist.add('wave_02', 0, 14, 474, 1394, 139, 366, 8350, 8, 311)
    mist.add('whoosh', -4, 18, 3255, 3660, 84, 266, 6800, 8, 285)
    yield mist
    lift = Cue('astrolabe_airlock', 979, -16)
    lift.add('wave_04', 0, 0, 656, 1576, 106, 166, 6590, 9, 358)
    lift.add('vials_02', -4, 12, 41, 302, 77, 287, 5400)
    lift.add('vials_01', -8, 247, 214, 458, 95, 320, 6230)
    lift.add('ping2', -13, 341, 284, 570, 56, 253, 5620, 17, 382)
    yield lift
    pop = Cue('astrolabe_refraction', 912)
    pop.add('glass_breaking', -4, 12, 0, 360, 104, 338, 7930)
    pop.add('impact_3', -2, 0, 331, 586, 98, 77, 1600)
    pop.add('wave_03', -1, 13, 930, 1850, 107, 147, 6750, 11, 427)
    pop.add('vials_01', -9, 78, 214, 458, 70, 199, 5250, 22, 225)
    yield pop

    yield from assembly('lucent', ('blade_scrape_01', 142, 740), 123, 3400, 'swish_8', 'singlewind3')
    glint = Cue('lucent_glint', 555, -15)
    glint.add('swish_8', -3, 0, 6, 119, 95, 65, 3200)
    glint.add('steel_scrape_01', -5, 7, 244, 455, 88, 270, 7650)
    glint.add('whoosh', 0, 0, 1250, 1581, 94, 77, 5130, 17, 194)
    glint.add('vials_02', -10, 14, 41, 302, 105, 278, 6810)
    yield glint
    cross = Cue('lucent_starfall', 1164)
    for i, pitch in enumerate((117, 84)):
        at = i * 600
        cross.add('whoosh', -1, at, 3280, 3681, pitch, 61, 4420, 28, 204)
        cross.add('swish_3', 0, at + 9, 4, 124, pitch - 18, 65, 2800)
        cross.add('steel_hit_01', -6, at + 21, 75, 701, pitch, 345, 6300, 2, 296)
    yield cross
    parry = Cue('lucent_riposte', 881, -16)
    parry.add('clash_07', -4, 0, 61, 479, 76, 152, 6800, 8, 345)
    parry.add('lightclunk2', -3, 0, 23, 267, 92, 67, 3180)
    parry.add('steel_hit_01', -4, 5, 75, 701, 82, 301, 7500, 8, 525)
    yield parry


# Reuse source cuts, never a rendered cue. A layer is (take, dB, time, playback %).
# Filter bands keep close gear teeth and long bell tails out of each other's way.
CUTS = {
    'report': ('model1917_a', 5987, 6787, 56, 9450),
    'body': ('model1917_b', 1302, 1850, 46, 1150),
    'crack': ('sw642_a', 665, 1235, 193, 7820),
    'lever': ('clipload2', 42, 178, 255, 8800),
    'case': ('singlebullet1', 40, 219, 254, 8280),
    'release': ('mechanical2', 23, 190, 88, 5200),
    'tang': ('clash_42', 49, 479, 225, 6240),
    'clash': ('clash_07', 61, 479, 176, 6620),
    'snap': ('impact_7', 264, 511, 73, 4390),
    'heel': ('low_hammering', 631, 881, 54, 1210),
    'knock': ('dull_hammering', 645, 881, 70, 1370),
    'draw': ('seax_unsheathe_03', 72, 295, 86, 4360),
    'shiver': ('blade_scrape_02', 35, 853, 290, 7460),
    'blade': ('steel_scrape_01', 244, 518, 294, 6740),
    'whip': ('swish_8', 6, 119, 82, 3350),
    'wing': ('swish_1', 4, 124, 65, 3750),
    'wind': ('whoosh', 1270, 1637, 64, 5580),
    'rush': ('whoosh', 2302, 2703, 77, 4900),
    'gust': ('whoosh', 3265, 3681, 80, 5380),
    'valve': ('pneumatic', 3050, 3553, 215, 5340),
    'flask': ('vials_01', 214, 458, 220, 6890),
    'glass': ('vials_02', 41, 302, 236, 7720),
    'shard': ('glass_breaking', 0, 360, 347, 7120),
    'mercury': ('clink1', 120, 389, 170, 6250),
    'chime': ('ping', 180, 466, 247, 5100),
    'bead': ('vial_glass_small_drop_01', 25, 132, 94, 2570),
    'bell': ('ping2', 284, 570, 221, 5340),
    'gong': ('steel_hit_01', 75, 701, 208, 5180),
    'chain': ('jingle4', 176, 540, 290, 6680),
    'spring': ('singlewind2', 9, 143, 130, 6120),
    'rack': ('ratchet1', 1107, 1272, 240, 6610),
    'roll': ('multiwind1', 64, 399, 212, 5250),
    'bolt': ('lock_unlock_05', 14, 367, 110, 6140),
    'switch': ('lock_turn_03', 283, 565, 130, 6940),
    'tap': ('lightclunk2', 23, 267, 87, 2120),
    'hide': ('leather', 34, 272, 90, 3900),
    'surf': ('wave_02', 474, 1394, 110, 6620),
    'wash': ('wave_03', 930, 1850, 92, 6270),
    'rain': ('wave_04', 656, 1576, 190, 6810),
}


def layer_cue(name, duration, layers, gain=-15):
    cue = Cue(name, duration, gain)
    for part, volume, at, rate in layers:
        take, start, end, hp, lp = CUTS[part]
        fade = min(round((end - start) * 61 / rate), round((duration - at) * .65))
        attack = 12 if part in {'wind', 'rush', 'rain', 'wash', 'surf', 'gust'} else 2
        cue.add(take, volume, at, start, end, rate, hp, lp, attack, fade)
    return cue


def coast_arms():
    yield from assembly('destreza', ('blade_scrape_02', 35, 740), 105, 1320, 'swish_4', 'singlewind1')
    yield layer_cue('destreza_gilded_thorn', 595, [
        ('snap', -2, 0, 123), ('spring', -4, 11, 107), ('blade', -4, 21, 105),
        ('valve', -7, 66, 124), ('bead', -3, 155, 88)])
    yield layer_cue('destreza_golden_rule', 1007, [
        ('whip', -2, 0, 61), ('rush', 0, 0, 78), ('tang', -5, 9, 57),
        ('shiver', -9, 38, 95), ('blade', -7, 194, 67), ('valve', -10, 302, 91)], -14)
    yield layer_cue('destreza_briar_crown', 794, [
        ('rack', -4, 0, 71), ('tap', 0, 4, 82), ('flask', -6, 32, 77),
        ('roll', -6, 53, 68), ('clash', -4, 115, 76)])

    yield from assembly('lodestar', ('clink1', 120, 389), 112, 4500, 'swish_3', 'singlewind3')
    yield layer_cue('lodestar_quick_silver', 713, [
        ('wing', 0, 0, 82), ('mercury', -2, 2, 94), ('bead', -2, 63, 117),
        ('glass', -5, 147, 93), ('flask', -8, 255, 75), ('chime', -12, 112, 52)])
    yield layer_cue('lodestar_ephemeris', 1370, [
        ('roll', -2, 0, 72), ('wind', -1, 0, 74), ('mercury', -6, 12, 62),
        ('gong', -5, 97, 48), ('bell', -9, 176, 33), ('chain', -12, 372, 45)], -16)
    yield layer_cue('lodestar_white_blade', 872, [
        ('bolt', -4, 0, 145), ('draw', -1, 5, 126), ('whip', -2, 15, 80),
        ('gust', 0, 23, 104), ('shiver', -5, 54, 105), ('chime', -9, 78, 42)])

    yield from assembly('petrel', ('seax_unsheathe_03', 72, 295), 127, 2380, 'swish_6', 'singlewind2')
    yield layer_cue('petrel_plume', 535, [
        ('wing', -1, 0, 119), ('gust', 0, 9, 134), ('blade', -8, 19, 163),
        ('wing', -5, 99, 92), ('bell', -13, 69, 65)])
    yield layer_cue('petrel_tailwind', 751, [
        ('spring', -4, 0, 96), ('draw', -2, 1, 117), ('rush', 0, 5, 114),
        ('blade', -3, 25, 91), ('tang', -7, 44, 79), ('gust', -5, 89, 102)])
    yield layer_cue('petrel_leeward', 1378, [
        ('bolt', -4, 0, 98), ('rush', -1, 0, 74), ('wing', -3, 63, 91),
        ('gust', -3, 207, 65), ('wind', -4, 465, 53), ('chain', -12, 15, 76)], -16)

    yield from assembly('undertide', ('clash_07', 61, 479), 72, 1320, 'swish_3', 'singlewind1', True)
    yield layer_cue('undertide_reap', 835, [
        ('whip', -2, 0, 57), ('gust', 0, 0, 73), ('clash', -7, 8, 53),
        ('blade', -11, 28, 59), ('rain', -5, 39, 120)], -14)
    yield layer_cue('undertide_second_tide', 1258, [
        ('heel', 0, 0, 61), ('wing', -3, 8, 45), ('wind', -2, 11, 65), ('tang', -6, 22, 44),
        ('surf', -4, 64, 77), ('chime', -10, 111, 32)], -14)
    yield layer_cue('undertide_backflow', 1580, [
        ('roll', -6, 0, 51), ('rush', 0, 2, 76), ('wash', -4, 16, 86),
        ('heel', -1, 650, 71), ('gust', -1, 645, 59), ('clash', -6, 658, 54), ('rain', -7, 664, 104)], -14)

    yield from assembly('eventide', ('vials_02', 41, 302), 91, 3400, 'swish_4', 'singlewind3')
    yield layer_cue('eventide_stasis', 808, [
        ('glass', -3, 0, 83), ('tap', -1, 3, 119), ('shard', -7, 9, 74), ('chime', -8, 23, 43)])
    yield layer_cue('eventide_hourglass', 1582, [
        ('rack', -4, 0, 63), ('flask', 0, 4, 75), ('valve', -11, 48, 49),
        ('bell', -9, 17, 31), ('shard', -3, 1200, 128), ('knock', -4, 1201, 105)])
    yield layer_cue('eventide_nightfall', 1621, [
        ('heel', 0, 0, 59), ('glass', -4, 12, 68), ('chime', -9, 27, 24),
        ('gong', -6, 38, 36), ('wind', -4, 168, 40), ('shard', -8, 314, 46)])

    yield from assembly('saffron', ('jingle4', 176, 540), 96, 1320, 'swish_9', 'singlewind1')
    yield layer_cue('saffron_incense', 877, [
        ('tap', -1, 0, 73), ('chain', -4, 3, 75), ('flask', -5, 47, 77),
        ('wind', -6, 51, 85), ('chime', -8, 80, 43)], -16)
    yield layer_cue('saffron_benediction', 1522, [
        ('hide', -1, 0, 86), ('chain', -4, 0, 53), ('bell', -6, 24, 31),
        ('gong', -4, 33, 48), ('gust', -7, 119, 60), ('chain', -8, 491, 62)], -16)
    yield layer_cue('saffron_embers', 1090, [
        ('snap', 0, 0, 68), ('valve', -4, 9, 70), ('rush', -3, 42, 87),
        ('chain', -5, 13, 65), ('wind', -4, 174, 60), ('bell', -12, 72, 39)])

    yield from assembly('waypoint', ('ratchet1', 376, 617), 129, 4500, 'swish_8', 'singlewind2')
    yield layer_cue('waypoint_survey', 521, [
        ('switch', -3, 0, 158), ('bead', 0, 2, 126), ('spring', -4, 23, 143), ('bell', -11, 31, 82)])
    yield layer_cue('waypoint_triangulate', 1698, [
        ('bolt', -3, 0, 149), ('roll', -5, 6, 136), ('bell', -10, 4, 66),
        ('snap', -3, 0, 126), ('mercury', -4, 2, 117), ('spring', -5, 646, 135),
        ('snap', -3, 650, 107), ('mercury', -4, 651, 108), ('spring', -5, 1297, 122),
        ('snap', -2, 1300, 96), ('mercury', -4, 1303, 103)])
    yield layer_cue('waypoint_rendezvous', 874, [
        ('switch', -3, 0, 92), ('wind', 0, 0, 82), ('rack', -7, 2, 69),
        ('roll', -5, 114, 87), ('tap', -2, 354, 74), ('chime', -10, 273, 58)])

    yield from assembly('haven', ('lock_unlock_05', 14, 367), 109, 3400, 'swish_6', 'singlewind1', True)
    yield layer_cue('haven_guiding_light', 851, [
        ('flask', -5, 0, 84), ('wind', 0, 0, 104), ('chime', -8, 19, 52), ('rain', -6, 16, 123)], -16)
    yield layer_cue('haven_sunbreak', 1208, [
        ('hide', -2, 0, 81), ('bolt', -4, 19, 87), ('tap', -2, 63, 99), ('gust', -4, 8, 64),
        ('chain', -9, 142, 68), ('gong', -7, 154, 54), ('surf', -7, 109, 93)])
    yield layer_cue('haven_safe_harbour', 1381, [
        ('switch', -4, 0, 125), ('knock', 0, 0, 85), ('hide', -3, 9, 88), ('bell', -9, 22, 36),
        ('wash', -5, 69, 76), ('gong', -9, 151, 47)], -16)

    yield from assembly('lethe', ('leather', 34, 263), 83, 2380, 'swish_1', 'singlewind3', True)
    yield layer_cue('lethe_drizzle', 792, [
        ('wing', -2, 0, 103), ('bead', -3, 28, 77), ('rain', 0, 3, 132), ('glass', -9, 89, 90)], -16)
    yield layer_cue('lethe_slow_rain', 1431, [
        ('hide', -2, 0, 71), ('wind', -5, 0, 67), ('rain', -2, 14, 75),
        ('flask', -10, 51, 59), ('surf', -7, 269, 89)], -16)
    yield layer_cue('lethe_lullaby', 1648, [
        ('hide', -1, 0, 67), ('gust', -4, 12, 51), ('wash', -4, 20, 66),
        ('chime', -10, 29, 28), ('bell', -12, 132, 26), ('rain', -9, 446, 90)], -17)


def ordnance():
    # Each receiver has a characteristic material under the common leather and cassette.
    for name, plate, speed, tooth in [
        ('inkfall', 'tap', 86, 'switch'), ('lionfish', 'mercury', 98, 'roll'),
        ('dartfrog', 'glass', 118, 'spring'), ('fulgur', 'shiver', 92, 'rack')
    ]:
        yield layer_cue(name + '_draw', 469, [
            ('hide', -5, 0, speed), ('draw', 0, 36, speed + 4), (plate, -6, 83, speed),
            (tooth, -11, 171, speed + 18)], -16)
        yield layer_cue(name + '_open', 411, [
            ('bolt', -3, 0, speed + 17), ('release', 0, 32, speed - 6),
            (tooth, -5, 58, speed + 7), (plate, -7, 109, speed - 8)], -16)
        yield layer_cue(name + '_seat', 407, [
            ('lever', -1, 0, speed - 9), (plate, -4, 21, speed + 3),
            ('tap', 0, 45, speed + 2), ('case', -7, 86, speed + 21)], -16)
        yield layer_cue(name + '_latch', 295, [
            (tooth, -4, 0, speed + 24), ('lever', 0, 4, speed + 7),
            (plate, -7, 44, speed + 11), ('case', -11, 83, speed)], -17)

    # A cased strike followed by the softer hiss of ink and a sliding bolt.
    yield layer_cue('inkfall_ink_shot', 778, [
        ('report', 0, 0, 111), ('tap', -2, 7, 63), ('surf', -6, 14, 133),
        ('release', -8, 159, 95), ('case', -13, 251, 88)], -12)
    yield layer_cue('inkfall_opening_shot', 1270, [
        ('report', 0, 0, 84), ('body', -1, 4, 69), ('crack', -6, 5, 128),
        ('wind', -4, 85, 54), ('wash', -7, 184, 96), ('bolt', -10, 498, 79)], -11)
    yield layer_cue('inkfall_deep_blind', 1480, [
        ('crack', -1, 0, 85), ('report', -2, 3, 67), ('body', -1, 10, 52),
        ('valve', -7, 36, 73), ('wash', -6, 70, 67), ('tang', -10, 287, 62),
        ('release', -7, 644, 69)], -11)

    yield layer_cue('lionfish_fin_bolt', 540, [
        ('snap', -2, 0, 123), ('whip', 0, 0, 103), ('spring', -3, 8, 89),
        ('blade', -9, 16, 74), ('chime', -11, 68, 71)])
    yield layer_cue('lionfish_fin_fan', 711, [
        ('snap', -2, 0, 91), ('wing', 0, 8, 75), ('rack', -4, 14, 102),
        ('whip', -2, 52, 103), ('whip', -3, 98, 128), ('gust', -4, 35, 65),
        ('mercury', -7, 67, 88)], -14)
    yield layer_cue('lionfish_nacre', 968, [
        ('whip', 0, 0, 86), ('snap', -2, 3, 90), ('roll', -5, 51, 68),
        ('heel', -2, 101, 91), ('clash', -6, 109, 69), ('gong', -8, 141, 62)], -14)

    yield layer_cue('dartfrog_toxin', 455, [
        ('lever', -1, 0, 123), ('spring', -3, 6, 112), ('whip', 0, 11, 129),
        ('valve', -5, 35, 133), ('bead', -7, 81, 115)])
    yield layer_cue('dartfrog_contagion', 887, [
        ('spring', 0, 0, 89), ('wing', -1, 4, 106), ('glass', -7, 23, 119),
        ('valve', -3, 16, 88), ('flask', -4, 92, 81), ('shard', -9, 188, 114),
        ('rain', -6, 99, 117)])
    yield layer_cue('dartfrog_cobalt_rain', 827, [
        ('lever', 0, 0, 86), ('rack', -3, 5, 98), ('whip', -1, 9, 116),
        ('whip', -3, 50, 96), ('wing', -4, 104, 111), ('glass', -6, 57, 130),
        ('rain', -4, 10, 119), ('case', -10, 207, 80)])

    # A short bright fracture above a band-limited report, followed by the comb ringing down.
    yield layer_cue('fulgur_static_arc', 740, [
        ('crack', -5, 0, 147), ('body', -2, 2, 127), ('shard', 0, 6, 146),
        ('blade', -7, 37, 126), ('bell', -9, 38, 62), ('release', -9, 161, 84)], -13)
    yield layer_cue('fulgur_grounding', 1045, [
        ('body', -2, 0, 85), ('shard', -4, 0, 144), ('tang', -5, 3, 104),
        ('crack', -6, 12, 127), ('shard', -5, 87, 113), ('rack', -7, 136, 75),
        ('chime', -8, 41, 42), ('rush', -5, 88, 58)], -13)
    yield layer_cue('fulgur_faraday', 1414, [
        ('body', -1, 0, 72), ('shard', -3, 2, 112), ('shiver', -7, 8, 95),
        ('gong', -6, 16, 57), ('crack', -6, 12, 120), ('gust', -4, 22, 53),
        ('roll', -12, 195, 51), ('chime', -11, 210, 29)], -12)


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
    script = [*tools(), *blades(), *lantern(), *revolver(), *relics(), *deep_arms(), *coast_arms(), *ordnance()]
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
