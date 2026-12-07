        externalNativeBuild {
            cmake {
                val ndkDir = android.ndkDirectory.absolutePath
                arguments += listOf(
                    "-DANDROID_STL=c++_shared",
                    "-DANDROID_PLATFORM=android-29",
                    "-DVulkan_INCLUDE_DIR=$ndkDir/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/include",
                    "-DGGML_VULKAN_GLSLC_EXECUTABLE=$ndkDir/shader-tools/linux-x86_64/glslc"
                )
            }
        }
