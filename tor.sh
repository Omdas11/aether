set -eu
mkdir -p build/{deps,lib/arm64-v8a}
cd build
curl -fsSL https://repo.maven.apache.org/maven2/info/guardianproject/tor-android/0.4.9.18.1/tor-android-0.4.9.18.1.aar -o tor.aar
curl -fsSL https://dl.google.com/dl/android/maven2/androidx/localbroadcastmanager/localbroadcastmanager/1.1.0/localbroadcastmanager-1.1.0.aar -o local.aar
curl -fsSL https://repo.maven.apache.org/maven2/info/guardianproject/tor-android/0.4.9.18.1/tor-android-0.4.9.18.1-sources.jar -o tor.sources.jar
sha256sum -c ../tor.sha256
unzip -p local.aar classes.jar >deps/local.jar
unzip -p tor.aar jni/arm64-v8a/libtor.so >lib/arm64-v8a/libtor.so
# Compile only the Java service and control API with JDK 17.
unzip -oq tor.sources.jar '*.java' -d torsrc
sed -i 's/@Nullable //g;/import androidx.annotation.Nullable/d' $(find torsrc -name '*.java')
javac -source 17 -target 17 -cp "$JAR:deps/local.jar" -d torclasses $(find torsrc -name '*.java')
jar cf deps/tor.jar -C torclasses .
