        val hfBase = "https://huggingface.co"
        val model4bPath = "/Qwen/Qwen3-4B-GGUF/resolve/main/Qwen3-4B-Q4_K_M.gguf"
        val model1bPath = "/Qwen/Qwen3-1.7B-GGUF/resolve/main/Qwen3-1.7B-Q4_K_M.gguf"

        return DeviceProfile(
            modelName = Build.MODEL,
            socVendor = socVendor,
            boardCode = Build.HARDWARE,
            totalRamGb = ramGb,
            bigCoreIndices = bigCores,
            bigCoreMaskHex = hexMask,
            useFlashAttention = isSnapdragon,
            recommendedModelFile = if (is12GbPlus) "Qwen3-4B-Q4_K_M.gguf" else "Qwen3-1.7B-Q4_K_M.gguf",
            recommendedModelUrl = if (is12GbPlus) hfBase + model4bPath else hfBase + model1bPath,
            recommendedContext = if (is12GbPlus) 8192 else 4096
        )
