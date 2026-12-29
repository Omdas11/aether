#!/bin/bash
set -eu
mkdir -p build/{classes,dex,lib/arm64-v8a}
aapt2 compile --dir res -o build/resources.zip
sed 's/android:label="Aether"/android:label="Aether Preview"/' AndroidManifest.xml > build/AndroidManifest.xml
aapt2 link -I "$JAR" --manifest build/AndroidManifest.xml --rename-manifest-package dev.odstudios.aether.preview -A assets build/resources.zip -o build/base.apk --java build
javac -encoding UTF-8 -source 11 -target 11 -cp "$JAR:build/deps/*" -d build/classes src/*.java build/dev/odstudios/aether/R.java
jar cf build/app.jar -C build/classes .
java -cp build/r8.jar com.android.tools.r8.D8 --min-api 31 --lib "$JAR" --output build/dex build/app.jar build/deps/*.jar
cd build
"$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip" --strip-unneeded native/libaether.so -o lib/arm64-v8a/libaether.so
"$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip" --strip-unneeded fast/libaether.so -o lib/arm64-v8a/libaether_fast.so
zip -qj base.apk dex/*.dex
(cd resources && zip -qr ../base.apk .)
zip -q -0 base.apk lib/arm64-v8a/*.so
zipalign -P 16 -f 4 base.apk aligned.apk
if [ ! -f debug.jks ]; then
 keytool -genkeypair -alias debug -keystore debug.jks -keyalg RSA -keysize 3072 -validity 3650 -storepass android -dname "CN=Aether Local Test"
fi
apksigner sign --ks debug.jks --ks-pass pass:android --out Aether.apk aligned.apk
apksigner verify --verbose Aether.apk
