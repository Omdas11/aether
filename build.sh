#!/bin/bash
set -eu
export NDK=${NDK:-$ANDROID_HOME/ndk/27.2.12479018}
export BT=${BT:-$ANDROID_HOME/build-tools/35.0.0}
export JAR=${JAR:-$ANDROID_HOME/platforms/android-35/android.jar}
export PATH=$JAVA_HOME/bin:$BT:$PATH
export LLAMA_DIR=$PWD/build/llama.cpp-b6500
bash deps.sh
bash tor.sh
curl -fsSL https://github.com/ggml-org/llama.cpp/archive/refs/tags/b6500.tar.gz -o build/ll.tgz
echo 'f2a188b194f25178460eecda7a7619b34d0b53421588faa2e6f0287a96674f28  build/ll.tgz'|sha256sum -c -
tar xf build/ll.tgz -C build
bash native.sh
bash pack.sh
javac -cp 'build/deps/*:build/classes' -d build/tests test/Check.java
java -cp 'build/deps/*:build/tests:build/classes' dev.odstudios.aether.Check
javac -cp 'build/deps/*:build/classes' -d build/tests test/ProxyCheck.java
java -cp 'build/deps/*:build/tests:build/classes' dev.odstudios.aether.ProxyCheck
