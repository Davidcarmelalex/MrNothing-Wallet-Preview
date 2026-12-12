#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_SDK_ROOT:?Set ANDROID_SDK_ROOT to a local Android SDK}"
bt="$ANDROID_SDK_ROOT/build-tools/35.0.0"
jar="$ANDROID_SDK_ROOT/platforms/android-35/android.jar"
out="${1:-$PWD/out}"
mkdir -p "$out"
out=$(cd "$out" && pwd)
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/gen" "$tmp/classes" "$tmp/dex"
"$bt/aapt2" compile --dir res -o "$tmp/res.zip"
"$bt/aapt2" link -I "$jar" --manifest AndroidManifest.xml --java "$tmp/gen" -o "$tmp/base.apk" "$tmp/res.zip"
mapfile -t java_files < <(find src "$tmp/gen" -type f -name '*.java' | sort)
javac --release 8 -cp "$jar" -d "$tmp/classes" "${java_files[@]}"
jar cf "$tmp/classes.jar" -C "$tmp/classes" .
"$bt/d8" --min-api 26 --lib "$jar" --output "$tmp/dex" "$tmp/classes.jar"
zip -qj "$tmp/base.apk" "$tmp/dex/classes.dex"
"$bt/zipalign" -f 4 "$tmp/base.apk" "$out/mrnothing-wallet-qa-unsigned.apk"
"$bt/zipalign" -c 4 "$out/mrnothing-wallet-qa-unsigned.apk"
echo "Unsigned QA APK: $out/mrnothing-wallet-qa-unsigned.apk"
