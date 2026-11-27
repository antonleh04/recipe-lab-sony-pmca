#!/usr/bin/env bash
# Renders a ColorChecker-like chart and a grey ramp (-6 .. +5 stops) through the camera's Still curve and every film
# stock in IspProfiles.FILMS, with the app's own curve and matrix code, into a PNG — for tuning a stock between camera
# tests. It shows the stock's curve and colour only: not the white balance shift, the Creative Style or the camera's
# own processing, so it is a sketch of the look, not the JPEG.
#
#   tools/look-preview.sh [out.png]        # default out/looks.png
set -euo pipefail
cd "$(dirname "$0")/.."
OUT="${1:-out/looks.png}"
if [ -n "${JAVA_HOME:-}" ]; then JAVA="$JAVA_HOME/bin"; else JAVA="$(dirname "$(command -v javac)")"; fi
rm -rf out/look-preview && mkdir -p out/look-preview "$(dirname "$OUT")"
"$JAVA/javac" -encoding UTF-8 -d out/look-preview src/com/voxivoid/recipelab/IspProfiles.java \
  src/com/voxivoid/recipelab/Lang.java src/com/voxivoid/recipelab/TextEn.java tools/look-preview/LookPreview.java
"$JAVA/java" -Djava.awt.headless=true -cp out/look-preview com.voxivoid.recipelab.LookPreview "$OUT"
echo "$OUT"
