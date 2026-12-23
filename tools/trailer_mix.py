#!/usr/bin/env python3
"""Joins the filmed shots in running order, lays the ride sounds under the unbroken score, and checks the result."""
import os, subprocess, sys
R = os.path.realpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')); O = R + '/out/trailer/'; out = R + '/Lanternwake-trailer.mp4'; share = R + '/Lanternwake-trailer-share.mp4'; bar = 240 / 136; fps = 60; at = 0
shots = [[x.strip() for x in l.split('|')] for l in open(R + '/trailer/shots.txt') if l.strip() and l[0] != '#']; order = []; score = os.path.getsize(O + '_score.pcm') / 192000; assert score > 95.9, f'the score is only {score:.1f} s'
with open(O + 'rides.pcm', 'wb') as w:
    for s in shots:
        a, n = map(float, s[1].split()); f0 = round(a * bar * fps); f1 = round((a + n) * bar * fps); assert f0 == at, (s[0], f0, at); at = f1; d = open(O + s[0] + '.pcm', 'rb').read(); assert len(d) == (f1 - f0) * 800 * 4, (s[0], len(d) / 3200, f1 - f0); w.write(d)
        k = int(subprocess.check_output(['ffprobe', '-v', 'error', '-count_packets', '-select_streams', 'v', '-show_entries', 'stream=nb_read_packets', '-of', 'csv=p=0', O + s[0] + '.mp4']).strip().strip(b',')); assert k == f1 - f0, (s[0], k, f1 - f0); order.append(s[0])
open(O + 'join.txt', 'w').write(''.join(f"file '{x}.mp4'\n" for x in order)); raw = ['-f', 's16le', '-ar', '48000', '-ac', '2']
crf = sys.argv[1] if len(sys.argv) > 1 else '20'
subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'concat', '-safe', '0', '-i', O + 'join.txt', *raw, '-i', O + '_score.pcm', *raw, '-i', O + 'rides.pcm', '-filter_complex', '[1:a]volume=0.68[a];[2:a]volume=0.78[b];[a][b]amix=inputs=2:normalize=0:duration=longest,alimiter=limit=0.89:level=0:attack=4:release=80,asplit=2[m][n];[0:v]eq=gamma=1.13,split=2[v][x];[x]fps=30,scale=1280:-2:flags=lanczos[y]', '-map', '[v]', '-map', '[m]', '-c:v', 'libx264', '-preset', 'fast', '-crf', crf, '-pix_fmt', 'yuv420p', '-color_primaries', 'bt709', '-color_trc', 'bt709', '-colorspace', 'bt709', '-c:a', 'aac', '-b:a', '256k', '-t', f'{at / fps:.4f}', '-movflags', '+faststart', out, '-map', '[y]', '-map', '[n]', '-c:v', 'libx264', '-preset', 'medium', '-b:v', '640k', '-maxrate', '1500k', '-bufsize', '3000k', '-pix_fmt', 'yuv420p', '-color_primaries', 'bt709', '-color_trc', 'bt709', '-colorspace', 'bt709', '-c:a', 'aac', '-b:a', '112k', '-t', f'{at / fps:.4f}', '-movflags', '+faststart', share], check=True)
print(f'JOINED {len(order)} shots, {at} frames, {at / fps:.1f} s, {os.path.getsize(out) / 1e6:.1f} MB, share copy {os.path.getsize(share) / 1e6:.1f} MB')
