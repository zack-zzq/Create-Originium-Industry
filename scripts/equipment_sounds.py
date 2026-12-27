#!/usr/bin/env python3
"""Render the field equipment sound effects. All sources are synthetic and mono."""

import argparse
from pathlib import Path
import subprocess
from zlib import crc32

import numpy as np
from scipy import signal


ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / 'src/main/resources/assets/create_originium_industry/sounds'
RATE = 48_000
TAU = 2 * np.pi


class Cue:
    """Layer resonances, contact noise and air displacement on a timeline in seconds."""

    def __init__(self, name, duration):
        self.name = name
        self.random = np.random.default_rng(crc32(name.encode()))
        self.samples = np.zeros(round(duration * RATE))

    def add(self, start, wave, gain):
        i = round(start * RATE)
        n = min(len(self.samples) - i, len(wave))
        if n > 0:
            self.samples[i:i + n] += gain * wave[:n]

    def ring(self, start, frequency, decay, gain, end=None, rise=.0009):
        t = np.arange(round(decay * 6 * RATE)) / RATE
        # The short pitch drop is largest on springs and the breech return.
        phase = t * frequency
        if end is not None:
            phase = end * t + (frequency - end) * decay * (1 - np.exp(-t / decay))
        env = -np.expm1(-t / rise) * np.exp(-t / decay)
        self.add(start, np.sin(TAU * phase) * env, gain)

    def grain(self, start, band, decay, gain, rise=.0015, teeth=0):
        t = np.arange(round((decay * 6 + rise) * RATE)) / RATE
        sos = signal.butter(2, band, btype='bandpass', output='sos', fs=RATE)
        x = signal.sosfilt(sos, self.random.standard_normal(t.size))
        x /= max(np.std(x), .0001)
        env = np.minimum(t / rise, 1) ** 1.5 * np.exp(-np.maximum(0, t - rise) / decay)
        if teeth:
            env *= .38 + .62 * (.5 + .5 * np.cos(TAU * teeth * t)) ** 4
        self.add(start, x * env, gain)

    def metal(self, start, size, strength, decay=.036):
        # Damped non-harmonic modes of a shell plus the initial contact.
        self.grain(start, (520 * size, min(14500, 5400 * size)), .006, .32 * strength, .0004)
        for hz, level, duration in ((336, .68, .53), (872, .35, .47), (1473, .21, 1),
                                    (2491, .16, .71), (4160, .07, .29)):
            self.ring(start, hz * size, decay * duration, strength * level)

    def catch(self, start, size, strength):
        self.metal(start, size, strength)
        self.metal(start + .021, size * 1.21, .4 * strength)
        self.ring(start, size * 232, .025, .55 * strength, size * 120)

    def air(self, start, peak, tail, level, pitch=1):
        # Front of a moving edge, air behind it, then a lower turbulent wake.
        self.grain(start, (150 * pitch, 820 * pitch), tail, .55 * level, peak)
        self.grain(start + .48 * peak, (810 * pitch, 2910 * pitch), .56 * tail, .2 * level, .41 * peak)
        self.grain(start + .35 * peak, (58 * pitch, 212 * pitch), tail, .75 * level, .77 * peak)

    def finish(self):
        x = signal.sosfilt(signal.butter(2, 48, 'highpass', fs=RATE, output='sos'), self.samples)
        x = np.tanh(x * 2.4 / np.max(np.abs(x)))
        x[-1440:] *= np.linspace(1, 0, 1440) ** 2
        return (.72 * x / np.max(np.abs(x))).astype('<f4')


