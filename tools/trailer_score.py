#!/usr/bin/env python3
"""The trailer's music: Lanternwake's own theme, handed from ride to ride and dressed for each. One MIDI file, so every figure in every shot plays along.
Original music.  Run: python3 tools/trailer_score.py  -> trailer/trailer.mid"""
import os, sys
sys.path.insert(0, os.path.dirname(__file__)); import anthems as A
BPM = 136
def sec(m, c, style, sound, key='C', full=True, **k): return dict(file='x', title='x', by='x', key=key, meter=(4, 4), bpm=BPM, style=style, sound=sound, bare=True, form=['A*' if full else 'A'], parts=dict(A=dict(m=m, c=c)), **k)
SECTIONS = [
 sec('E5q E5e. D5s C5q G4q | A4q. B4e C5h | D5q D5e. E5s F5q D5q | E5h. G4e. C5s', 'C | F | G7 | C', 'arps', 'musicbox', full=False, legato=True, quiet=True),              # 0  before the curtain
 sec('E5q E5e. D5s C5q G4q | A4q. B4e C5h | D5q D5e. E5s F5q D5q | E5h. G4e. C5s', 'C | F | G7 | C', 'march', 'brass'),                                                   # 4  orchard
 sec('E5q E5e. F5s G5q E5q | F5q. E5e D5h | B4q C5q D5e. C5s B4q | C5h. -q', 'C | Dm | G7 | C', 'march', 'lur'),                                                          # 8  harbour
 sec('A4q A4e. B4s C5q E5q | E5q. D5e B4h | G4q G4e. A4s B4q D5q | D5q. C5e G4q C5e. D5s', 'Am | Em | G7 | C', 'gallop', 'trumpet'),                                        # 12 comet
 sec('Eb5q Eb5e. D5s C5q G4q | Ab4q. B4e C5e -e -q | F#5e Eb5e C5e F#5e A5h | D5e Eb5e D5e B4e C5h', 'Cm | Ab G7 | Cdim7 | G7 Cm', 'creep', 'pizzicato', key='Cm', spook=True), # 16 haunted: a breath, then the scare on bar 18
 sec('E5q E5e. D5s C5q G4q | A4q. B4e C5q E5q | D5q D5e. E5s F5q D5q | E5e D5e C5e D5e E5q G5q', 'C | F | G7 | C', 'march', 'sleigh', jingle=True),                       # 20 christmas
 sec('E5q. D5e C5q G4q | A4e C5e D5e E5e G5h | D5q. E5e G5q E5q | D5e C5e A4e G4e C5h', 'C | F C | G | F C', 'dragon', 'dizi'),                                             # 24 china
 sec('E5e E5e E5e D5e C5q G4q | A4e A4e B4e C5e D5h | F5e E5e D5e C5e B4q G4q | C5e E5e G5q C6q -q', 'C | F G7 | G7 | C', 'march', 'trumpetas'),                             # 28 mexico
 sec('E5x D5x C5x E5x D5x C5x G4x A4x B4x C5q | A4x B4x C5x D5x C5x A4x G4q E4q | D5x E5x F5x E5x D5x B4x G4x A4x B4x D5q | C5x E5x G5x E5x D5x B4x C5h', 'C | F C | G7 | C', 'march', 'hardanger'), # 32 norway
 sec('E5e C5e G5e C5e D5e C5e E5e G5e | A5e F5e C5e F5e A5e C6e A5e F5e | G5e D5e B4e D5e F5e D5e G5e B5e | C6q G5q C6h', 'C | F | G7 | C', 'chip', 'chip'),                    # 36 arcade
 sec('A4q A4e. B4s C5q E5q | E5q. D5e B4h | F5q F5e. E5s D5q A4q | A4e B4e C#5e E5e G5e A5e B5e C#6e', 'Am | Em | Dm | A7', 'march', 'strings', roll=True),                   # 40 seats, looking round, colours
 sec('F#5q F#5e. E5s D5q A4q | B4q. C#5e D5h | E5q E5e. F#5s G5q E5q | F#5e F#5e G5e A5e B5q C#6q', 'D | G | A7 | D A7', 'march', 'brass', key='D', roll=True),              # 44 everybody
 sec('F#5e A5e D5e A5e F#5e A5e D5e A5e | G5e B5e D5e B5e A5e C#6e E5e C#6e', 'D | G A7', 'arps', 'musicbox', key='D', full=False),                                            # 48 the fireflies gather
]
def main():
    ev = {k: [] for k in ('lead', 'harm', 'bass', 'desc', 'spark', 'timp', 'drum')}; prog = {k: [] for k in ev}; t = 0.
    for s in SECTIONS:
        o, n = A.arrange(s); p = A.PROGRAMS[s['sound']]; k = .62 if s.get('quiet') else 1.
        for part, i in (('lead', 0), ('harm', 1), ('bass', 2), ('desc', 3)): prog[part].append((t, p[i]))
        prog['spark'].append((t, 14 if s.get('spook') else 9)); prog['timp'].append((t, 47)); prog['drum'].append((t, 0))
        for part, notes in o.ev.items():
            if s.get('quiet') and part in ('drum', 'timp'): continue
            for (a, d, q, v) in notes:
                if s.get('spook') and 6 <= a < 8: continue                      # everybody holds their breath
                ev[part].append((t + a, d, q, max(1, min(127, int(v * k)))))
        for j in range(8 if not s.get('roll') else 16): ev['drum'].append((t + n - (1 if not s.get('roll') else 4) + j / (8 if not s.get('roll') else 4), .1, 38, (40 if not s.get('quiet') else 26) + (8 if not s.get('roll') else 4) * j))
        if s.get('spook'):
            for q in (36, 49): ev['drum'].append((t + 8, .5, q, 118))
            for q in (60, 63, 66, 69, 72): ev['harm'].append((t + 8, 1.6, q, 112))
        t += n
    def hit(at, n, v):
        for q in (62, 66, 69, 74): ev['harm'].append((at, n, q, v))
        for q, part in ((86, 'lead'), (38, 'bass'), (78, 'desc'), (90, 'spark'), (38, 'timp')): ev[part].append((at, n, q, v))
        ev['drum'] += [(at, .5, 49, v), (at, .5, 36, v)]
    prog['lead'].append((t, 56)); prog['harm'].append((t, 60)); prog['bass'].append((t, 58)); prog['desc'].append((t, 61))
    hit(t, 3, 118)                                                               # bar 50: the name is whole
    for i, q in enumerate((69, 74, 78, 81)): ev['lead'].append((t + 4 + i * .5, .4, q, 96)); ev['spark'].append((t + 4 + i * .5, .4, q + 12, 90))
    hit(t + 7, .5, 104); hit(t + 8, 3.5, 122)                                     # bar 52: ta-da
    for i in range(10): ev['spark'].append((t + 8.5 + i * .25, .5, (74, 78, 81, 86, 90)[i % 5] + (12 if i > 4 else 0) - (12 if i > 7 else 0), 78 - 5 * i))
    end = t + 13; T = lambda b: round(b * A.PPQ); tempo = round(60e6 / BPM)
    tracks = [A.track([(0, 0, A.meta(3, b'Lanternwake Trailer')), (0, 0, A.meta(2, b'Original')), (0, 0, A.meta(0x58, bytes([4, 2, 24, 8]))), (0, 0, A.meta(0x51, tempo.to_bytes(3, 'big')))])]
    for part, ch, name, vol, pan in (('lead', 0, 'Lead', 108, 64), ('harm', 1, 'Harmony', 88, 44), ('bass', 2, 'Bass', 100, 64), ('desc', 3, 'Descant', 84, 88), ('spark', 4, 'Sparkle', 86, 78), ('timp', 5, 'Timpani', 104, 54), ('drum', 9, 'Drums', 96, 64)):
        out = [(0, 0, A.meta(3, name.encode())), (0, 1, bytes([0xB0 | ch, 7, vol])), (0, 1, bytes([0xB0 | ch, 10, pan]))] + [(max(0, T(a) - 4), 1, bytes([0xC0 | ch, p])) for a, p in prog[part]]; by = {}
        for (a, n, p, v) in sorted(ev[part]): by.setdefault(int(p), []).append([T(a), T(a + n), v])
        for p, notes in by.items():
            keep = []
            for x in notes:
                if keep and x[0] == keep[-1][0]: keep[-1] = [x[0], max(x[1], keep[-1][1]), max(x[2], keep[-1][2])]; continue
                if keep and keep[-1][1] >= x[0]: keep[-1][1] = x[0] - 6
                keep.append(x)
            for a, b, v in keep: out += [(a, 3, bytes([0x90 | ch, p, min(127, v)])), (max(b, a + 12), 2, bytes([0x80 | ch, p, 64]))]
        tracks.append(A.track(out))
    import struct
    path = os.path.join(os.path.dirname(__file__), '..', 'trailer', 'trailer.mid'); open(path, 'wb').write(b'MThd' + struct.pack('>IHHH', 6, 1, len(tracks), A.PPQ) + b''.join(tracks))
    print(f'SCORE {t / 4:.0f} bars before the last chord, {end * 60 / BPM:.1f} s, {sum(map(len, ev.values()))} notes')
main()
