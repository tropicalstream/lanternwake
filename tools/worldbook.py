"""Song lists for the five later tours. Traditional and public-domain tunes were checked against published notation or are ones known note for note;
everything marked Original was composed for these rides. Notation as in anthems.py."""
from hauntbook import SPOOKS
ORIG = 'Original for this ride'
def S(file, title, by, key, meter, bpm, style, sound, form, parts, **k): return dict(file=file, title=title, by=by, key=key, meter=meter, bpm=bpm, style=style, sound=sound, form=form.split(), parts=parts, **k)
def P(m, c, **k): return dict(m=m, c=c, **k)
KING = [s for s in SPOOKS if 'mountain-king' in s['file']][0]['parts']

CHRISTMAS = [
 S('01-snow-globe-march', 'Snow Globe March', ORIG, 'G', (4,4), 132, 'march', 'sleigh', 'A B A* B* A*', dict(
  A=P('D5q. B4e G4q B4q | C5e D5e E5q D5h | B4q. C5e D5q B4q | A4h. -q | D5q. B4e G4q B4q | C5e D5e E5q G5h | F#5e E5e D5q C5q A4q | G4h. -q', 'G | C G | G | D7 | G | C | D7 | G'),
  B=P('E5q E5e F#5e G5q E5q | D5q D5e E5e D5q B4q | C5q C5e D5e E5q C5q | D5h. -q | E5q E5e F#5e G5q E5q | D5q B4q G4q B4q | A4q B4e C5e B4q A4q | G4h. -q', 'C | G | Am | D | C | G | D7 | G'))),
 S('02-jingle-bells', 'Jingle Bells (tune)', 'James Lord Pierpont, 1857', 'G', (4,4), 184, 'march', 'sleigh', 'V C V* C*', dict(
  V=P('D4q B4q A4q G4q | D4h. D4e D4e | D4q B4q A4q G4q | E4h. -q | E4q C5q B4q A4q | F#4h. -q | D5q D5q C5q A4q | B4h. -q', 'G | G | G | C | C | D7 | D7 | G'),
  C=P('B4q B4q B4h | B4q B4q B4h | B4q D5q G4q. A4e | B4w | C5q C5q C5q. C5e | C5q B4q B4q B4e B4e | B4q A4q A4q B4q | A4h D5h | B4q B4q B4h | B4q B4q B4h | B4q D5q G4q. A4e | B4w | C5q C5q C5q. C5e | C5q B4q B4q B4e B4e | D5q D5q C5q A4q | G4w', 'G | G | G | G | C | G | A7 | D7 | G | G | G | G | C | G | D7 | G'))),
 S('03-deck-the-halls', 'Deck the Halls (tune)', 'Traditional Welsh, 16th century', 'F', (4,4), 144, 'march', 'brass', 'A A B A*', dict(
  A=P('C5q. Bb4e A4q G4q | F4q G4q A4q F4q | G4e A4e Bb4e G4e A4q. G4e | F4q E4q F4h', 'F | F | C7 F | C7 F'),
  B=P('G4q. A4e Bb4q G4q | A4q. Bb4e C5q G4q | A4e B4e C5q D5e E5e F5q | E5q D5q C5h | C5q. Bb4e A4q G4q | F4q G4q A4q F4q | D5e D5e D5e D5e C5q. Bb4e | A4q G4q F4h', 'C7 | F C | F Bb | G7 C | F | F | Bb F | C7 F')), centre=57),
 S('04-silent-night', 'Silent Night (tune)', 'Franz Xaver Gruber, 1818', 'D', (6,8), 72, 'hymn', 'musicbox', 'A A*', dict(
  A=P('A4e. B4s A4e F#4q. | A4e. B4s A4e F#4q. | E5q E5e C#5q. | D5q D5e A4q. | B4q B4e D5e. C#5s B4e | A4e. B4s A4e F#4q. | B4q B4e D5e. C#5s B4e | A4e. B4s A4e F#4q. | E5q E5e G5e. E5s C#5e | D5q. F#5q. | D5e. A4s F#4e A4e. G4s E4e | D4h.', 'D | D | A7 | D | G | D | G | D | A7 | D | D A7 | D')), legato=True),
 S('05-o-tannenbaum', 'O Tannenbaum (tune)', 'Traditional German, 16th century', 'G', (3,4), 108, 'waltz', 'brass', 'A A*', dict(
  A=P('D4e | G4e. G4s G4q A4q | B4e. B4s B4q. B4e | A4e B4e C5q F#4q | A4q G4q -e D5e | D5e B4e E5q. D5e | D5e C5e C5q. C5e | C5e A4e D5q. C5e | C5e B4e B4q -e D4e | G4e. G4s G4q A4q | B4e. B4s B4q. B4e | A4e B4e C5q F#4q | A4q G4q -e', 'G | G | Am D7 | D7 G | G C | D7 | D7 | G | G | G | Am D7 | D7 G')), pickup=.5),
 S('06-we-three-kings', 'We Three Kings (tune)', 'John Henry Hopkins Jr., 1857', 'Em', (3,8), 80, 'waltz', 'oboe', 'A B A* B*', dict(
  A=P('B4q A4e | G4q E4e | F#4e G4e F#4e | E4q -e | B4q A4e | G4q E4e | F#4e G4e F#4e | E4q -e | G4q G4e | A4q A4e | B4q B4e | D5e C5e B4e | A4e B4e A4e | G4q F#4e | E4q -e | F#4q A4e', 'Em | Em | B7 | Em | Em | Em | B7 | Em | Em | D | G | G | Am | Em | Em | D7'),
  B=P('G4q G4e | G4q D4e | G4q E4e | G4q -e | G4q G4e | G4q D4e | G4q E4e | G4q -e | G4q G4e | A4q B4e | C5q B4e | A4q B4e | G4q G4e | G4q D4e | G4q E4e | G4q.', 'G | G | C | G | G | G | C | G | Em | D | C | D | G | G | C | G')), pulse=.5),
 S('07-angels-we-have-heard', 'Angels We Have Heard on High (tune)', 'Traditional French, 18th century', 'F', (4,4), 112, 'baroque', 'organ', 'A A B A* B*', dict(
  A=P('A4q A4q A4q C5q | C5q. Bb4e A4h | A4q G4q A4q C5q | A4q. G4e F4h', 'F | Bb F | C F | C7 F'),
  B=P('C5h D5e C5e Bb4e A4e | Bb4h C5e Bb4e A4e G4e | A4h Bb4e A4e G4e F4e | G4q. C4e C4h | F4q G4q A4q Bb4q | A4h G4h | C5h D5e C5e Bb4e A4e | Bb4h C5e Bb4e A4e G4e | A4h Bb4e A4e G4e F4e | G4q. C4e C4h | F4q G4q A4q Bb4q | A4h G4h | F4w', 'F | Bb C7 | F Dm | C7 | F | F C7 | F | Bb C7 | F Dm | C7 | F | F C7 | F'))),
 S('08-the-first-noel', 'The First Noel (tune)', 'Traditional Cornish', 'D', (3,4), 100, 'hymn', 'strings', 'A A C A* C*', dict(
  A=P('F#4e E4e | D4q. E4e F#4e G4e | A4h B4e C#5e | D5q C#5q B4q | A4h B4e C#5e | D5q C#5q B4q | A4q B4q C#5q | D5q A4q G4q | F#4h', 'D | D | G | D | G | A7 | D A7 | D'),
  C=P('F#4e E4e | D4q. E4e F#4e G4e | A4h D5e C#5e | B4h B4q | A4h. | D5q C#5q B4q | A4q B4q C#5q | D5q A4q G4q | F#4h', 'D | D | G | D | G | A7 | D A7 | D')), pickup=1, legato=True),
 S('09-god-rest-ye', 'God Rest Ye Merry (tune)', 'Traditional English, 17th century', 'Em', (4,4), 152, 'march', 'brass', 'A A*', dict(
  A=P('E4q | E4q B4q B4q A4q | G4q F#4q E4q D4q | E4q F#4q G4q A4q | B4h. E4q | E4q B4q B4q A4q | G4q F#4q E4q D4q | E4q F#4q G4q A4q | B4h. B4q | C5q A4q B4q C5q | D5q E5q B4q A4q | G4q E4q F#4q G4q | A4h G4q A4q | B4h C5q B4q | B4q A4q G4q F#4q | E4h G4e F#4e E4q | A4h G4q A4q | B4q C5q D5q E5q | B4q A4q G4q F#4q | E4h.', 'Em | Em | Em | B7 | Em | Em | Em | B7 | Am | G | Em | D | G | B7 | Em | Am | G | B7 | Em')), pickup=1, centre=57),
 S('10-we-wish-you', 'We Wish You a Merry Christmas (tune)', 'Traditional English', 'G', (3,4), 168, 'waltz', 'sleigh', 'A A* A*', dict(
  A=P('D4q | G4q G4e A4e G4e F#4e | E4q E4q E4q | A4q A4e B4e A4e G4e | F#4q D4q D4q | B4q B4e C5e B4e A4e | G4q E4q D4e D4e | E4q A4q F#4q | G4h D4q | G4q G4q G4q | F#4h F#4q | G4q F#4q E4q | D4h A4q | B4q A4q G4q | D5q D4q D4e D4e | E4q A4q F#4q | G4h', 'G | C | A7 | D | B7 | Em | C D7 | G | G | D | A7 | D | G | G | C D7 | G')), pickup=1),
]
for s in CHRISTMAS: s['jingle'] = s['file'][:2] not in ('04', '08')

