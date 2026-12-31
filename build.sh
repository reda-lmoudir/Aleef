#!/bin/sh
# Ubuntu/Zorin: sudo apt install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 openjdk-17-jdk
set -e; cd "$(dirname "$0")"; J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf obj; mkdir obj
javac -nowarn -encoding utf-8 -source 8 -target 8 -cp $J -d obj src/app/aleef/Main.java
dalvik-exchange --dex --output=classes.dex obj
aapt package -f -M AndroidManifest.xml -S res -A assets -I $J -F u.apk
aapt add u.apk classes.dex >/dev/null
zipalign -f 4 u.apk a.apk
[ -f debug.jks ] || keytool -genkeypair -keystore debug.jks -storepass android -keypass android -alias a -keyalg RSA -keysize 2048 -validity 10000 -dname CN=Debug
apksigner sign --ks debug.jks --ks-pass pass:android --out quran.apk a.apk
rm u.apk a.apk classes.dex
