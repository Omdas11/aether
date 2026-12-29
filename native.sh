set -eu
for variant in native fast; do
 arch=armv8-a
 if [ "$variant" = fast ]; then arch=armv8.2-a+dotprod+fp16; fi
 cmake -S . -B build/$variant -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-31 -DANDROID_STL=c++_static -DLLAMA_DIR="$LLAMA_DIR" -DCMAKE_BUILD_TYPE=Release -DGGML_CPU_ARM_ARCH="$arch" -DCMAKE_EXPORT_COMPILE_COMMANDS=ON
 cmake --build build/$variant --target aether -j4
 grep -q -- "-march=$arch" build/$variant/compile_commands.json
done
