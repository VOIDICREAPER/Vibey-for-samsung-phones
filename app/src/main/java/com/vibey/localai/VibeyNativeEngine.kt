package com.vibey.localai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object VibeyNativeEngine {
    private var nativeLoaded = false

    init {
        try {
            System.loadLibrary("vibey_llama")
            nativeLoaded = true
        } catch (_: UnsatisfiedLinkError) {
            nativeLoaded = false
        }
    }

    external fun initModel(
        modelPath: String,
        nThreads: Int,
        nCtx: Int,
        nGpuLayers: Int,
        flashAttn: Boolean,
        cpuMaskHex: String
    ): Boolean

    external fun generateCompletion(prompt: String, maxTokens: Int = 512): String
    external fun clearKvCache()
    external fun unloadModel()

    fun getModelFile(context: Context, profile: DeviceProfile): File {
        val dir = File(context.filesDir, "models").apply { mkdirs() }
        return File(dir, profile.recommendedModelFile)
    }

    suspend fun ensureModelDownloaded(
        context: Context,
        profile: DeviceProfile,
        onProgress: (Float, String) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val target = getModelFile(context, profile)
        if (target.exists() && target.length() > 50_000_000L) {
            onProgress(1f, "Model ready (${profile.recommendedModelFile})")
            return@withContext target
        }

        val tempFile = File(target.parent, "${target.name}.part")
        val conn = (URL(profile.recommendedModelUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 30_000
        }
        val totalBytes = conn.contentLengthLong.coerceAtLeast(1L)
        var downloaded = 0L

        conn.inputStream.use { input ->
            FileOutputStream(tempFile).use { output ->
                val buf = ByteArray(65_536)
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
                    output.write(buf, 0, read)
                    downloaded += read
                    val pct = (downloaded.toFloat() / totalBytes).coerceIn(0f, 1f)
                    val mb = downloaded / (1024 * 1024)
                    onProgress(pct, "Downloading ${profile.recommendedModelFile}: ${mb}MB")
                }
            }
        }
        tempFile.renameTo(target)
        onProgress(1f, "Download complete!")
        target
    }

    suspend fun bootEngine(context: Context, profile: DeviceProfile): String = withContext(Dispatchers.IO) {
        if (!nativeLoaded) return@withContext "Native JNI library missing."
        val file = getModelFile(context, profile)
        if (!file.exists()) return@withContext "Model not downloaded yet."

        val ok = initModel(
            modelPath = file.absolutePath,
            nThreads = profile.bigCoreIndices.size.coerceAtLeast(4),
            nCtx = profile.recommendedContext,
            nGpuLayers = 99,
            flashAttn = profile.useFlashAttention,
            cpuMaskHex = profile.bigCoreMaskHex
        )
        if (ok) {
            "Loaded ${profile.recommendedModelFile} on ${profile.socVendor} (${profile.bigCoreIndices.size} big cores)"
        } else {
            "Failed to initialize Vulkan/CPU engine."
        }
    }
}
