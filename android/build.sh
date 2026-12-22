#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${JAVA_HOME:?Set JAVA_HOME to JDK 21}"
: "${ANDROID_HOME:?Set ANDROID_HOME}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/build-tools/${BUILD_TOOLS:-35.0.0}:$PATH"
sdk="$ANDROID_HOME/platforms/android-36/android.jar"
d=$(mktemp -d "${TMPDIR:-/tmp}/eye-build.XXXXXXXX")
trap 'rm -rf "$d"' EXIT
mkdir -p "$d/bin" "$d/dex" "$d/tests" out
(cd .. && python3 android/pack.py "$d/assets")
cp ../LICENSE ../ASSETS.md ../assets/audio/qwen-approved/preview.wav "$d/assets/"
javac --release 8 -Xlint:-options -encoding UTF-8 -d "$d/tests" src/Routine.java src/SoundBank.java tests/*.java
java -ea -cp "$d/tests" studio.zolicat.eyes.RoutineTest "$d/assets/voice.bin"
aapt2 compile --dir res -o "$d/res.zip"
aapt2 link --manifest AndroidManifest.xml -I "$sdk" -A "$d/assets" -0 wav -o "$d/base.apk" --java "$d/gen" "$d/res.zip"
javac --release 8 -Xlint:-options -encoding UTF-8 -classpath "$sdk" -d "$d/bin" src/*.java "$d/gen/studio/zolicat/eyes/R.java"
jar cf "$d/app.jar" -C "$d/bin" .
d8 --release --min-api 26 --lib "$sdk" --output "$d/dex" "$d/app.jar"
(cd "$d/dex" && zip -0q "$d/base.apk" classes.dex)
zipalign -P 16 -f 4 "$d/base.apk" "$d/ready.apk"
if [[ -z "${EYES_STORE:-}" ]]; then
    cp "$d/ready.apk" out/EyeExercise-unsigned.apk
    echo 'Unsigned APK created. Provide EYES_STORE and EYES_PASSWORD_FILE for a signed release.'
    exit 0
fi
: "${EYES_PASSWORD_FILE:?Set EYES_PASSWORD_FILE to a local password file}"
apk="out/EyeExercise-1.0.0.apk"
apksigner sign --ks "$EYES_STORE" --ks-pass "file:$EYES_PASSWORD_FILE" --v4-signing-enabled false --out "$apk" "$d/ready.apk"
apksigner verify --verbose "$apk"
zipalign -c -P 16 4 "$apk"
shasum -a 256 "$apk"
