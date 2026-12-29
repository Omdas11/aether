#!/bin/bash
set -eu
curl -fsSL https://dl.google.com/dl/android/maven2/com/android/tools/r8/9.6.3/r8-9.6.3.jar -o build/r8.jar
echo "1b6a1ae2e088c7821256c71e1e5df7b0d0b1e4ed397bede779bfe116754895ac  build/r8.jar" | sha256sum -c -
mkdir -p build/{deps,lib/arm64-v8a,lite}
cd build/lite
for artifact in litertlm/litertlm-android/0.20.0/litertlm-android-0.20.0 litert/litert-api/2.4.0/litert-api-2.4.0 litert/litert/2.4.0/litert-2.4.0 litert/litert-gpu/2.4.0/litert-gpu-2.4.0; do
 curl --retry 2 -fsSL https://dl.google.com/dl/android/maven2/com/google/ai/edge/$artifact.aar -o ${artifact##*/}.aar
done
for artifact in com/google/code/gson/gson/2.14.0/gson-2.14.0 org/jetbrains/kotlin/kotlin-stdlib/2.4.0/kotlin-stdlib-2.4.0 org/jetbrains/kotlin/kotlin-reflect/2.4.0/kotlin-reflect-2.4.0 org/jetbrains/kotlinx/kotlinx-coroutines-core-jvm/1.11.0/kotlinx-coroutines-core-jvm-1.11.0 org/jetbrains/kotlinx/kotlinx-coroutines-android/1.11.0/kotlinx-coroutines-android-1.11.0; do
 curl --retry 2 -fsSL https://repo.maven.apache.org/maven2/$artifact.jar -o ${artifact##*/}.jar
done
sha256sum -c ../../lite.sha256
while read -r hash f; do
 if [[ $f == *.aar ]]; then
  unzip -p "$f" classes.jar > "../deps/${f%.aar}.jar"
  unzip -jo "$f" 'jni/arm64-v8a/*.so' -d ../lib/arm64-v8a
  mkdir -p "../resources/META-INF/$f"
  unzip -jo "$f" LICENSE THIRD_PARTY_NOTICE.txt -d "../resources/META-INF/$f"
 else
  cp "$f" ../deps/
  unzip -oq "$f" -x '*.class' 'META-INF/MANIFEST.MF' 'META-INF/versions/*' -d ../resources
 fi
done < ../../lite.sha256
