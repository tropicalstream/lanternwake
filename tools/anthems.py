#!/usr/bin/env python3
"""Writes the ride's MIDI files (Standard MIDI, format 1) into app/src/main/assets/midi.

Every tune is a public-domain composition. The arrangements (fanfares, harmony, bass, descants,
percussion) are written here for Lanternwake.  Run:  python3 tools/anthems.py

Tracks:  1 Lead (ch1)  2 Harmony (ch2)  3 Bass (ch3)  4 Descant (ch4)  5 Sparkle (ch5)  6 Timpani (ch6)  7 Drums (ch10)
Melody:  C#5q. = pitch, octave, length (w h q e s t=32nd, x=triplet eighth, y=triplet quarter), dot. '-' rests. '~' joins to the next note.
Chords:  one group per bar, split evenly.
"""
import os, re, struct, sys
PPQ = 480
LEN = dict(w=4, h=2, q=1, e=.5, s=.25, t=.125, x=1/3, y=2/3)
PC = dict(C=0, D=2, E=4, F=5, G=7, A=9, B=11)
QUAL = {'': (0, 4, 7), 'm': (0, 3, 7), '7': (0, 4, 7, 10), 'm7': (0, 3, 7, 10), 'dim': (0, 3, 6), 'dim7': (0, 3, 6, 9), 'maj7': (0, 4, 7, 11), '6': (0, 4, 7, 9), 'sus': (0, 5, 7), '+': (0, 4, 8)}

def pc(s):
    v = PC[s[0]]
    for c in s[1:]: v += 1 if c == '#' else -1
    return v % 12

def tune(text):
    """-> bars, each a list of (beats, midi or None, tied)"""
    bars = []
    for bar in text.split('|'):
        out = []
        for tok in bar.split():
            m = re.fullmatch(r'(-|[A-G][#b]*\d)([whqestxy])(\.?)(~?)', tok)
            if not m: raise SystemExit(f'bad token {tok!r} in {bar!r}')
            n = LEN[m[2]] * (1.5 if m[3] else 1)
            p = None
            if m[1] != '-':
                name = m[1][:-1]; p = 12 * (int(m[1][-1]) + 1) + PC[name[0]] + name.count('#') - name[1:].count('b')
            out.append((n, p, bool(m[4])))
        if out: bars.append(out)
    return bars

def chord(s):
    m = re.fullmatch(r'([A-G][#b]?)(dim7|dim|maj7|m7|m|7|6|sus|\+)?(?:/([A-G][#b]?))?', s)
    if not m: raise SystemExit(f'bad chord {s}')
    r = pc(m[1]); return r, QUAL[m[2] or ''], pc(m[3]) if m[3] else r

def near(p, target):
    """pitch class p in the octave closest to target"""
    return target + ((p - target + 6) % 12) - 6

class Out:
    def __init__(s): s.ev = {k: [] for k in ('lead', 'harm', 'bass', 'desc', 'spark', 'timp', 'drum')}
    def add(s, part, t, n, p, v):
        if n > 0: s.ev[part].append((t, n, int(p), max(1, min(127, int(v)))))

KICK, SNARE, CRASH, HAT, RIDE, SIDE, TRI, CASTA, GONG, ROLL = 36, 38, 49, 42, 51, 37, 81, 85, 52, 38