CHINA = [
 S('01-lantern-river', 'Lantern River Overture', ORIG, 'G', (4,4), 112, 'dragon', 'dizi', 'A B A* B* A*', dict(
  A=P('D5q. E5e G5q E5q | D5e E5e D5e B4e A4h | B4q. D5e E5q D5q | B4e A4e G4e A4e B4h | D5q. E5e G5q A5q | G5e E5e D5e E5e G5h | A5e G5e E5e D5e B4q D5q | G4h. -q', 'G | D | Em | G | G | C | Am G | G'),
  B=P('E5h G5q E5q | D5q B4q D5h | E5q G5e E5e D5q B4q | A4h. -q | B4h D5q E5q | G5q E5q D5h | B4q D5e B4e A4q B4q | G4h. -q', 'Em | G | C G | D | Em | C G | G D | G'))),
 S('02-mo-li-hua', 'Mo Li Hua (Jasmine Flower)', 'Traditional Chinese, 18th century', 'C', (4,4), 92, 'arps', 'guzheng', 'A A*', dict(
  A=P('E4q E4e G4e A4e C5e C5e A4e | G4q G4e A4e G4q -q | E4q E4e G4e A4e C5e C5e A4e | G4q G4e A4e G4q -q | G4q G4q G4q E4e G4e | A4q A4q G4h | E4q D4e E4e G4q E4e D4e | C4q C4e D4e C4h | E4e D4e C4e E4e D4q. E4e | G4q A4e C5e G4h | D4q E4e G4e D4e E4e C4e A3e | G3h A3q C4q | D4q. E4e C4e D4e C4e A3e | G3h. -q', 'C | G | C | G | C | F C | C G | C | C G | C | G Am | G F | G Am | G')), shift=12),
 S('03-dragon-drums', 'Dragon Drums', ORIG, 'Am', (4,4), 144, 'dragon', 'erhu', 'A A B A* B* A*', dict(
  A=P('A4e A4e C5e D5e E5q E5q | G5e E5e D5e C5e D5q A4q | C5e C5e D5e E5e G5q E5q | D5e C5e A4e G4e A4h', 'Am | G | C | Am'),
  B=P('E5q. G5e A5h | G5e E5e D5e E5e G5h | E5q. D5e C5q D5q | E5h A4h', 'Am | C | C | Am'))),
 S('04-moon-bridge', 'Moon Bridge', ORIG, 'D', (4,4), 80, 'arps', 'erhu', 'A A*', dict(
  A=P('A4h B4q D5q | F#5q. E5e D5h | E5h D5q B4q | A4h. -q | B4h D5q E5q | F#5q. A5e F#5h | E5q F#5e E5e D5q B4q | D5h. -q', 'D | D | Em | A | G | D | A7 | D')), legato=True),
 S('05-kite-weather', 'Kite Weather', ORIG, 'F', (2,4), 116, 'march', 'dizi', 'A B A* B* A*', dict(
  A=P('C5e D5e C5e A4e | G4e A4e C5q | D5e F5e D5e C5e | A4h | C5e D5e F5e D5e | C5e A4e G4q | A4e C5e G4e A4e | F4h', 'F | C | Bb | F | Bb | F C | F C | F'),
  B=P('D5q F5q | D5e C5e A4q | C5q D5q | C5h | A4e C5e D5e F5e | G5e F5e D5q | C5e A4e G4e A4e | F4h', 'Bb | F | F | F | F | Bb | F C | F'))),
 S('06-lotus-lullaby', 'Lotus Lullaby', ORIG, 'C', (3,4), 92, 'arps', 'musicbox', 'A A* A*', dict(
  A=P('E5h G5q | D5h C5q | A4h C5q | G4h. | A4h C5q | D5h E5q | D5q C5q A4q | C5h.', 'C | G | F | G | F | G | F | C')), legato=True),
]
MEXICO = [
 S('01-marigold-overture', 'Marigold Overture', ORIG, 'C', (3,4), 184, 'waltz', 'trumpetas', 'A B A* B* A*', dict(
  A=P('G4q C5q E5q | G5h E5q | F5e E5e D5q B4q | C5h. | E5q G5q C6q | B5h G5q | A5e G5e F5q D5q | C5h.', 'C | C | G7 | C | C | G | G7 | C'),
  B=P('A4q C5q F5q | A5h F5q | G5q E5q C5q | E5h. | D5e E5e F5q D5q | B4h G4q | C5q E5q D5q | C5h.', 'F | F | C | C | G7 | G7 | C G7 | C'))),
 S('02-la-cucaracha', 'La Cucaracha (tune)', 'Traditional Mexican; new verse for this ride', 'F', (3,4), 176, 'waltz', 'trumpetas', 'A B A* B* A*', dict(
  A=P('C4e C4e C4e | F4q A4e C4e C4e C4e | F4q A4h | F4e F4e E4e E4e D4e D4e | C4q. C4e C4e C4e | E4q G4e C4e C4e C4e | E4q G4h | C5e D5e C5e Bb4e A4e G4e | F4q.', 'F | F | F | C7 | C7 | C7 | C7 | F', pickup=1.5),
  B=P('A4q. A4e C5q | A4h F4q | G4q. G4e Bb4q | G4h. | Bb4q. Bb4e D5q | C5h A4q | G4e A4e Bb4q E4q | F4q -h', 'F | F | C7 | C7 | Bb | F | C7 | F', pickup=0)), shift=12),
 S('03-las-mananitas', 'Las Ma\u00f1anitas (tune)', 'Traditional Mexican', 'A', (3,4), 112, 'waltz', 'guitarra', 'A A*', dict(
  A=P('E4e E4e | A4q. A4e G#4e A4e | B4q. G#4e A4e B4e | C#5q. A4e B4e C#5e | D5h D5e D5e | C#5q. B4e A4e G#4e | B4q A4e G#4e A4e B4e | C#5q D5q B4q | A4h C#5q | B4q G#4e G#4e A4e B4e | C#5q A4q C#5q | B4q G#4e G#4e A4e B4e | C#5h A4e A4e | D5q. D5e E5e D5e | C#5q A4e G#4e A4e B4e | C#5q D5q B4q | A4h', 'A | E7 | A | D | A | E7 | A D E7 | A | E7 | A | E7 | A | D | A | A D E7 | A')), pickup=1),
 S('04-papel-picado-polka', 'Papel Picado Polka', ORIG, 'G', (2,4), 126, 'march', 'acordeon', 'A B A* B* A*', dict(
  A=P('D5e G5e F#5e G5e | B5e G5e D5q | C5e E5e D5e C5e | B4q G4q | D5e G5e F#5e G5e | A5e F#5e D5q | E5e D5e C5e A4e | G4h', 'G | G | C | G | G | D7 | D7 | G'),
  B=P('E5e E5e G5e E5e | D5q B4q | C5e C5e E5e C5e | B4q D5q | E5e E5e G5e E5e | D5e B4e G4q | A4e B4e C5e F#4e | G4h', 'C | G | Am | G | C | G | D7 | G'))),
 S('05-axolotl-serenade', 'Axolotl Serenade', ORIG, 'D', (3,4), 100, 'waltz', 'guitarra', 'A B A*', dict(
  A=P('F#5h E5e D5e | A4h. | B4h D5q | C#5h. | E5h D5e C#5e | B4h G4q | A4q C#5q E5q | D5h.', 'D | D | G | A7 | A7 | Em | A7 | D'),
  B=P('G5h F#5e E5e | D5h B4q | F#5h E5e D5e | A4h. | B4q C#5q D5q | E5h G5q | F#5q E5q C#5q | D5h.', 'G | G | D | D | G | A7 | A7 | D')), legato=True),
 S('06-hummingbird-huapango', 'Hummingbird Huapango', ORIG, 'Am', (3,4), 192, 'waltz', 'violines', 'A A B A* B* A*', dict(
  A=P('E5e F5e E5e D5e C5e B4e | A4q C5q E5q | D5e E5e D5e C5e B4e A4e | G#4h. | A4e B4e C5e D5e E5e F5e | E5h C5q | B4e C5e D5e C5e B4e G#4e | A4h.', 'Am | Am | Dm | E7 | Am | Am | E7 | Am'),
  B=P('C5q E5q G5q | G5h E5q | F5q D5q G5q | E5h. | F5q E5q D5q | C5h A4q | B4q C5q G#4q | A4h.', 'C | C | G7 | C | Dm | Am | E7 | Am'))),
]
NORWAY = [
 S('01-fjord-overture', 'Fjord Overture', ORIG, 'G', (4,4), 108, 'march', 'lur', 'A B A* B*', dict(
  A=P('G4q D5q. C5e B4q | A4h D4h | E4q B4q. A4e G4q | A4h. -q | G4q D5q. E5e D5q | G5h E5h | D5q B4q C5q A4q | G4h. -q', 'G | D | Em | D | G | C | G D7 | G'),
  B=P('E5h. D5e C5e | B4q G4q D4h | E5h. F#5e G5e | D5h. -q | C5q E5q G5q E5q | D5q B4q G4h | A4q. B4e C5q F#4q | G4h. -q', 'C | G | C | G | C | G | D7 | G'))),
 S('02-morning-mood', 'Morning Mood', 'Edvard Grieg, 1875', 'E', (6,8), 88, 'hymn', 'flute', 'A A B B A* A*', dict(
  A=P('B4e G#4e F#4e E4e F#4e G#4e | B4e G#4e F#4e E4e F#4s G#4s F#4s G#4s | B4e G#4e B4e C#5e G#4e C#5e | B4e G#4e F#4e E4q.', 'E | E | E | E'),
  B=P('D#5e B#4e A#4e G#4e A#4e B#4e | D#5e B#4e A#4e G#4e A#4s B#4s A#4s B#4s | D#5e B#4e D#5e E#5e B#4e E#5e | D#5e B#4e A#4e G#4q.', 'G# | G# | G# | G#')), legato=True, shift=0),
 S('03-mountain-king-fiddles', 'In the Hall of the Mountain King', 'Edvard Grieg, 1875 (fiddle dance)', 'Bm', (4,4), 152, 'march', 'hardanger', 'A B A* B* A*', KING, shift=12, centre=57),
 S('04-troll-halling', 'Troll Halling', ORIG, 'D', (6,8), 176, 'march', 'hardanger', 'A B A* B* A*', dict(
  A=P('A4e D5e F#5e E5e D5e B4e | A4q F#4e A4q. | B4e D5e B4e A4e F#4e D4e | E4q. A4q. | A4e D5e F#5e E5e D5e B4e | A4q D5e F#5q. | G5e E5e C#5e A4e B4e C#5e | D5h.', 'D | D | G D | A | D | D | A7 | D'),
  B=P('F#5q F#5e G5e F#5e E5e | D5q A4e D5q. | E5q E5e F#5e E5e D5e | C#5q A4e C#5q. | F#5q F#5e G5e F#5e E5e | D5q B4e G4q. | A4e B4e C#5e E5e D5e C#5e | D5h.', 'D | D | A | A | D | G | A7 | D'))),
 S('05-aurora-lullaby', 'Aurora Lullaby', ORIG, 'Em', (3,4), 84, 'arps', 'choir', 'A A* A*', dict(
  A=P('B4h E5q | D5h B4q | C5q B4q A4q | B4h. | G4h B4q | A4h F#4q | G4q F#4q D#4q | E4h.', 'Em | G | Am | G | Em | D | B7 | Em')), legato=True),
 S('06-puffin-polka', 'Puffin Polka', ORIG, 'C', (2,4), 126, 'march', 'acordeon', 'A B A* B* A*', dict(
  A=P('G4e C5e E5e C5e | D5e B4e G4q | A4e D5e F5e D5e | E5q C5q | G4e C5e E5e G5e | A5e F5e D5q | G5e E5e D5e B4e | C5h', 'C | G | Dm | C | C | Dm | C G7 | C'),
  B=P('E5q G5q | F5e E5e D5q | D5q F5q | E5e D5e C5q | E5q G5q | A5e G5e F5q | E5e D5e G4e B4e | C5h', 'C | G7 | G7 | C | C | F | G7 | C'))),
]
ARCADE = [
 S('01-insert-coin', 'Insert Coin', ORIG, 'C', (4,4), 140, 'chip', 'chip', 'A B A* B* A*', dict(
  A=P('C5e E5e G5e C6e B5e G5e E5e G5e | A5q F5q D5h | B4e D5e G5e B5e A5e G5e F5e D5e | E5q C5q G4h | C5e E5e G5e C6e B5e G5e E5e G5e | A5e B5e C6q A5h | G5e F5e E5e D5e F5e E5e D5e B4e | C5h. -q', 'C | Dm | G7 | C | C | F | G7 | C'),
  B=P('A4q C5e A4e E5q D5e C5e | D5q B4e G4e D5h | F4q A4e C5e F5q E5e D5e | E5h. -q | A4q C5e A4e E5q G5e E5e | D5q F5e D5e A5h | G5e E5e C5e E5e D5e B4e G4e B4e | C5h. -q', 'Am | G | F | C | Am | Dm | C G7 | C'))),
 S('02-neon-run', 'Neon Run', ORIG, 'Am', (4,4), 160, 'chip', 'chip', 'A A B A* B* A*', dict(
  A=P('A4e A4e E5e A4e D5e A4e C5e B4e | A4e A4e E5e A4e G5e E5e D5e C5e | F4e F4e C5e F4e A4e F4e C5e A4e | G4e G4e D5e G4e B4e D5e G5q', 'Am | Am | F | G'),
  B=P('E5q. D5e C5q E5q | D5q. C5e B4h | C5q. B4e A4q C5q | B4q G#4q E4h', 'Am | G | F | E7'))),
 S('03-bitling-bounce', 'Bitling Bounce', ORIG, 'F', (2,4), 126, 'chip', 'chip', 'A B A* B* A*', dict(
  A=P('F4e A4e C5e A4e | D5e C5e A4q | Bb4e D5e G4e Bb4e | A4e F4e C4q | F4e A4e C5e F5e | E5e D5e C5q | Bb4e A4e G4e E4e | F4h', 'F | F | Gm | F | F | C | C7 | F'),
  B=P('D5q Bb4q | C5e A4e F4q | G4e Bb4e E4e G4e | A4q C5q | D5q F5q | E5e C5e A4q | G4e A4e Bb4e E4e | F4h', 'Bb | F | C7 | F | Bb | F | C7 | F')), shift=12),
 S('04-guardian-of-level-nine', 'Guardian of Level Nine', ORIG, 'Dm', (4,4), 152, 'chip', 'chip', 'A A B A* B* A*', dict(
  A=P('D4e D4e F4e D4e Ab4e G4e F4e D4e | D4e D4e F4e D4e A4q Bb4q | G4e G4e Bb4e G4e D5e C5e Bb4e G4e | A4q C#5q E5h', 'Dm | Dm | Gm | A7'),
  B=P('F5q. E5e D5q A4q | Bb4q. C5e D5h | E5q. D5e C#5q A4q | D5h. -q', 'Dm | Bb | A7 | Dm')), shift=0),
 S('05-crystal-cavern', 'Crystal Cavern', ORIG, 'Em', (4,4), 104, 'arps', 'chip', 'A A* A*', dict(
  A=P('E5q B4q G4q B4q | D5q A4q F#4q A4q | C5q G4q E4q G4q | B4q F#4q D#4h | E5q G5q F#5q E5q | D5q F#5q A5h | G5e F#5e E5e C5e B4q D#5q | E5h. -q', 'Em | D | C | B7 | Em | D | C B7 | Em'))),
 S('06-bonus-round', 'Bonus Round', ORIG, 'G', (4,4), 172, 'chip', 'chip', 'A B A* B* A*', dict(
  A=P('G5e D5e B4e D5e G5e B5e A5e G5e | E5e C5e G4e C5e E5e G5e F#5e E5e | D5e F#5e A5e F#5e C6e A5e F#5e D5e | G5q B5q G5h', 'G | C | D7 | G'),
  B=P('B4q D5q E5q D5q | C5e D5e E5e C5e G4h | A4q C5q D5q C5q | B4e C5e D5e B4e G4h', 'G | C | D7 | G'))),
 S('07-high-score', 'High Score', ORIG, 'D', (4,4), 120, 'chip', 'chip', 'A A* A*', dict(
  A=P('D5h F#5q A5q | B5q. A5e F#5h | G5h E5q C#5q | D5q E5q F#5h | D5h F#5q A5q | D6q. C#6e B5h | A5q G5q E5q C#5q | D5h. -q', 'D | Bm | A7 | D | D | G | A7 | D'))),
]
WORLDS = dict(christmas=CHRISTMAS, china=CHINA, mexico=MEXICO, norway=NORWAY, arcade=ARCADE)
