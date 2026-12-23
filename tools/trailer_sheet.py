#!/usr/bin/env python3
"""Lays the preview stills out in running order: trailer_sheet.py OUT.png [name,name]"""
import subprocess, sys, os
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'); n = [l.split('|')[0].strip() for l in open(R + '/trailer/shots.txt') if l.strip() and l[0] != '#']; pick = sys.argv[2].split(',') if len(sys.argv) > 2 else n; k = [x for x in n if x in pick]; O = R + '/out/trailer/'
open(O + 'sheet.txt', 'w').write(''.join(f"file '{x}.png'\nduration 1\n" for x in k)); subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'concat', '-i', O + 'sheet.txt', '-vf', f'scale=960:-1,tile=2x{(len(k) + 1) // 2}', '-frames:v', '1', sys.argv[1]], check=True)
