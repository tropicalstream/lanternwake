"""Public-domain melodies (and one original overture) with harmony. See anthems.py for the notation."""
SONGS = [
 dict(file='01-lanternwake-overture', title='Lanternwake Overture', by='Original for this ride', key='C', meter=(4,4), bpm=116, style='march', sound='brass', pickup=1, form=['A','B','A*','B*','A*'], parts=dict(
  A=dict(m='G4e. C5s | E5q E5e. D5s C5q G4q | A4q. B4e C5h | D5q D5e. E5s F5q D5q | E5h. G4e. C5s | E5q E5e. F5s G5q E5q | F5q. E5e D5h | B4q C5q D5e. C5s B4q | C5h.',
         c='C | F | G7 | C | C | Dm | G7 | C'),
  B=dict(m='E5e. E5s | A4q A4e. B4s C5q E5q | E5q. D5e B4h | G4q G4e. A4s B4q D5q | D5q. C5e G4q C5e. D5s | F5q F5e. E5s D5q A4q | E5q E5e. D5s C5q G4q | A4q D5q B4q G4q | C5h.',
         c='Am | Em | G7 | C | Dm | C | D7 G7 | C'))),
 dict(file='02-ode-to-joy', title='Ode to Joy', by='Ludwig van Beethoven, 1824', key='D', meter=(4,4), bpm=126, style='march', sound='brass', form=['A','B','A*','B*'], shift=12, centre=57, parts=dict(
  A=dict(m='F#4q F#4q G4q A4q | A4q G4q F#4q E4q | D4q D4q E4q F#4q | F#4q. E4e E4h | F#4q F#4q G4q A4q | A4q G4q F#4q E4q | D4q D4q E4q F#4q | E4q. D4e D4h',
         c='D | D A7 | D | D A | D | D A7 | D | A7 D'),
  B=dict(m='E4q E4q F#4q D4q | E4q F#4e G4e F#4q D4q | E4q F#4e G4e F#4q E4q | D4q E4q A3h | F#4q F#4q G4q A4q | A4q G4q F#4q E4q | D4q D4q E4q F#4q | E4q. D4e D4h',
         c='A7 D | A7 D | A7 B7 | Em A7 | D | D A7 | D | A7 D'))),
 dict(file='03-see-the-conquering-hero', title='See, the Conqu\'ring Hero Comes', by='George Frideric Handel, 1747', key='D', meter=(4,4), bpm=138, style='baroque', sound='trumpet', form=['A','B','A*'], parts=dict(
  A=dict(m='A5h F#5q. G5e | A5h D5h | E5e F#5e G5e A5e G5q F#5q | E5w | F#5e G5e A5e B5e A5q A5q | D6h A5h | G5q F#5e E5e E5q. D5e | D5w',
         c='D | D | A7 | A | D | D | G A7 | D'),
  B=dict(m='F#5e E5e F#5e G5e F#5q F#5q | E5h D5h | G5q F#5q E5q D5q | C#5w | D5e C#5e D5e E5e D5q D5q | B5h G#5h | A5q B5e A5e G#5q. A5e | A5w',
         c='Bm | A Bm | Em Bm | F#7 | Bm | E7 | A E7 | A'))),
 dict(file='04-battle-hymn', title='Battle Hymn of the Republic (tune)', by='Traditional American, 1850s', key='C', meter=(4,4), bpm=104, style='march', sound='brass', form=['A','B','A*','B*'], shift=12, centre=57, parts=dict(
  A=dict(pickup=.25, m='G4s | G4e. G4s G4e. F4s E4e. G4s C5e. D5s | E5e. E5s E5e. D5s C5q C5e. B4s | A4e. A4s A4e. B4s C5e. B4s C5e. A4s | G4e. A4s G4e. E4s G4q G4e. G4s | G4e. G4s G4e. F4s E4e. G4s C5e. D5s | E5e. E5s E5e. D5s C5q C5q | D5q D5q C5q B4q | C5h. -e.',
         c='C | C | F | C | C | Am | F G7 | C'),
  B=dict(m='G4q. F4e E4e. G4s C5e. D5s | E5h C5h | A4q. B4e C5e. B4s C5e. A4s | G4h E4h | G4q. F4e E4e. G4s C5e. D5s | E5h C5q C5q | D5q D5q C5q B4q | C5h. -q',
         c='C | C | F | C | C | Am | F G7 | C'))),
 dict(file='05-star-spangled-banner', title='The Star-Spangled Banner (tune)', by='John Stafford Smith, c. 1773', key='C', meter=(3,4), bpm=100, style='hymn', sound='brass', pickup=1, legato=True, form=['A','B*'], parts=dict(
  A=dict(m='G4e. E4s | C4q E4q G4q | C5h E5e. D5s | C5q E4q F#4q | G4h G4e G4e | E5q. D5e C5q | B4h A4e. B4s | C5q C5q G4q | E4q C4q G4e. E4s | C4q E4q G4q | C5h E5e. D5s | C5q E4q F#4q | G4h G4e G4e | E5q. D5e C5q | B4h A4e. B4s | C5q C5q G4q | E4q C4q',
         c='C | C | Am Am D7 | G | C | G7 | C | C | C | C | Am Am D7 | G | C | G7 | C | C'),
  B=dict(m='E5e E5e | E5q F5q G5q | G5h F5e E5e | D5q E5q F5q | F5h F5q | E5q. D5e C5q | B4h A4e. B4s | C5q E4q F#4q | G4h G4q | C5q C5q C5e B4e | A4q A4q A4q | D5q F5e E5e D5e C5e | C5q B4q G4e G4e | C5q. D5e E5e F5e | G5h C5e D5e | E5q. F5e D5q | C5h',
         c='C | C | G7 | G7 | C | G | Am Am D7 | G | C | F | Dm | G7 | C | C | C C G7 | C'))),
 dict(file='06-william-tell', title='William Tell: Finale', by='Gioachino Rossini, 1829', key='E', meter=(2,4), bpm=140, style='gallop', sound='trumpet', pickup=.5, centre=59, form=['A','A','C','A*','C*','A*'], parts=dict(
  A=dict(m='B4s B4s | B4e B4s B4s B4e B4s B4s | E5e F#5e G#5e B4s B4s | B4e B4s B4s B4e B4s B4s | E5e G#5s G#5s F#5e D#5e | B4e B4s B4s B4e B4s B4s | E5e F#5e G#5e E5s G#5s | B5q. A5s G#5s | F#5s E5s D#5s F#5s E5e',
         c='E | E | E | E B7 | E | E | E | B7 E'),
  C=dict(m='B4e | E5e. E5s G#5e E5e | B5q G#5q | F#5e. F#5s A5e F#5e | D#5q B4q | E5e. E5s G#5e E5e | B5q E5q | F#5e A5e G#5e F#5e | E5q -e',
         c='E | E | B7 | B7 | E | E | B7 | E'))),
 dict(file='07-galop-infernal', title='Galop Infernal (Can-can)', by='Jacques Offenbach, 1858', key='C', meter=(2,4), bpm=144, style='gallop', sound='piccolo', form=['A','D','A*','D*','A*'], parts=dict(
  A=dict(m='C5h | D5e F5e E5e D5e | G5q G5q | G5e A5e E5e F5e | D5q D5q | D5e F5e E5e D5e | C5e C6e B5e A5e | G5e F5e E5e D5e | C5h | D5e F5e E5e D5e | G5q G5q | G5e A5e E5e F5e | D5q D5q | D5e F5e E5e D5e | C5e G5e D5e E5e | C5q -q',
         c='C | G7 | C | C | G7 | G7 | C | G7 | C | G7 | C | C | G7 | G7 | C G7 | C'),
  D=dict(m='G4e. G4s C5e E5e | G5q E5q | F5e. F5s D5e B4e | C5q G4q | G4e. G4s C5e E5e | G5q E5q | F5e D5e B4e D5e | C5q -q',
         c='C | C | G7 | C | C | C | G7 | C'))),
 dict(file='08-god-save-the-king', title='God Save the King (tune)', by='Traditional, 1744', key='G', meter=(3,4), bpm=96, style='hymn', sound='organ', legato=True, form=['A','A*'], parts=dict(
  A=dict(m='G4q G4q A4q | F#4q. G4e A4q | B4q B4q C5q | B4q. A4e G4q | A4q G4q F#4q | G4h. | D5q D5q D5q | D5q. C5e B4q | C5q C5q C5q | C5q. B4e A4q | B4q C5e B4e A4e G4e | B4q. C5e D5q | E5e C5e B4q A4q | G4h.',
         c='G | D7 | G G C | G | Am G D7 | G | G | G | D7 | D7 | G | G | C G D7 | G'))),
 dict(file='09-jupiter-hymn', title='Jupiter: The Big Tune', by='Gustav Holst, 1916', key='C', meter=(3,4), bpm=92, style='hymn', sound='strings', legato=True, pickup=1, shift=0, form=['A','B','A*'], parts=dict(
  A=dict(m='E4e G4e | A4q. C5e B4e. G4s | C5e D5e C5q B4q | A4e B4e A4q G4q | E4h E4e G4e | A4q. C5e B4e. G4s | C5e D5e E5q E5q | E5e D5e C5q D5q | C5h',
         c='F G | Am Am G | F F C | Am | F G | Am C C | G | C'),
  B=dict(m='G5e E5e | D5q D5q C5e E5e | D5q G4q G5e E5e | D5q D5q E5e G5e | A5h A5e B5e | C6q B5q A5q | G5q C6q E5q | D5e C5e D5q E5q | G5h',
         c='G | G | G G C | F | F G F | C Am C | G | G'))),
 dict(file='10-o-canada', title='O Canada (tune)', by='Calixa Lavallée, 1880', key='F', meter=(4,4), bpm=100, style='hymn', sound='brass', legato=True, form=['A','B','C*'], centre=58, parts=dict(
  A=dict(m='A4h C5q. C5e | F4h. G4q | A4q Bb4q C5q D5q | G4h. -q | A4h B4q. B4e | C5h. D5q | E5q E5q D5q D5q | C5h. -q',
         c='F | Dm | F Bb | C | F G7 | C | C G7 | C', pickup=0),
  B=dict(pickup=1, m='G4e. A4s | Bb4q. A4e G4q A4e. Bb4s | C5q. Bb4e A4q Bb4e. C5s | D5q C5q Bb4q A4q | G4h. G4e. A4s | Bb4q. A4e G4q A4e. Bb4s | C5q. Bb4e A4q A4q | G4q C5q C5e B4e A4e B4e | C5h.',
         c='C7 | F | Bb F | C | C7 | F | C G7 | C'),
  C=dict(m='A4h C5q. C5e | F4h. -q | Bb4h D5q. D5e | G4h. -q | C5h C#5q. C#5e | D5q Bb4q A4q G4q | F4h G4h | A4h. -q | C5h F5q. F5e | D5q Bb4q A4q G4q | C5h E4h | F4h. -q',
         c='F | Dm | Bb Gm | C | F A7 | Bb Gm | F C | F | F | Bb Gm | C7 | F'))),
 dict(file='11-america-the-beautiful', title='America the Beautiful (tune)', by='Samuel A. Ward, 1882', key='C', meter=(4,4), bpm=104, style='hymn', sound='strings', legato=True, pickup=1, form=['A','A*'], shift=0, parts=dict(
  A=dict(m='G4q | G4q. E4e E4q G4q | G4q. D4e D4q E4q | F4q G4q A4q B4q | G4h. G4q | G4q. E4e E4q G4q | G4q. D4e D4q D5q | C#5q D5q E5q A4q | D5h. G4q | E5q. E5e D5q C5q | C5q. B4e B4q C5q | D5q B4q A4q G4q | C5h. C5q | C5q. A4e A4q C5q | C5q. G4e G4q G4q | A4q C5q G4q D5q | C5h.',
         c='C | G7 | G7 | C | C | G | A7 | G7 | C | G7 | G7 | C | F | C | F G7 | C'))),
 dict(file='12-yankee-doodle', title='Yankee Doodle', by='Traditional, 18th century', key='G', meter=(2,4), bpm=112, style='march', sound='piccolo', form=['A','B','A*','B*'], shift=12, parts=dict(
  A=dict(m='G4e G4e A4e B4e | G4e B4e A4e D4e | G4e G4e A4e B4e | G4q F#4q | G4e G4e A4e B4e | C5e B4e A4e G4e | F#4e D4e E4e F#4e | G4q G4q',
         c='G | G D7 | G | G D7 | G | C | D7 | G'),
  B=dict(m='E4e. F#4s E4e D4e | E4e F#4e G4q | D4e. E4s D4e C4e | B3q D4q | E4e. F#4s E4e D4e | E4e F#4e G4e E4e | D4e G4e F#4e A4e | G4q G4q',
         c='C | C | G | G | C | C | G D7 | G'))),
 dict(file='13-when-the-saints', title='When the Saints Go Marching In', by='Traditional', key='C', meter=(4,4), bpm=168, style='march', sound='brass', pickup=3, form=['A','A*'], shift=12, pulse=1, parts=dict(
  A=dict(m='C4q E4q F4q | G4w | -q C4q E4q F4q | G4w | -q C4q E4q F4q | G4h E4h | C4h E4h | D4w | -q E4q E4q D4q | C4h. E4q | G4q G4q F4h | F4h E4q F4q | G4h E4h | C4h D4h | C4w | C4q',
         c='C | C | C | C | C | C | G7 | G7 | C | C7 | F | C | C G7 | C | C'))),
 dict(file='14-auld-lang-syne', title='Auld Lang Syne', by='Traditional Scottish, 1788', key='F', meter=(4,4), bpm=104, style='hymn', sound='calliope', pickup=1, form=['A','A*'], shift=12, parts=dict(
  A=dict(m='C4q | F4q. F4e F4q A4q | G4q. F4e G4q A4e G4e | F4q. F4e A4q C5q | D5h. D5q | C5q. A4e A4q F4q | G4q. F4e G4q A4e G4e | F4q. D4e D4q C4q | F4h. D5q | C5q. A4e A4q F4q | G4q. F4e G4q D5q | C5q. A4e A4q C5q | D5h. D5q | C5q. A4e A4q F4q | G4q. F4e G4q A4e G4e | F4q. D4e D4q C4q | F4h.',
         c='F | C7 | F | Bb | F | C7 | Bb C7 | F | F | C7 | F | Bb | F | C7 | Bb C7 | F'))),
 dict(file='15-joy-to-the-world', title='Joy to the World (tune)', by='Lowell Mason after Handel, 1839', key='D', meter=(2,4), bpm=88, style='baroque', sound='trumpet', form=['A','A*'], shift=0, pulse=1, parts=dict(
  A=dict(m='D5q C#5e. B4s | A4q. G4e | F#4q E4q | D4q. A4e | B4q. B4e | C#5q. C#5e | D5q. D5e | D5e C#5e B4e A4e | A4e. G4s F#4e D5e | D5e C#5e B4e A4e | A4e. G4s F#4e F#4e | F#4e F#4e F#4e F#4s G4s | A4q. G4s F#4s | E4e E4e E4e E4s F#4s | G4q. F#4s E4s | D4e D5q B4e | A4e. G4s F#4e G4e | F#4q E4q | D4h | -h',
         c='D | D | D A7 | D | G | A | D | D | D | D | D | D | D | A7 | A7 | D G | D | D A7 | D | D'))),
 dict(file='16-hark-the-herald', title='Hark! The Herald (tune)', by='Felix Mendelssohn, 1840', key='G', meter=(4,4), bpm=116, style='baroque', sound='organ', form=['A','A*'], parts=dict(
  A=dict(m='D4q G4q G4q. F#4e | G4q B4q B4q A4q | D5q D5q D5q. C5e | B4q A4q B4h | D4q G4q G4q. F#4e | G4q B4q B4q A4q | D5q A4q A4q. F#4e | F#4q E4q D4h | D5q D5q D5q G4q | C5q B4q B4q A4q | D5q D5q D5q G4q | C5q B4q B4q A4q | E5q E5q E5q D5q | C5q B4q C5h | A4q B4e C5e D5q. G4e | G4q A4q B4h | E5q. E5e E5q D5q | C5q B4q C5h | A4q B4e C5e D5q. G4e | G4q A4q G4h',
         c='G | G | G | D7 G | G | G | D A7 | A7 D | G | C G | G | C G | C | Am | D7 G | D7 G | C | Am | D7 G | D7 G'))),
 dict(file='17-adeste-fideles', title='Adeste Fideles', by='John Francis Wade, 1744', key='G', meter=(4,4), bpm=112, style='hymn', sound='choir', legato=True, pickup=1, form=['A','B*'], parts=dict(
  A=dict(m='G4q | G4h D4q G4q | A4h D4h | B4q A4q B4q C5q | B4h A4q G4q | G4h F#4q E4q | F#4q G4q A4q B4q | F#4h E4q. D4e | D4h. -q | D5h C5q B4q | C5h B4h | A4q B4q G4q A4q | F#4q. E4e D4q',
         c='G | D | G | G D | Em A7 | D G | D A7 | D | G | D7 G | D7 G | D'),
  B=dict(m='G4q | G4q F#4q G4q A4q | G4h D4q B4q | B4q A4q B4q C5q | B4h A4q B4q | C5q B4q A4q G4q | F#4h G4q C5q | B4h A4q. G4e | G4h.',
         c='G D7 | G | G D7 | G D | Am G | D7 C | G D7 | G'))),
 dict(file='18-simple-gifts', title='Simple Gifts (tune)', by='Joseph Brackett, 1848', key='F', meter=(4,4), bpm=108, style='march', sound='flute', pickup=1, form=['A','B','A*','B*'], shift=12, parts=dict(
  A=dict(m='C4e C4e | F4q F4e G4e A4e F4e A4e Bb4e | C5q C5e Bb4e A4q G4e F4e | G4q G4q G4q F4q | G4e A4e G4e E4e C4q C4q | F4e E4e F4e G4e A4q G4e G4e | A4q Bb4q C5q. C5e | G4q G4e A4e G4q F4e F4e | F4h.',
         c='F | F | C | C | F | F | C7 | F'),
  B=dict(m='-q | C5h A4q. G4e | A4e Bb4e A4e G4e F4q. G4e | A4q A4e Bb4e A4q G4e F4e | G4q G4e A4e G4q C4q | F4h F4q. G4e | A4e G4e A4e Bb4e C5q Bb4e A4e | G4q G4q A4q G4e F4e | F4h.',
         c='F | F | F | C | F | F | C7 | F'))),
 dict(file='19-good-king-wenceslas', title='Good King Wenceslas (tune)', by='Tempus Adest Floridum, 1582', key='G', meter=(4,4), bpm=132, style='march', sound='calliope', form=['A','A*'], shift=12, parts=dict(
  A=dict(m='G4q G4q G4q A4q | G4q G4q D4h | E4q D4q E4q F#4q | G4h G4h | G4q G4q G4q A4q | G4q G4q D4h | E4q D4q E4q F#4q | G4h G4h | D5q C5q B4q A4q | B4q A4q G4h | E4q D4q E4q F#4q | G4h G4h | D4q D4q E4q F#4q | G4q G4q A4h | D5q C5q B4q A4q | G4h C5h | G4w | -w',
         c='G | G | C D7 | G | G | G | C D7 | G | G | G | C D7 | G | G D7 | G D | G D | C | G | G'))),
]
