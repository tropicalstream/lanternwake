#!/bin/bash
# Pictures from the app's own renderer, made on this Mac.   look.sh NAME "shot; shot; ..." [columns]    or   look.sh NAME --film "take; take; ..."
# shot: label ride(0-2) metres seat(0-6) yaw pitch song(0-) seconds [key=value ...]      take: ride metres seat yaw pitch song seconds [turn=radians] [hop=seconds] [key=value ...]
cd "$(dirname "$0")/.."; A=${FILM_ANGLE:-$(ls -d ~/.cache/puppeteer/chrome-headless-shell/*/chrome-headless-shell-mac-arm64 | tail -1)}; O="$PWD/out"; mkdir -p "$O"; N="$1"
[ "$O/pen.jar" -nt tools/pen/lampblack/Pen.java ] || { javac --release 17 -d "$O/pen" tools/pen/lampblack/Pen.java && jar cf "$O/pen.jar" -C "$O/pen" .; }
if [ "$2" = "--film" ]; then K=(-Dfilm.roll="$3" --tests '*Camera.roll'); else K=(-Dfilm.shots="$2" -Dfilm.cols="${3:-3}" --tests '*Camera.stills'); fi
./gradlew --offline testDebugUnitTest -Pfilm=1 "${K[@]}" -Dfilm.name="$N" -Dfilm.out="$O" -Dfilm.angle="$A" ${FILM_W:+-Dfilm.w=$FILM_W} ${FILM_H:+-Dfilm.h=$FILM_H} ${FILM_BOTH:+-Dfilm.both=1} 2>&1 | grep -E "CAMERA|STILL|ROLL|^e:|rror|Exception|FAILED|at com.rayneo" | sed 's/file:.*lanternwake.//' | cut -c1-240 | head -"${LINES_MAX:-30}"
