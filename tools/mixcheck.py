#!/usr/bin/env python3
"""Loudness, headroom and the 0.8-4 kHz band the temple speakers can play, for a raw s16 stereo 48 kHz file."""
import sys, struct, array, math
a = array.array('h'); a.frombytes(open(sys.argv[1], 'rb').read()); m = [(a[i] + a[i + 1]) / 65536 for i in range(0, len(a) - 1, 2)]
pk = max(max(a), -min(a)) / 32768; rms = math.sqrt(sum(x * x for x in m[::3]) / len(m[::3])); lo = hi = 0.; band = 0.; k1 = 1 - math.exp(-2 * math.pi * 800 / 48000); k2 = 1 - math.exp(-2 * math.pi * 4000 / 48000)
for x in m: hi += (x - hi) * k2; lo += (x - lo) * k1; band += (hi - lo) ** 2
quiet = [math.sqrt(sum(x * x for x in m[i:i + 24000]) / 24000) for i in range(0, len(m) - 24000, 24000)]
print(f'MIX {len(m) / 48000:.0f}s peak {20 * math.log10(pk):.1f} dBFS, level {20 * math.log10(rms):.1f} dB, speaker band {20 * math.log10(math.sqrt(band / len(m))):.1f} dB, half-seconds below -45 dB: {sum(q < .0056 for q in quiet)}/{len(quiet)}, samples at full scale {sum(abs(x) >= 32767 for x in a)}')
