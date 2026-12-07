package com.vibey.localai

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import java.io.File

data class DeviceProfile(
    val modelName: String,
    val socVendor: String,
    val boardCode: String,
    val totalRamGb: Int,
    val bigCoreIndices: List<Int>,
    val bigCoreMaskHex: String,
    val useFlashAttention: Boolean,
    val recommendedModelFile: String,
    val recommendedModelUrl: String,
    val recommendedContext: Int
)

object GalaxyHardwareProfiler {

    fun detect(context: Context): DeviceProfile {
        val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo().also { actManager.getMemoryInfo(it) }
        val ramGb = ((memInfo.totalMem + 536_870_912L) / 1_073_741_824L).toInt()

        val hw = (Build.HARDWARE + " " + Build.BOARD + " " +
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else "").lowercase()

        val isSnapdragon = listOf("qcom", "qualcomm", "sm8", "sm7", "lahaina", "taro", "kalama", "pineapple", "sun")
            .any { hw.contains(it) }
        val socVendor = if (isSnapdragon) "Snapdragon" else "Exynos"

        val coreFreqs = mutableMapOf<Int, Long>()
        File("/sys/devices/system/cpu").listFiles()?.forEach { dir ->
            if (dir.name.matches(Regex("cpu[0-9]+"))) {
                val idx = dir.name.removePrefix("cpu").toIntOrNull() ?: return@forEach
                val maxFreq = File(dir, "cpufreq/cpuinfo_max_freq")
                    .takeIf { it.exists() }?.readText()?.trim()?.toLongOrNull() ?: 0L
                coreFreqs[idx] = maxFreq
            }
        }

        val minFreq = coreFreqs.values.minOrNull() ?: 1_800_000L
        val bigCores = coreFreqs.filter { it.value > minFreq }.keys.sorted()
            .ifEmpty { coreFreqs.keys.sorted() }

        var mask = 0L
        bigCores.forEach { idx -> mask = mask or (1L shl idx) }
        val hexMask = "0x" + mask.toString(16)

        val limitedLastRun = wasKilledByAndroid17MemoryLimiter(context)
        val is12GbPlus = ramGb >= 11 && !limitedLastRun

        val hfHost = "huggingface" + ".co"
        val url4b = "https://$hfHost/Qwen/Qwen3-4B-GGUF/resolve/main/Qwen3-4B-Q4_K_M.gguf"
        val url1b = "https://$hfHost/Qwen/Qwen3-1.7B-GGUF/resolve/main/Qwen3-1.7B-Q4_K_M.gguf"

        return DeviceProfile(
            modelName = Build.MODEL,
            socVendor = socVendor,
            boardCode = Build.HARDWARE,
            totalRamGb = ramGb,
            bigCoreIndices = bigCores,
            bigCoreMaskHex = hexMask,
            useFlashAttention = isSnapdragon,
            recommendedModelFile = if (is12GbPlus) "Qwen3-4B-Q4_K_M.gguf" else "Qwen3-1.7B-Q4_K_M.gguf",
            recommendedModelUrl = if (is12GbPlus) url4b else url1b,
            recommendedContext = if (is12GbPlus) 8192 else 4096
        )
    }

    fun wasKilledByAndroid17MemoryLimiter(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val lastExit = am.getHistoricalProcessExitReasons(context.packageName, 0, 1).firstOrNull() ?: return false
        return lastExit.reason == 17 || lastExit.description?.contains("MemoryLimiter:AnonSwap") == true
    }
}
