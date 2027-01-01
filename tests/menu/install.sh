#!/usr/bin/env bash
set -euo pipefail
[[ "$(adb shell getprop ro.boot.qemu | tr -d '\r')" == 1 || "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]]
sdk=${ANDROID_SDK_ROOT:-$ANDROID_HOME}
tools=$(find "$sdk/build-tools" -type f -name apksigner | sort -V | tail -n1)
export PATH="$(dirname "$tools"):$PATH"
platform=$(find "$sdk/platforms" -name android.jar | sort -V | tail -n1)
dir=$(mktemp -d)
trap 'rm -rf "$dir"' EXIT
mkdir "$dir/classes"
javac -source 8 -target 8 -cp "$platform" -d "$dir/classes" tests/menu/*.java
aapt2 link -I "$platform" --manifest tests/menu/AndroidManifest.xml -o "$dir/base.apk"
cd "$dir"
jar cf test.jar -C classes .
d8 --min-api 28 --lib "$platform" --output . test.jar
zip -q base.apk classes.dex
zipalign -f 4 base.apk test.apk
# This key exists for one emulator run, with no access to any release credentials.
keytool -genkeypair -keystore fixture.p12 -storepass android -keypass android -alias fixture \
  -dname CN=Fixture -keyalg RSA -keysize 2048 -validity 1
apksigner sign --ks fixture.p12 --ks-pass pass:android test.apk
adb install -t test.apk
adb shell am start -W -n app.wanned.menutest/.HomeActivity
