#!/bin/bash
set -eu
export NDK=${NDK:-$ANDROID_HOME/ndk/27.2.12479018}
export BT=${BT:-$ANDROID_HOME/build-tools/35.0.0}
export JAR=${JAR:-$ANDROID_HOME/platforms/android-35/android.jar}
export PATH=$JAVA_HOME/bin:$BT:$PATH
export LLAMA_DIR=$PWD/build/llama.cpp-b6500
bash deps.sh
bash lite.sh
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
curl -fsSL https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar -o build/test-json.jar
echo '3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed  build/test-json.jar' | sha256sum -c -
javac -cp 'build/deps/*:build/classes:build/test-json.jar' -d build/tests test/CloudCheck.java
java -cp 'build/deps/*:build/tests:build/classes:build/test-json.jar' dev.odstudios.aether.CloudCheck
javac -cp 'build/deps/*:build/classes:build/tests:build/test-json.jar' -d build/tests test/UpdateCheck.java
java -cp 'build/deps/*:build/tests:build/classes:build/test-json.jar' dev.odstudios.aether.UpdateCheck
javac -encoding UTF-8 -cp 'build/deps/*:build/classes' -d build/tests test/MdCheck.java
java -cp 'build/deps/*:build/tests:build/classes' dev.odstudios.aether.MdCheck
javac -cp 'build/deps/*:build/classes' -d build/tests test/ResumeCheck.java
java -cp 'build/deps/*:build/tests:build/classes' dev.odstudios.aether.ResumeCheck
javac -cp 'build/classes' -d build/tests test/LocalCheck.java
java -cp 'build/tests:build/classes' dev.odstudios.aether.LocalCheck
javac -cp 'build/deps/*:build/classes:build/test-json.jar' -d build/tests test/QuotaCheck.java
java -cp 'build/deps/*:build/tests:build/classes:build/test-json.jar' dev.odstudios.aether.QuotaCheck
javac -cp 'build/deps/*:build/classes' -d build/tests test/DiagnosticsCheck.java
java -cp 'build/deps/*:build/tests:build/classes' dev.odstudios.aether.DiagnosticsCheck
javac -encoding UTF-8 -cp 'build/deps/*:build/classes' -d build/tests test/OfflineCheck.java
java -cp 'build/deps/*:build/tests:build/classes' dev.odstudios.aether.OfflineCheck
javac -cp 'build/deps/*:build/classes:build/test-json.jar' -d build/tests test/CredentialCheck.java
java -cp 'build/deps/*:build/tests:build/classes:build/test-json.jar' dev.odstudios.aether.CredentialCheck
javac -cp 'build/deps/*:build/classes' -d build/tests test/LiteCheck.java
java -cp 'build/deps/*:build/tests:build/classes' dev.odstudios.aether.LiteCheck
javac -encoding UTF-8 -cp 'build/deps/*:build/classes:build/test-json.jar' -d build/tests test/TorCheck.java test/TorProxyCheck.java
java -cp 'build/deps/*:build/tests:build/classes:build/test-json.jar' dev.odstudios.aether.TorCheck
java -cp 'build/deps/*:build/tests:build/classes:build/test-json.jar' dev.odstudios.aether.TorProxyCheck
javac -cp 'build/deps/*:build/classes' -d build/tests test/BrowserCheck.java
java -cp 'build/deps/*:build/tests:build/classes' dev.odstudios.aether.BrowserCheck
