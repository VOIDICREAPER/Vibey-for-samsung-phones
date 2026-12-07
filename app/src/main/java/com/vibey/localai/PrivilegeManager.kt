package com.vibey.localai

import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import com.rosan.dhizuku.api.Dhizuku
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

enum class PrivilegeMode { ROOT, SHIZUKU, DHIZUKU, STANDARD }

object PrivilegeManager {

    private const val PKG = "com.vibey.localai"
    private const val A11Y_SERVICE = "$PKG/.AiAccessibilityService"

    private val SU_CANDIDATES = listOf(
        "su",
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/debug_ramdisk/su",
        "/data/adb/ksu/bin/su",
        "/data/adb/ap/bin/su",
        "/data/adb/magisk/su"
    )

    private var resolvedSuPath: String? = null

    fun findWorkingSu(): String? {
        resolvedSuPath?.let { return it }
        for (candidate in SU_CANDIDATES) {
            try {
                val p = Runtime.getRuntime().exec(arrayOf(candidate, "-c", "id"))
                val out = BufferedReader(InputStreamReader(p.inputStream)).readText()
                if (p.waitFor() == 0 && out.contains("uid=0")) {
                    resolvedSuPath = candidate
                    return candidate
                }
            } catch (_: Exception) { }
        }
        return null
    }

    fun hasRoot(): Boolean = findWorkingSu() != null

    fun detectRootManagerName(): String {
        val su = findWorkingSu() ?: return "None"
        return when {
            su.contains("ksu") || File("/data/adb/ksud").exists() -> "KernelSU / KSU-Next"
            su.contains("/ap/") || File("/data/adb/apd").exists() -> "APatch"
            File("/data/adb/magisk").exists() -> "Magisk"
            su.contains("debug_ramdisk") || su.contains("xbin") -> "Temp Root / Custom su"
            else -> "Root ($su)"
        }
    }

    fun detectBestMode(context: Context): PrivilegeMode {
        if (hasRoot()) return PrivilegeMode.ROOT
        if (hasShizuku()) return PrivilegeMode.SHIZUKU
        if (hasDhizuku(context)) return PrivilegeMode.DHIZUKU
        return PrivilegeMode.STANDARD
    }

    fun hasShizuku(): Boolean = try {
        Shizuku.pingBinder() &&
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Exception) { false }

