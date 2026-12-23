# Lanternwake

Nine original dark rides for the RayNeo X3 Pro AR glasses, played by clockwork toys that move to MIDI music. Every bell, drum and jaw lands on its note. It runs offline and uses no camera, microphone or account.

[![Watch the trailer](media/trailer.jpg)](https://github.com/tropicalstream/lanternwake/releases/latest/download/Lanternwake-trailer.mp4)

**[Watch the trailer](https://github.com/tropicalstream/lanternwake/releases/latest/download/Lanternwake-trailer.mp4)** (1080p60, 82 MB) or the [small version](media/Lanternwake-trailer.mp4) · **[Download the app](https://github.com/tropicalstream/lanternwake/releases/latest/download/Lanternwake.apk)**

## Install

1. Turn on ADB on the glasses and connect them by USB.
2. Download `Lanternwake.apk` from the [latest release](https://github.com/tropicalstream/lanternwake/releases/latest).
3. Run `adb install -r Lanternwake.apk`, then open Lanternwake from the launcher.

## The rides

![Nine rides](media/rides.jpg)

| Ride | What you pass |
| --- | --- |
| The Clockwork Orchard (leaf boat) | Tulip bells, beetle drummers, parasols and waltzing snails, shutter street, acorn choir, moth loom, water organ, fox carousel |
| The Brine Lantern Company (longboat) | Otter capstan gang, barrel crabs, tide slide, octopus organist, lantern galleon, heron signals, lighthouse, whale choir, bassline serpent, jelly lanterns |
| The Comet Mail (star train) | Owl post office, grand orrery, cloud brass, star puppets, keyboard bridge, firework fanfare, last delivery |
| The Sleepless House (runaway bed) | Pumpkin glee club, umbrella bats, watchful gallery, knitting spiders, restless nursery, hall of clocks, rib-bone xylophone, goodnight garden, and four mild jump scares |
| The Midwinter Workshop (sleigh) | Christmas: snowfolk carollers, toy guard, gingerbread lane, bell fir, skating penguins, parcels |
| The Lantern River (river boat) | A festival night in China: silk lanterns, panda drum terrace, lotus orchestra, river dragon, pagoda chimes, moon bridge and rabbit, kites, floating wishes |
| The Marigold Canal (flower boat) | A fiesta in Mexico: paper banners, hummingbird garden, armadillo band, swirling dancers, axolotl choir, star piñatas, marigold arches and monarchs |
| The Fjord of Small Trolls (longboat) | A northern night in Norway: puffin polka, hare fiddlers, troll drummers, moose horns, waterfall, stave church, runestones, northern lights |
| Pixel Arcadia (game pad) | An arcade that never was: cabinet row, bitlings, equaliser canyon, bumper garden, joysticks, Byte Wyrm, high-score plaza |

Fireflies follow every ride and brighten with the bells.

## Controls (right temple)

| Gesture | Result |
| --- | --- |
| Slide | Change seat: Figurehead, Front row, Left side, Right side, Back row, Lantern mast, The boat behind |
| Turn your head | Look all the way round |
| Tap | Ring the bell and make this direction forward |
| Double tap | Open or close settings |

In settings: slide to choose, tap to take hold, slide to change, tap to set. The left temple is left to the system volume.

## Music

The tunes are traditional, in the public domain, or original to these rides, in new arrangements made for them. There are no lyrics. 64 MIDI files are in `app/src/main/assets/midi`, in seven lists. The app changes lists when you change rides, and remembers where you left each one. Music in settings shows the list for the ride you are on.

| List | Rides | Songs |
| --- | --- | --- |
| `anthems` | Orchard, Brine, Comet | 19 |
| `haunt` | Sleepless House | 10 |
| `christmas` | Midwinter Workshop | 10: nine traditional or public-domain carols, one original |
| `china` | Lantern River | 6: *Mo Li Hua* and five originals |
| `mexico` | Marigold Canal | 6: *La Cucaracha*, *Las Mañanitas* and four originals |
| `norway` | Fjord of Small Trolls | 6: two by Grieg and four originals |
| `arcade` | Pixel Arcadia | 7 original chiptunes |

`tools/songbook.py`, `hauntbook.py` and `worldbook.py` hold the notes, `tools/anthems.py` writes the files and `midi/lists.tsv`.

To add your own `.mid` files, then pick them under Music in settings. Use `midi/` for the anthem rides, or `midi/<list>/` for any other:

    adb push yourmarch.mid /sdcard/Android/data/com.rayneo.lanternwake/files/midi/
    adb push yourspookytune.mid /sdcard/Android/data/com.rayneo.lanternwake/files/midi/haunted/
    adb push yourcarol.mid /sdcard/Android/data/com.rayneo.lanternwake/files/midi/christmas/

## How the sync works

`Midi.kt` turns a file into parts (lead, harmony, bass, descant, sparkle, timpani, drums). Each figure owns some of those notes. A file without a part lends that figure the nearest one. `Synth.kt` plays the notes to the sample; `Speaker.kt` asks Android which sample is being heard; every joint is a function of that time. Figures start their swing early so that they land on the note. For Bluetooth speakers, set Speaker delay in settings.

## Jump scares

A scare is armed as the bed passes a point, then waits for the next bar line (or beat, in a slow tune), so it lands with the music. The lights and band sink for a moment first. Nothing flashes. Settings has Jump scares: Off or Mild.

## The water

`Stage.kt` draws the scene a second time upside down into a small picture, and the water breaks that up with drifting ripples. Close to the boat you look into the water and see lamplight netting; further off it turns to mirror. The boat leaves a wake, the slide turns to white water, and the banks are wet at the edge.

## Build and check

The build needs RayNeo's Mercury Android SDK, which is not included here because it is not ours to share. Get it from RayNeo's developer site and put `MercuryAndroidSDK-v0.2.2-20250717110238_48b655b3.aar` in `app/libs/`. Then set `sdk.dir` in `local.properties`, as for any Android project.

| Command | What it does |
| --- | --- |
| `./gradlew assembleRelease` | Builds the optimised app for the glasses: `app/build/outputs/apk/release/Lanternwake-release.apk`. Use this one: a debug build runs the band so slowly that the sound stutters |
| `./gradlew testDebugUnitTest` | Checks songs, sync, gestures and a full nine-ride tour |
| `blender -b --factory-startup -P tools/forge.py` | Models the toys again |
| `python3 tools/anthems.py` | Writes the MIDI files again |
| `tools/trailer.sh film`, then `python3 tools/trailer_mix.py` | Films `trailer/shots.txt` to `trailer/trailer.mid` and makes the trailer |
| `tools/look.sh` | Pictures and film from the app's own renderer on a Mac |

To jump to any scene: `adb shell am start -n com.rayneo.lanternwake/.MainActivity --ei ride 1 --ef at 70 --ei seat 5`

`adb logcat -s Lanternwake` prints the frame rate, the share of one core the band uses, and the number of sound gaps every three seconds. On the X3 Pro (2026-12-22): 57 to 60 frames a second, band 13 to 24%, no gaps in a 50-second uninterrupted ride while the screen was being recorded. The gap count starts again whenever the app is paused.

With the reflecting water and The Sleepless House (not recording): 60 frames a second in eight scenes, up to 169,000 triangles, band 11 to 21%, no gaps. Loading takes about 5 seconds.

With all nine rides (not recording): 60 frames a second in ten scenes from the five later tours, up to 169,000 triangles, band 13 to 25%, no gaps. Loading takes about 5.5 seconds.