def tools():
    for fast in (False, True):
        # Two hammer blows per revolution, at 37/61 model degrees per tick.
        step = 9 / (61 if fast else 37)
        drill = Cue('drill_' + ('overdrive' if fast else 'work'), 2 * step + .055)
        for i in range(2):
            t = .016 + step * i
            drill.grain(t - .014, (262, 1230), step * .76, .15, .017, 12 / step)
            drill.ring(t, 153, .064, .45, 94)
            drill.metal(t, .72 if fast else .63, 1.15, .045)
            drill.grain(t, (630, 5110), .035, .28)
            drill.metal(t + .042, 1.21, .27)
            drill.grain(t + .056, (1400, 6700), .033, .12)
        yield drill

        saw = Cue('saw_' + ('overdrive' if fast else 'work'), .385 if fast else .48)
        # A coarse scrape over a spinning plate. Keep the tooth chatter under the motor.
        rate = 75 if fast else 42
        saw.grain(0, (164, 1280), .28, .45, .044, rate)
        saw.grain(0, (1300, 6500), .24, .28, .054, 2 * rate)
        saw.ring(0, .78 * rate, .24, .4, rate * 1.45, .016)
        saw.ring(.012, 4 * rate, .21, .26, 4.95 * rate, .025)
        for i in range(7 if fast else 5):
            t = .015 + i * (3 if fast else 2) / rate
            saw.metal(t, saw.random.uniform(1, 1.19), saw.random.uniform(.21, .49), .033)
        yield saw

    probe = Cue('probe_tick', .32)
    probe.metal(.003, 1.8, .88)
    probe.ring(.01, 1435, .053, .31)
    probe.ring(.011, 2082, .044, .15)
    probe.metal(.064, 1.19, .47)
    yield probe

    for engage in (True, False):
        lever = Cue('clutch_in' if engage else 'clutch_out', .4)
        lever.catch(.001, .83 if engage else 1.17, .78)
        lever.grain(.016, (740, 3400), .055, .23, .042, 67)
        lever.ring(.018, 92 if engage else 321, .074, .37, 387 if engage else 72, .018)
        lever.catch(.104 if engage else .149, 1.12 if engage else .69, 1)
        yield lever

def blades():
    draw = Cue('tide_draw', .56)
    draw.grain(0, (160, 910), .077, .35, .117, 37)
    for i in range(5):
        draw.metal(.015 + .032 * i, .62 + i * .046, .42, .027)
    draw.catch(.168, .59, 1.1)
    draw.ring(.18, 127, .06, .77, 76)
    yield draw

    swing = Cue('tide_swing', .67)
    swing.metal(.003, .73, .6)
    swing.air(.008, .149, .089, 1)
    swing.grain(.137, (102, 430), .127, .32, .077, 19)
    swing.ring(.122, 179, .066, .52, 69, .024)
    swing.catch(.338, .55, .41)
    yield swing

    # Wide, heavy contact followed by short separate drops of spray.
    hit = Cue('tide_impact', .78)
    hit.ring(.001, 176, .072, 1.4, 59)
    hit.metal(.003, .47, 1.25, .064)
    hit.grain(.005, (108, 615), .119, .46, .014)
    hit.grain(.02, (740, 3520), .124, .29, .035)
    for i in range(60):
        t = hit.random.uniform(.056, .53)
        f = hit.random.uniform(470, 2050)
        hit.ring(t, f, .009, .17 * (1 - t), f * 1.44)
        hit.grain(t, (2300, 7200), .012, .071 * (1 - t))
    yield hit

    draw = Cue('rapier_draw', .47)
    draw.catch(.002, 1.12, .66)
    draw.grain(.014, (1000, 6000), .039, .28, .104, 153)
    draw.ring(.05, 957, .058, .23, 1387, .045)
    draw.ring(.117, 2208, .095, .19)
    draw.metal(.153, 1.56, .34)
    yield draw

    thrust = Cue('rapier_thrust', .29)
    thrust.air(.001, .078, .044, .97, 2.25)
    thrust.grain(.051, (2300, 6840), .043, .25, .027)
    thrust.ring(.034, 1563, .048, .22, 837, .034)
    thrust.metal(.13, 1.16, .3)
    yield thrust

    for marked in (False, True):
        hit = Cue('rapier_mark' if marked else 'rapier_strike', .51 if marked else .28)
        hit.ring(.002, 281, .038, .9, 113)
        hit.grain(.001, (270, 2500), .029, .43)
        hit.metal(.002, 1.04, 1, .053)
        hit.metal(.046, 1.49, .36)
        if marked:
            hit.ring(.013, 1342, .115, .38)
            hit.ring(.014, 1374, .099, .16)
            hit.ring(.023, 2721, .106, .17)
            hit.grain(.04, (1650, 4860), .071, .09, .023)
        yield hit


def lantern():
    links = Cue('lantern_chain', .42)
    for start, size, force in ((.002, 1.6, .68), (.051, 1.31, .54), (.076, 1.71, .43),
                                (.149, 1.35, .56), (.207, 1.58, .32)):
        links.metal(start, size, force, .036)
    links.ring(.063, 1543, .067, .12)
    yield links

    pulse = Cue('lantern_reveal', .91)
    pulse.metal(.001, 1.35, .34)
    pulse.grain(.004, (285, 1724), .092, .18, .085)
    pulse.grain(.082, (936, 4340), .116, .063, .043)
    for frequency, strength in ((631, .33), (638, .21), (1342, .18), (1931, .085), (3209, .044)):
        pulse.ring(.063, frequency, .16, strength, rise=.028)
    yield pulse


