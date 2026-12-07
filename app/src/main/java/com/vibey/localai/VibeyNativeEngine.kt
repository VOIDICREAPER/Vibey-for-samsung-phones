package com.vibey.localai

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object VibeyNativeEngine {

    private var llmInstance: LlmInference? = null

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
        val file = getModelFile(context, profile)
        if (!file.exists()) return@withContext "Model not downloaded yet."
        return@withContext try {
            llmInstance?.close()
            val options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(file.absolutePath)
                .setMaxTokens(profile.recommendedContext)
                .setPreferredBackend(LlmInference.Backend.GPU)
                .build()
            llmInstance = LlmInference.createFromOptions(context, options)
            "Loaded ${profile.recommendedModelFile} on ${profile.socVendor} GPU"
        } catch (e: Exception) {
            "Engine load error: ${e.message}"
        }
    }

    suspend fun generateCompletion(prompt: String, maxTokens: Int = 384): String = withContext(Dispatchers.IO) {
        val engine = llmInstance ?: return@withContext "Tap 'Boot AI' first to load the model."
        try {
            engine.generateResponse(prompt)
        } catch (e: Exception) {
            "Generation error: ${e.message}"
        }
    }

    fun clearKvCache() {
        // Handled natively by MediaPipe LlmInference
    }
}
