cmake_minimum_required(VERSION 3.22.1)
project("vibey_llama")

set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -O3 -march=armv8.2-a+dotprod+i8mm -ffast-math")
set(Vulkan_INCLUDE_DIR "${ANDROID_NDK}/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/include" CACHE PATH "" FORCE)
set(Vulkan_LIBRARY "${ANDROID_NDK}/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/29/libvulkan.so" CACHE FILEPATH "" FORCE)
set(GGML_VULKAN_GLSLC_EXECUTABLE "${ANDROID_NDK}/shader-tools/linux-x86_64/glslc" CACHE FILEPATH "" FORCE)
set(GGML_VULKAN_SHADERS_GEN_EXECUTABLE "/tmp/vk-shaders-host/vulkan-shaders-gen" CACHE FILEPATH "" FORCE)
set(GGML_VULKAN ON CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_CCACHE OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_COMMON ON CACHE BOOL "" FORCE)
set(LLAMA_CURL OFF CACHE BOOL "" FORCE)

add_subdirectory(llama.cpp)

add_library(vibey_llama SHARED vibey_jni.cpp)
target_link_libraries(vibey_llama llama common log android)
