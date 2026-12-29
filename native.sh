set -eu
cmake -S . -B build/native -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-31 -DANDROID_STL=c++_static -DLLAMA_DIR="$LLAMA_DIR" -DCMAKE_BUILD_TYPE=Release
cmake --build build/native --target aether -j6
