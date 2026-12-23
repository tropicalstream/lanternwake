"""The Sleepless House's own list: public-domain tunes with a chill in them, and one original waltz. Notation as in anthems.py."""
SPOOKS = [
 dict(file='01-the-sleepless-waltz', title='The Sleepless Waltz', by='Original for this ride', key='Am', meter=(3,4), bpm=132, style='waltz', sound='theremin', form=['A','B','A*','B*'], parts=dict(
  A=dict(m='E5q A5q. G#5e | E5h C5q | D5q F5q. E5e | D5h B4q | C5q E5q. D5e | C5q B4q A4q | G#4q B4q D5q | C5h. | E5q A5q. G#5e | E5h C5q | D5q F5q. E5e | D5h B4q | C5q A4q F4q | E4q G#4q B4q | A4h. | A4h.',
         c='Am | Am | Dm | E7 | Am | F | E7 | Am | Am | Am | Dm | E7 | F | E7 | Am | Am'),
  B=dict(m='A4e B4e C5q E5q | D5h. | G4e A4e B4q D5q | C5h. | F4e G4e A4q C5q | B4q. A4e G#4q | A4q C5q E5q | A5h.',
         c='Am | Dm | G | C | F | E7 | Am | Am'))),
 dict(file='02-toccata-and-fugue', title='Toccata and Fugue in D minor', by='J. S. Bach, c. 1704', key='Dm', meter=(4,4), bpm=84, style='hymn', sound='crypt', legato=True, form=['A','F','F*','A*'], parts=dict(
  A=dict(m='A5t G5t A5h -e. G5s F5s E5s D5s | C#5q D5h. | A4t G4t A4h -e. E4s F4s C#4s D4s | D4w | A3t G3t A3h -e. G3s F3s E3s D3s | C#3q D3h. | C#4e E4e G4e Bb4e C#5h | D5w',
         c='Dm | A7 Dm | Dm A7 | Dm | Dm | A7 Dm | C#dim7 | D'),
  F=dict(m='-s A4s G4s A4s F4s A4s E4s A4s D4s A4s C#4s A4s D4s A4s E4s A4s | F4s A4s A3s A4s B3s A4s C#4s A4s D4s A4s A3s A4s B3s A4s C#4s A4s | D4e F4e A4e D5e C5s Bb4s A4s G4s F4e E4e | D4q A4q D5h',
         c='Dm | Dm A7 | Dm Gm | Dm'))),
 dict(file='03-hall-of-the-mountain-king', title='In the Hall of the Mountain King', by='Edvard Grieg, 1875', key='Bm', meter=(4,4), bpm=138, style='creep', sound='pizzicato', shift=12, centre=57, form=['A','B','A','B*','A*'], parts=dict(
  A=dict(m='B3e C#4e D4e E4e F#4e D4e F#4q | F4e C#4e F4q E4e C4e E4q | B3e C#4e D4e E4e F#4e D4e F#4e B4e | A4e F#4e D4e F#4e A4h | B3e C#4e D4e E4e F#4e D4e F#4q | F4e C#4e F4q E4e C4e E4q | B3e C#4e D4e E4e F#4e D4e F#4e B4e | A4e F#4e D4e F#4e B4h',
         c='Bm | Bm | Bm | D | Bm | Bm | Bm | D Bm'),
  B=dict(m='F#4e G#4e A#4e B4e C#5e A#4e C#5q | D5e A#4e D5q C#5e A#4e C#5q | F#4e G#4e A#4e B4e C#5e A#4e C#5q | D5e A#4e D5q C#5h',
         c='F# | F#+ F# | F# | F#+ F#'))),
 dict(file='04-little-fugue', title='Little Fugue in G minor', by='J. S. Bach, c. 1707', key='Gm', meter=(4,4), bpm=88, style='baroque', sound='crypt', form=['A','B','A*'], parts=dict(
  A=dict(m='G4q D5q Bb4q. A4e | G4e Bb4e A4e G4e F#4e A4e D4q | G4e D4e A4e D4e Bb4e A4s G4s A4e D4e | G4e D4s G4s A4e D4s A4s Bb4e A4s G4s A4e D4e | D5s C5s Bb4s A4s G4e Bb4e A4e F#4e G4q | G4w',
         c='Gm | Gm D7 | Gm | Gm | Gm D7 | Gm'),
  B=dict(m='D5q A5q F5q. E5e | D5e F5e E5e D5e C#5e E5e A4q | D5e A4e E5e A4e F5e E5s D5s E5e A4e | D5h D5h',
         c='Dm | Dm A7 | Dm | Dm D7'))),
 dict(file='05-swan-lake', title='Swan Lake: Theme', by='P. I. Tchaikovsky, 1876', key='Bm', meter=(4,4), bpm=88, style='arps', sound='oboe', legato=True, form=['A','A*'], parts=dict(
  A=dict(m='F#5h B4e C#5e D5e E5e | F#5q. D5e F#5q. D5e | F#5q. B4e D5e B4e G4e D5e | B4h. E5x D5x C#5x | F#5h B4e C#5e D5e E5e | F#5q. D5e F#5q. D5e | F#5q. B4e D5e B4e G4e D5e | B4w',
         c='Bm | Bm | Bm G | Bm | Bm | Bm | Bm G | Bm'))),
 dict(file='06-fur-elise', title='F\u00fcr Elise', by='Ludwig van Beethoven, 1810', key='Am', meter=(3,8), pulse=.5, bpm=60, style='waltz', sound='musicbox', pickup=.5, form=['A','B','A','B*','A*'], parts=dict(
  A=dict(m='E5s D#5s | E5s D#5s E5s B4s D5s C5s | A4e -s C4s E4s A4s | B4e -s E4s G#4s B4s | C5e -s E4s E5s D#5s | E5s D#5s E5s B4s D5s C5s | A4e -s C4s E4s A4s | B4e -s E4s C5s B4s | A4q',
         c='Am | Am | E7 | Am | Am | Am | E7 | Am'),
  B=dict(pickup=.75, m='B4s C5s D5s | E5e. G4s F5s E5s | D5e. F4s E5s D5s | C5e. E4s D5s C5s | B4e.', c='C | G | Am | E7'))),
 dict(file='07-moonlight-sonata', title='Moonlight Sonata', by='Ludwig van Beethoven, 1801', key='C#m', meter=(4,4), bpm=66, style='arps', sound='celesta', legato=True, centre=56, form=['A','B','B*'], parts=dict(
  A=dict(m='G#3x C#4x E4x G#3x C#4x E4x G#3x C#4x E4x G#3x C#4x E4x | G#3x C#4x E4x G#3x C#4x E4x G#3x C#4x E4x G#3x C#4x E4x | A3x C#4x E4x A3x C#4x E4x A3x D4x F#4x A3x D4x F#4x | G#3x B#3x F#4x G#3x C#4x E4x G#3x C#4x D#4x F#3x B#3x D#4x',
         c='C#m | C#m/B | A D | G#7 C#m G#7 G#7'),
  B=dict(pickup=1, m='G#4e. G#4s | G#4h. G#4e. G#4s | G#4h. G#4e. G#4s | A4h G#4h | F#4h B4h | E4h.', c='C#m | G#7 | F#m C#m | B7 | E'))),
 dict(file='08-shchedryk', title='Shchedryk (tune)', by='Mykola Leontovych, 1916', key='Gm', meter=(3,4), bpm=160, style='creep', sound='musicbox', form=['A','B','A*','B*','A*'], parts=dict(
  A=dict(m='Bb4q A4e Bb4e G4q | Bb4q A4e Bb4e G4q | Bb4q A4e Bb4e G4q | Bb4q A4e Bb4e G4q | Bb4q A4e Bb4e G4q | Bb4q A4e Bb4e G4q | Bb4q A4e Bb4e G4q | Bb4q A4e Bb4e G4q',
         c='Gm | Gm/F | Eb | Gm/D | Cm7 | Gm | Eb | Gm'),
  B=dict(m='D5q C5e D5e Bb4q | D5q C5e D5e Bb4q | G5q F5e G5e D5q | G5q F5e G5e D5q | D5q C5e D5e Bb4q | Bb4q A4e Bb4e G4q | G4e A4e Bb4e C5e D5q | D5h.',
         c='Gm | Bb | Gm | Eb | Gm | Gm | Cm | D'))),
 dict(file='09-funeral-march', title='Funeral March', by='Fr\u00e9d\u00e9ric Chopin, 1839', key='Bbm', meter=(4,4), bpm=66, style='hymn', sound='crypt', form=['A','B','A*'], parts=dict(
  A=dict(m='Bb4q Bb4e. Bb4s Bb4q Db5e. C5s | C5e. Bb4s Bb4e. A4s Bb4h | Bb4q Bb4e. Bb4s Bb4q Db5e. C5s | C5e. Bb4s Bb4e. A4s Bb4h', c='Bbm | F7 Bbm | Bbm | F7 Bbm'),
  B=dict(m='F5h Eb5q Db5q | C5h. -q | Eb5h Db5q C5q | Bb4h. -q', c='Db | F7 | F7 | Bbm'))),
 dict(file='10-dies-irae', title='Dies Irae', by='Medieval chant, 13th century', key='Dm', meter=(4,4), bpm=104, style='hymn', sound='monks', legato=True, form=['A','A*','A*'], parts=dict(
  A=dict(m='F4h E4h | F4h D4h | E4h C4h | D4h D4h | F4q F4q G4q F4q | E4q D4q C4q E4q | F4h E4h | D4w', c='Dm A | Dm | C | Dm | F Bb | C | Dm A7 | Dm'))),
]
