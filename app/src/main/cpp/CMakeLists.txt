cmake_minimum_required(VERSION 3.22.1)
project("vibey_llama")

set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -O3 -march=armv8.2-a+dotprod+i8mm -ffast-math")
set(GGML_VULKAN ON CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_COMMON ON CACHE BOOL "" FORCE)

add_subdirectory(llama.cpp)

add_library(vibey_llama SHARED vibey_jni.cpp)
target_link_libraries(vibey_llama llama common log android)
