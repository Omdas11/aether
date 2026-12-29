set -eu
mkdir -p build/deps
for artifact in com/google/zxing/core/3.5.4/core-3.5.4 com/squareup/okhttp3/okhttp/3.14.9/okhttp-3.14.9 com/squareup/okio/okio/1.17.5/okio-1.17.5 org/jsoup/jsoup/1.17.2/jsoup-1.17.2; do
 curl -fsSL https://repo.maven.apache.org/maven2/$artifact.jar -o build/deps/${artifact##*/}.jar
done
sha256sum -c deps.sha256
