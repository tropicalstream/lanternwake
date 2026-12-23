#!/bin/bash
# Films trailer/shots.txt with the app's own renderer.   trailer.sh still [name,name]   makes contact sheets;   trailer.sh film [name,name]   films
cd "$(dirname "$0")/.." || exit 1; R="$PWD"; O="$R/out/trailer"; mkdir -p "$O"; A=${FILM_ANGLE:-$(ls -d ~/.cache/puppeteer/chrome-headless-shell/*/chrome-headless-shell-mac-arm64 | tail -1)}
[ "$R/out/pen.jar" -nt tools/pen/lampblack/Pen.java ] || { javac --release 17 -d "$R/out/pen" tools/pen/lampblack/Pen.java && jar cf "$R/out/pen.jar" -C "$R/out/pen" .; }
LOG=$(./gradlew --offline -q filmPath -Pfilm=1 2>&1) || { echo "$LOG" | grep -E '^e:|rror|wrong' | sed 's/file:.*lanternwake.//' | head -20; exit 1; }
CP=$(echo "$LOG" | sed -n 's/^FILMPATH=//p'); J() { java -Xmx1200m -cp "$CP" -Dfilm.root="$R" -Dfilm.out="$O" -Dfilm.angle="$A" "$@" org.junit.runner.JUnitCore com.rayneo.lanternwake.Trailer 2>&1 | grep -E 'SHOT|BAND|rror|xception|at com.rayneo' | head -40; }
S=(); [ "$1" = still ] && S=(-Dfilm.mode=still -Dfilm.w=640 -Dfilm.h=360)
if [ "$1" = score ]; then J -Dfilm.band=1 -Dfilm.w=64 -Dfilm.h=36; elif [ -n "$2" ]; then J "${S[@]}" -Dfilm.part=0/1 -Dfilm.only="$2"; else [ "$1" = film ] && J -Dfilm.band=1 -Dfilm.w=64 -Dfilm.h=36 & for i in 0 1 2; do J "${S[@]}" -Dfilm.part=$i/3 & done; wait; fi