    fun requestShizukuPermission(requestCode: Int = 1001) {
        if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(requestCode)
        }
    }

    fun hasDhizuku(context: Context): Boolean = try {
        Dhizuku.init(context) && Dhizuku.isPermissionGranted()
    } catch (_: Exception) { false }

    fun runShell(cmd: String, mode: PrivilegeMode): String {
        return try {
            val process = when (mode) {
                PrivilegeMode.ROOT -> {
                    val suBin = findWorkingSu() ?: "su"
                    Runtime.getRuntime().exec(arrayOf(suBin, "-c", cmd))
                }
                PrivilegeMode.SHIZUKU -> {
                    val strArrCls = arrayOf<String>().javaClass
                    val shizukuCls = Class.forName("rikka.shizuku.Shizuku")
                    val method = shizukuCls.getDeclaredMethod(
                        "newProcess", strArrCls, strArrCls, "".javaClass
                    ).apply { isAccessible = true }
                    method.invoke(null, arrayOf("sh", "-c", cmd), null, null) as java.lang.Process
                }
                else -> Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))
            }
            val out = BufferedReader(InputStreamReader(process.inputStream)).readText()
            val err = BufferedReader(InputStreamReader(process.errorStream)).readText()
            process.waitFor()
            (out + "\n" + err).trim()
        } catch (e: Exception) {
            "Shell error: ${e.message}"
        }
    }

    fun prepareEnvironment(context: Context, mode: PrivilegeMode): String {
        val pid = Process.myPid()
        return when (mode) {
            PrivilegeMode.ROOT -> runShell(
                """
                sync && echo 3 > /proc/sys/vm/drop_caches
                echo -900 > /proc/$pid/oom_score_adj 2>/dev/null
                dumpsys deviceidle whitelist +$PKG >/dev/null 2>&1
                cmd appops set $PKG RUN_ANY_IN_BACKGROUND allow 2>/dev/null
                cmd appops set $PKG ACCESS_RESTRICTED_SETTINGS allow 2>/dev/null
                CUR=$(settings get secure enabled_accessibility_services)
                if ! echo "${'$'}CUR" | grep -q "$A11Y_SERVICE"; then
                    if [ -z "${'$'}CUR" ] || [ "${'$'}CUR" = "null" ]; then
                        settings put secure enabled_accessibility_services "$A11Y_SERVICE"
                    else
                        settings put secure enabled_accessibility_services "${'$'}CUR:$A11Y_SERVICE"
                    fi
                    settings put secure accessibility_enabled 1
                fi
                echo "ROOT Superset (${detectRootManagerName()}) Active."
                """.trimIndent(),
                PrivilegeMode.ROOT
            )
            PrivilegeMode.SHIZUKU -> runShell(
                """
                dumpsys deviceidle whitelist +$PKG >/dev/null 2>&1
                cmd appops set $PKG RUN_ANY_IN_BACKGROUND allow 2>/dev/null
                cmd appops set $PKG ACCESS_RESTRICTED_SETTINGS allow 2>/dev/null
                settings put secure enabled_accessibility_services "$A11Y_SERVICE"
                settings put secure accessibility_enabled 1
                echo "Shizuku Active."
                """.trimIndent(),
                PrivilegeMode.SHIZUKU
            )
            PrivilegeMode.DHIZUKU -> "Dhizuku Active."
            PrivilegeMode.STANDARD -> "Standard Mode Active."
        }
    }

    fun boostForGeneration(mode: PrivilegeMode) {
        if (mode != PrivilegeMode.ROOT) return
        runShell(
            """
            MIN_F=$(cat /sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq 2>/dev/null || echo 1800000)
            for d in /sys/devices/system/cpu/cpu[0-9]*; do
                F=$(cat "${'$'}d/cpufreq/cpuinfo_max_freq" 2>/dev/null || echo 0)
                [ "${'$'}F" -gt "${'$'}MIN_F" ] && echo performance > "${'$'}d/cpufreq/scaling_governor" 2>/dev/null
            done
            for g in /sys/class/kgsl/kgsl-3d0/devfreq/governor /sys/devices/platform/*gpu*/devfreq/*/governor /sys/kernel/gpu/gpu_governor; do
                [ -f "${'$'}g" ] && echo performance > "${'$'}g" 2>/dev/null
            done
            """.trimIndent(),
            PrivilegeMode.ROOT
        )
    }

    fun cooldownAfterGeneration(mode: PrivilegeMode) {
        if (mode != PrivilegeMode.ROOT) return
        runShell(
            """
            for d in /sys/devices/system/cpu/cpu[0-9]*; do
                echo schedutil > "${'$'}d/cpufreq/scaling_governor" 2>/dev/null
            done
            for g in /sys/class/kgsl/kgsl-3d0/devfreq/governor /sys/devices/platform/*gpu*/devfreq/*/governor; do
                [ -f "${'$'}g" ] && echo simple_ondemand > "${'$'}g" 2>/dev/null
            done
            """.trimIndent(),
            PrivilegeMode.ROOT
        )
    }

    fun fetchDiagnostics(mode: PrivilegeMode): String {
        val cmd = if (mode == PrivilegeMode.ROOT) {
            """
            TEMP=$(cat /sys/class/thermal/thermal_zone0/temp 2>/dev/null | awk '{printf "%.1f°C", $1/1000}')
            echo "Manager: ${detectRootManagerName()} | Temp: ${'$'}{TEMP:-N/A}"
            logcat -d -t 30 -s vibey_llama vulkan AndroidRuntime
            """.trimIndent()
        } else {
            "logcat -d -t 30 -s vibey_llama vulkan AndroidRuntime"
        }
        return runShell(cmd, mode)
    }
}