def arrange(song):
    import math
    o = Out(); beats = song['meter'][0] * 4 / song['meter'][1]; style = song['style']; pick = song.get('pickup', 0)
    key = pc(song['key'].rstrip('m')); minor = song['key'].endswith('m')
    pulse = song.get('pulse', 1.5 if song['meter'][1] == 8 else 1)
    timp_tonic = near(key, 43); timp_dom = near((key + 7) % 12, 43)
    t = 0.0
    # Opening fanfare: brass call on the tonic, then a dominant half-close with a roll
    tri = (0, 3, 7) if minor else (0, 4, 7); base = near(key, 67)
    call = [(0, 1.5 * pulse / 2, 0), (.75 * pulse, .25 * pulse, 0), (pulse, pulse, 7), (2 * pulse, pulse, 12)]
    nb = max(beats, 4 * pulse) if beats >= 3 * pulse else 4 * pulse
    if song.get('bare'): nb = 0
    elif song.get('spook'):   # a tolling bell over a low, uneasy chord
        nb = max(4 * pulse, math.ceil(4 * pulse / beats) * beats)
        for rep in range(2):
            o.add('spark', t, nb * .8, near(key, 60), 104); o.add('spark', t + nb / 2, nb * .4, near((key + 1) % 12, 60) if rep else near(key, 60), 80)
            for q in (0, 3, 6) if rep else (0, 3, 7): o.add('harm', t, nb * .96, near((key + q) % 12, 53), 66 + 8 * rep)
            o.add('bass', t, nb * .96, near(key, 36), 84); o.add('desc', t + nb * .5, nb * .4, near((key + (6 if rep else 7)) % 12, 79), 58)
            for k in range(8): o.add('timp', t + nb * (.5 + k / 16), nb / 18, timp_tonic, 40 + 7 * k)
            o.add('drum', t, .5, GONG if rep == 0 else KICK, 70); o.add('drum', t + nb / 2, .2, 76, 70); o.add('drum', t + nb * .75, .2, 77, 60); t += nb
    for rep in range(0 if song.get('spook') or song.get('bare') else 2):
        for (a, n, iv) in call:
            o.add('lead', t + a, n * .92, base + iv - (5 if False else 0), 96 + 8 * rep)
            for q in tri[:2] if iv else tri[:1]: o.add('harm', t + a, n * .9, near((key + q) % 12, base + iv - 6), 78)
        o.add('bass', t, pulse * 1.8, near(key, 40), 92); o.add('bass', t + 2 * pulse, pulse * 1.8, near((key + 7) % 12, 40), 92)
        o.add('timp', t, pulse, timp_tonic, 104); o.add('timp', t + 2 * pulse, pulse, timp_dom, 100); o.add('timp', t + 3 * pulse, pulse, timp_tonic, 98)
        o.add('drum', t, .5, CRASH, 92 + 10 * rep); o.add('drum', t, .5, KICK, 100)
        for k in range(8): o.add('drum', t + 3 * pulse + k * pulse / 8, .1, SNARE, 40 + 7 * k)
        for k, iv in enumerate((12, 19, 24)): o.add('spark', t + (2 + k / 3) * pulse, .4, near(key, 72) + iv - 12, 84)
        t += nb
    # The first downbeat falls on a bar line of the file, with the pickup just before it
    t = math.ceil((t + pick) / beats - 1e-6) * beats
    # Sections
    order = song['form']
    for si, name in enumerate(order):
        full = name.endswith('*'); sec = song['parts'][name.rstrip('*')]
        mel = tune(sec['m']); chs = [b.split() for b in sec['c'].split('|')]
        local = sec.get('pickup', pick)
        start = t
        # melody
        pos = t - local; tied = None
        for bi, bar in enumerate(mel):
            for (n, p, tie) in bar:
                if p is not None:
                    onbeat = abs(((pos - t) / pulse) - round((pos - t) / pulse)) < .01
                    v = (96 if onbeat else 86) + (10 if full else 0)
                    if tied and tied[1] == p: tied[2] += n
                    else: tied = [pos, p, n, v]
                    if not tie:
                        gap = .94 if song.get('legato') else .86
                        o.add('lead', tied[0], tied[2] * gap, p + song.get('shift', 0), tied[3])
                        if full:
                            up = p + song.get('shift', 0) + 12
                            if tied[2] >= .24: o.add('spark', tied[0], tied[2] * .9, up if up < 96 else up - 12, 74)
                        tied = None
                pos += n
        total = len(chs) * beats
        last = None; centre = song.get('centre', 60)
        for bi, bar in enumerate(chs):
            b0 = t + bi * beats; n = beats / len(bar)
            strong = bi % 4 == 0; phrase_end = bi % 4 == 3
            for ci, cs in enumerate(bar):
                r, q, bs = chord(cs); c0 = b0 + ci * n
                voices = sorted({near((r + iv) % 12, centre) for iv in q})
                low = near(bs, 41); fifth = near((r + 7) % 12, 38) if len(q) < 4 or q[2] == 7 else low
                loud = 10 if full else 0
                if style == 'chip':     # octave bass, quick square-wave arpeggios
                    for j in range(round(n * 2)): o.add('bass', c0 + j / 2, .4, low + (12 if j % 2 else 0), 90 + loud)
                    for j in range(round(n * 4)): o.add('harm', c0 + j / 4, .2, voices[j % len(voices)] + (12 if full and j % 6 > 2 else 0), 54 + loud)
                elif style == 'dragon':  # open fifths under the drums
                    o.add('bass', c0, n * .9, low, 88 + loud); [o.add('harm', c0 + j * pulse, pulse * .8, near(x, centre), 60 + loud) for j in range(round(n / pulse)) for x in ((r, (r + 7) % 12) if j % 2 == 0 else ((r + 7) % 12, r))]
                elif style == 'arps':     # rippling triplets
                    o.add('bass', c0, n * .94, low, 84 + loud); lad = voices + [voices[1]] if len(voices) < 4 else voices
                    for j in range(round(n * 3)): o.add('harm', c0 + j / 3, .32, lad[j % len(lad) % 3], 58 + loud)
                elif style == 'creep':  # tiptoe bass, plucked answers
                    for j in range(round(n / pulse)):
                        o.add('bass', c0 + j * pulse, pulse * .4, low if j % 2 == 0 else fifth, 86 + loud)
                        [o.add('harm', c0 + (j + .5) * pulse, pulse * .28, vv, 60 + loud) for vv in voices]
                elif style in ('march', 'gallop', 'circus', 'waltz'):
                    k = 0; x = 0.0
                    while x < n - .01:
                        o.add('bass', c0 + x, pulse * .55, low if k % 2 == 0 else (fifth if fifth != low else low - 0), 92 + loud)
                        if style == 'waltz':
                            for j in (1, 2): [o.add('harm', c0 + x + j * pulse, pulse * .45, vv, 66 + loud) for vv in voices]
                            x += 3 * pulse
                        elif style == 'gallop':
                            for j in (.5, .75): [o.add('harm', c0 + x + j * pulse, pulse * .2, vv, 68 + loud) for vv in voices]
                            x += pulse
                        else:
                            half = pulse / 2 if song.get('cut') or song['meter'] == (2, 4) else pulse / 2
                            if song['meter'][1] == 8: half = pulse * 2 / 3
                            [o.add('harm', c0 + x + half, pulse * .32, vv, 70 + loud) for vv in voices]
                            x += pulse
                        k += 1
                elif style == 'baroque':
                    [o.add('harm', c0, n * .9, vv, 70 + loud) for vv in voices]
                    k = 0; x = 0.0
                    walk = [low, near((r + q[1]) % 12, low + 3), fifth, low]
                    while x < n - .01: o.add('bass', c0 + x, pulse * .8, walk[k % 4], 88 + loud); x += pulse; k += 1
                else:   # hymn
                    [o.add('harm', c0, n * .96, vv, 68 + loud) for vv in voices]
                    o.add('bass', c0, n * .94, low, 88 + loud)
                    if full: o.add('bass', c0, n * .94, low - 12 if low - 12 >= 28 else low + 12, 80)
                # Descant: brass answers in the melody's gaps, arpeggio runs on the full verse
                if full:
                    ladder = [near((r + iv) % 12, 76) for iv in (0, q[1], 7)]
                    ladder.sort(); steps = 4 if n >= 2 * pulse else 2
                    for j in range(steps): o.add('desc', c0 + j * n / steps, n / steps * .8, ladder[j % 3], 70)
                elif phrase_end and ci == len(bar) - 1:
                    for j in range(3): o.add('desc', b0 + beats - pulse + j * pulse / 3, pulse / 3 * .85, near((r + (0, q[1], 7)[j]) % 12, 74), 84)
                if ci == 0:
                    o.add('timp', b0, pulse * .9, timp_tonic if r == key else timp_dom, 96 + loud if strong or full else 74)
                    if full and beats >= 4 * pulse: o.add('timp', b0 + beats - pulse, pulse * .9, timp_dom, 84)
                if not full and ci == 0 and not song.get('plain'):
                    o.add('spark', b0, .5, near(r, 84), 60); o.add('spark', b0 + beats / 2, .5, near((r + 7) % 12, 84), 54)
            # Percussion
            if strong and (full or not song.get('spook')): o.add('drum', b0, 1, CRASH, 88 + (12 if full else 0) - (0 if bi % 8 == 0 else 14))
            nbt = round(beats / pulse)
            for k in range(nbt):
                if song.get('spook'):
                    x = b0 + k * pulse; o.add('drum', x, .1, 76 if k % 2 == 0 else 77, 62 + (12 if full else 0))
                    if k == 0: o.add('drum', x, .3, KICK, 78)
                    if full and k == nbt - 1: [o.add('drum', x + j * pulse / 4, .08, SNARE, 40 + 8 * j) for j in range(4)]
                    if full: o.add('drum', x + pulse / 2, .1, SIDE, 50)
                    continue
                if style == 'dragon':
                    x = b0 + k * pulse; o.add('drum', x, .3, KICK, 100 if k % 2 == 0 else 74); o.add('drum', x + pulse * .5, .2, KICK if k % 4 == 1 else SIDE, 72); o.add('drum', x + pulse * .75, .1, SIDE, 50 + loud)
                    if k % 4 == 3: o.add('drum', x, .3, SNARE, 78)
                    if full and k % 2: o.add('drum', x, .3, RIDE, 62)
                    continue
                if song.get('jingle'): o.add('drum', b0 + k * pulse, .1, 83, 78); o.add('drum', b0 + (k + .5) * pulse, .1, 83, 52)
                x = b0 + k * pulse; soft = style in ('hymn',) and not full
                if k % 2 == 0: o.add('drum', x, .3, KICK, 70 if soft else 96)
                if style == 'gallop':
                    for d, v in ((0, 78), (.5, 58), (.75, 66)): o.add('drum', x + d * pulse, .1, SNARE, v + (8 if full else 0))
                elif style == 'waltz':
                    if k: o.add('drum', x, .2, SNARE, 58)
                elif soft:
                    if k % 2: o.add('drum', x, .2, TRI, 62)
                else:
                    if k % 2 or nbt < 3: o.add('drum', x + (0 if nbt >= 3 else pulse / 2), .2, SNARE, 84)
                    o.add('drum', x + pulse * .5, .1, HAT, 58)
                    if full: o.add('drum', x + pulse * .75, .1, SNARE, 52)
            if bi % 8 == 7:
                for k in range(6): o.add('drum', b0 + beats - pulse + k * pulse / 6, .1, SNARE, 46 + 8 * k)
            for (at, note, vel) in sec.get('hits', {}).get(bi, []):
                o.add('drum', b0 + at, .5, note, vel)
        got = sum(n for b in mel for (n, _, _) in b)
        if abs(got - total) > .02: raise SystemExit(f"{song['file']} part {name}: melody {got} beats, chords {total}")
        t += total
    if song.get('bare'): return o, t
    # Closing chord: two hammer strokes and a held tutti
    r = key
    for at, n in ((0, .5 * pulse), (pulse, .5 * pulse), (2 * pulse, 3 * pulse)):
        for q in (0, 3 if minor else 4, 7): o.add('harm', t + at, n, near((r + q) % 12, 62), 98)
        o.add('lead', t + at, n, near(r, 74), 108); o.add('desc', t + at, n, near((r + (3 if minor else 4)) % 12, 78), 92); o.add('bass', t + at, n, near(r, 38), 104)
        o.add('timp', t + at, n, timp_tonic, 112); o.add('drum', t + at, .5, CRASH, 108); o.add('drum', t + at, .5, KICK, 112); o.add('spark', t + at, n, near(r, 86), 90)
    return o, t + 6 * pulse

