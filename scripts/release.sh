#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK}"
keydir=${SKYDROID_KEY_DIR:-"$HOME/.local/share/skydroid"}
export SKYDROID_STORE="$keydir/release.p12"
test -r "$keydir/password" && test -r "$SKYDROID_STORE" || {
    echo "Missing signing files in $keydir" >&2
    exit 1
}
SKYDROID_PASSWORD=$(cat "$keydir/password")
export SKYDROID_PASSWORD
node --test tests/*.test.mjs
./gradlew testDebugUnitTest lintRelease assembleRelease
out=app/build/outputs/apk/release
apk="$out/app-release.apk"
tools="$ANDROID_HOME/build-tools/37.0.0"
"$tools/zipalign" -c -P 16 4 "$apk"
"$tools/apksigner" verify --verbose --print-certs "$apk"
cd "$out"
cp app-release.apk skydroid.apk
shasum -a 256 skydroid.apk > skydroid.apk.sha256
shasum -a 256 -c skydroid.apk.sha256
