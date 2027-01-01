#!/bin/sh
# Build Aleef APK. Requires JDK 17 and Android SDK (ANDROID_HOME or
# ANDROID_SDK_ROOT) with build-tools and a platform android.jar.
# Signing key: set KEYSTORE (default ./debug.jks, never commit it) and
# KEYSTORE_PASS / KEY_PASS in the environment. No password is baked in.
set -e
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/sdk}}"
BT=$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1)
JAR=$(ls "$SDK"/platforms/*/android.jar 2>/dev/null | sort -V | tail -1)
[ -n "$BT" ] && [ -n "$JAR" ] || { echo "Android SDK not found under $SDK" >&2; exit 1; }
[ -n "$JAVA_HOME" ] && PATH="$JAVA_HOME/bin:$PATH" && export PATH
JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/}javac"
rm -rf obj build-tmp; mkdir -p obj build-tmp
"$BT/aapt2" compile --dir res -o build-tmp/res.zip
"$BT/aapt2" link -o build-tmp/u.apk -I "$JAR" --manifest AndroidManifest.xml -A assets --java obj build-tmp/res.zip
"$JAVAC" -nowarn -encoding utf-8 -source 8 -target 8 -cp "$JAR" -d obj src/app/aleef/*.java $(find obj -name 'R.java')
"$BT/d8" --lib "$JAR" --output build-tmp $(find obj -name '*.class')
cd build-tmp && zip -q u.apk classes.dex && cd ..
"$BT/zipalign" -f 4 build-tmp/u.apk build-tmp/a.apk
KS="${KEYSTORE:-debug.jks}"
[ -f "$KS" ] || { echo "Signing keystore $KS not found; create your own and set KEYSTORE_PASS" >&2; exit 1; }
[ -n "$KEYSTORE_PASS" ] || { echo "Set KEYSTORE_PASS (and KEY_PASS if different)" >&2; exit 1; }
"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:$KEYSTORE_PASS" \
  --key-pass "pass:${KEY_PASS:-$KEYSTORE_PASS}" --out Aleef.apk build-tmp/a.apk
rm -rf obj build-tmp
echo "Built Aleef.apk"