def revolver():
    draw = Cue('watchlight_draw', .347)
    draw.grain(.001, (290, 2130), .039, .31, .06)
    draw.metal(.068, .73, .73)
    draw.catch(.133, .97, .72)
    yield draw

    crane = Cue('watchlight_open', .307)
    crane.catch(.001, 1.33, .9)
    crane.grain(.017, (456, 1720), .062, .18, .046, 54)
    crane.ring(.019, 472, .058, .21, 181, .012)
    crane.metal(.102, .72, .9, .052)
    yield crane

    spent = Cue('watchlight_eject', .493)
    spent.catch(.001, .77, 1.05)
    spent.grain(.025, (760, 6300), .045, .21, .021)
    for t in (.059, .078, .12, .159, .231, .296):
        size = spent.random.uniform(1.3, 1.9)
        spent.metal(t, size, .45 * (1 - t))
        spent.ring(t, 1660 * size, .039, .16 * (1 - t))
    yield spent

    load = Cue('watchlight_seat', .35)
    load.grain(.001, (450, 3100), .04, .27, .027, 102)
    for i in range(6):
        load.metal(.005 + i * .008, 1.3 + .1 * (i % 3), .255)
    load.catch(.06, .78, 1)
    load.metal(.142, 1.32, .39)
    yield load

    lock = Cue('watchlight_close', .302)
    lock.grain(.001, (670, 2300), .035, .22, .024)
    lock.ring(.018, 164, .03, 1.21, 78)
    lock.catch(.029, .68, 1.35)
    lock.metal(.098, 1.19, .45)
    yield lock

    ready = Cue('watchlight_focus', .25)
    ready.metal(.001, 1.57, .42)
    ready.ring(.003, 620, .025, .29, 970)
    ready.catch(.033, 1.21, .86)
    yield ready

    fire = Cue('watchlight_fire', .85)
    fire.catch(.001, 1.06, 1.14)
    fire.ring(.007, 186, .059, 1.47, 49)
    fire.grain(.006, (68, 465), .075, 1.33, .0016)
    fire.grain(.007, (970, 6500), .021, .99, .0005)
    fire.grain(.013, (240, 2820), .077, .56)
    fire.grain(.082, (165, 1140), .128, .28, .016)
    # The ratchet catches one chamber at the end of the five-tick recoil.
    fire.metal(.149, 1.37, .75)
    fire.catch(.228, .8, 1.38)
    yield fire

    impact = Cue('watchlight_impact', .48)
    impact.grain(0, (210, 1914), .052, .57)
    impact.ring(.003, 263, .026, .93, 142)
    for i in range(19):
        t = impact.random.exponential(.053)
        size = impact.random.uniform(1.17, 2.35)
        impact.ring(t, 1191 * size, .025, .21)
        impact.grain(t, (920, 8170), .017, .16)
    yield impact


def export(cue, check):
    file = OUTPUT / (cue.name + '.ogg')
    pcm = cue.finish()
    ffmpeg = ['ffmpeg', '-nostdin', '-loglevel', 'error', '-threads', '1']
    if not check:
        subprocess.run([*ffmpeg, '-f', 'f32le', '-ar', str(RATE), '-ac', '1', '-i', '-',
                        '-c:a', 'libvorbis', '-q:a', '5', '-fflags', '+bitexact', '-y', str(file)],
                       input=pcm.tobytes(), check=True)
    decoded = subprocess.check_output([*ffmpeg, '-i', str(file), '-f', 'f32le', '-'])
    samples = np.frombuffer(decoded, '<f4')
    n = min(len(samples), len(pcm))
    rms = np.sqrt(np.mean(samples ** 2))
    peak = np.max(np.abs(samples))
    # The last decoded Vorbis block may include up to 1024 padding samples.
    if abs(len(samples) - len(pcm)) > 1024 or not (.015 < rms < .24 and .42 < peak < .95):
        raise ValueError(f'{file.name} has invalid length or levels, rms {rms} peak {peak}')
    if not np.corrcoef(samples[:n], pcm[:n])[0, 1] > .94:
        raise ValueError(f'{file.name} differs from the generated cue')
    print(f'{cue.name:24s} {len(samples) / RATE:.3f} s  {20 * np.log10(rms):5.1f} dBFS  {peak:.3f} peak')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true', help='decode and compare without writing')
    args = parser.parse_args()
    for cue in (*tools(), *blades(), *lantern(), *revolver()):
        export(cue, args.check)


if __name__ == '__main__':
    main()