def vlq(n):
    b = [n & 127]; n >>= 7
    while n: b.append(n & 127 | 128); n >>= 7
    return bytes(reversed(b))

def track(events):
    events.sort(key=lambda e: (e[0], e[1])); out = b''; at = 0
    for tick, _, data in events: out += vlq(tick - at) + data; at = tick
    out += vlq(PPQ // 4) + b'\xff\x2f\x00'
    return b'MTrk' + struct.pack('>I', len(out)) + out

def meta(kind, data): return bytes([255, kind]) + vlq(len(data)) + data
PROGRAMS = dict(brass=(56, 60, 58, 61), organ=(19, 48, 58, 56), strings=(40, 48, 58, 60), calliope=(82, 21, 58, 72), flute=(73, 48, 43, 60), choir=(52, 48, 43, 60), piccolo=(72, 60, 58, 56), trumpet=(56, 6, 43, 40),
    theremin=(78, 48, 45, 10), crypt=(19, 52, 43, 48), pizzicato=(45, 45, 43, 68), oboe=(68, 48, 43, 73), musicbox=(10, 48, 45, 78), celesta=(8, 48, 43, 78), monks=(52, 48, 43, 19),
    sleigh=(9, 48, 58, 60), guzheng=(107, 107, 43, 73), erhu=(110, 107, 43, 73), dizi=(73, 107, 43, 107), trumpetas=(56, 24, 43, 110), guitarra=(24, 24, 43, 73), acordeon=(21, 24, 58, 56), violines=(110, 24, 43, 56),
    hardanger=(110, 21, 43, 73), lur=(60, 48, 58, 110), chip=(80, 81, 87, 81))

def write(song, folder):
    o, end = arrange(song); num, den = song['meter']; prog = PROGRAMS[song['sound']]
    tempo = round(60e6 / song['bpm']); T = lambda b: round(b * PPQ)
    head = [(0, 0, meta(3, song['title'].encode())), (0, 0, meta(2, song['by'].encode())), (0, 0, meta(0x58, bytes([num, {2: 1, 4: 2, 8: 3}[den], 24, 8]))), (0, 0, meta(0x51, tempo.to_bytes(3, 'big')))]
    # a small broadening into the last chord
    head += [(T(end - 6 * song.get('pulse', 1)), 0, meta(0x51, round(tempo * 1.18).to_bytes(3, 'big')))]
    tracks = [track(head)]
    for part, ch, pr, name, vol, pan in (('lead', 0, prog[0], 'Lead', 108, 64), ('harm', 1, prog[1], 'Harmony', 88, 44), ('bass', 2, prog[2], 'Bass', 100, 64), ('desc', 3, prog[3], 'Descant', 84, 88), ('spark', 4, 14 if song.get('spook') else 9, 'Sparkle', 86, 78), ('timp', 5, 47, 'Timpani', 104, 54), ('drum', 9, 0, 'Drums', 96, 64)):
        ev = [(0, 0, meta(3, name.encode())), (0, 1, bytes([0xC0 | ch, pr])), (0, 1, bytes([0xB0 | ch, 7, vol])), (0, 1, bytes([0xB0 | ch, 10, pan]))]
        # one voice per pitch: a repeated note always gets its own attack
        by = {}
        for (t, n, p, v) in sorted(o.ev[part]): by.setdefault(p, []).append([T(t), T(t + n), v])
        for p, notes in by.items():
            keep = []
            for x in notes:
                if keep and x[0] == keep[-1][0]: keep[-1] = [x[0], max(x[1], keep[-1][1]), max(x[2], keep[-1][2])]; continue
                if keep and keep[-1][1] >= x[0]: keep[-1][1] = x[0] - 6
                keep.append(x)
            for a, b, v in keep: ev += [(a, 3, bytes([0x90 | ch, p, v])), (max(b, a + 12), 2, bytes([0x80 | ch, p, 64]))]
        tracks.append(track(ev))
    data = b'MThd' + struct.pack('>IHHH', 6, 1, len(tracks), PPQ) + b''.join(tracks)
    open(os.path.join(folder, song['file'] + '.mid'), 'wb').write(data)
    return o, end

def clashes(song):
    """Melody notes on the pulse that sit a semitone from every chord tone: a quick net for typing slips."""
    bad = []; beats = song['meter'][0] * 4 / song['meter'][1]; pulse = song.get('pulse', 1.5 if song['meter'][1] == 8 else 1); n = tot = 0
    for name, sec in song['parts'].items():
        chs = [b.split() for b in sec['c'].split('|')]; pos = -sec.get('pickup', song.get('pickup', 0))
        for bar in tune(sec['m']):
            for (ln, p, _) in bar:
                if p is not None and pos >= 0 and abs(pos / (2 * pulse) - round(pos / (2 * pulse))) < .01 and ln >= pulse * .9:
                    b = int(pos // beats); g = chs[min(b, len(chs) - 1)]; r, q, _b = chord(g[min(len(g) - 1, int((pos % beats) / beats * len(g)))])
                    tot += 1
                    if (p - r) % 12 not in q: n += 1; bad.append(f'{name}:bar{b + 1}')
                pos += ln
    return n, tot, bad

if __name__ == '__main__':
    sys.path.insert(0, os.path.dirname(__file__)); from songbook import SONGS; from hauntbook import SPOOKS; from worldbook import WORLDS
    base = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'assets', 'midi')
    listing = []
    for name, songs in [('anthems', SONGS), ('haunt', SPOOKS), *WORLDS.items()]:
        folder = base if name == 'anthems' else os.path.join(base, name); os.makedirs(folder, exist_ok=True); print('--', name)
        for s in songs:
            if name == 'haunt': s['spook'] = True
            o, end = write(s, folder); n, tot, bad = clashes(s); secs = end * 60 / s['bpm']
            print(f"{s['file']:<30}{secs:5.0f}s {sum(len(v) for v in o.ev.values()):5d} notes  non-chord strong beats {n}/{tot} {' '.join(bad[:6]) if n > tot * .25 else ''}")
            listing.append(f"{name}\t{'' if name == 'anthems' else name + '/'}{s['file']}.mid\t{s['title']}\t{s['by']}")
    open(os.path.join(base, 'lists.tsv'), 'w').write('\n'.join(listing) + '\n')
