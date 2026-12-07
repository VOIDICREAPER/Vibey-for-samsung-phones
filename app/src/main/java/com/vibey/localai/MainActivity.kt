package com.vibey.localai

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    VibeyHomeScreen()
                }
            }
        }
    }
}

@Composable
fun VibeyHomeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val deviceProfile = remember { detectGalaxyProfile(context) }

    var engineStatus by remember { mutableStateOf("Idle — ready to load local model") }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var isBusy by remember { mutableStateOf(false) }
    var promptText by remember { mutableStateOf("Hello Vibey! Give me 3 quick Galaxy tips.") }
    var aiReply by remember { mutableStateOf("Your offline AI response will appear here.") }

    val modelPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                engineStatus = "Importing local model file..."
                val importedFile = copyUriToModelsDir(context, uri, deviceProfile.recommendedModelFile)
                engineStatus = if (importedFile != null && importedFile.length() > 50_000_000L) {
                    VibeyNativeEngine.bootEngine(context, deviceProfile.copy(recommendedModelFile = importedFile.name))
                } else {
                    "Selected file is invalid or under 50 MB."
                }
                isBusy = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Vibey Local AI",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Device: ${Build.MANUFACTURER.uppercase()} ${Build.MODEL}", fontWeight = FontWeight.SemiBold)
                Text("SoC: ${deviceProfile.socVendor} • RAM: ${deviceProfile.totalRamGb} GB")
                Text("Target Model: ${deviceProfile.recommendedModelFile}")
                Text("Status: $engineStatus", color = MaterialTheme.colorScheme.primary)
                if (downloadProgress in 0.01f..0.99f) {
                    LinearProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    scope.launch {
                        isBusy = true
                        try {
                            val existing = VibeyNativeEngine.getModelFile(context, deviceProfile)
                            if (existing.exists() && existing.length() < 50_000_000L) {
                                existing.delete()
                            }
                            val downloaded = VibeyNativeEngine.ensureModelDownloaded(context, deviceProfile) { pct, msg ->
                                downloadProgress = pct
                                engineStatus = msg
                            }
                            engineStatus = if (downloaded.length() > 50_000_000L) {
                                VibeyNativeEngine.bootEngine(context, deviceProfile)
                            } else {
                                downloaded.delete()
                                "Download failed: server returned an incomplete file."
                            }
                        } catch (e: Exception) {
                            engineStatus = "Error: ${e.message}"
                        }
                        isBusy = false
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.weight(1f)
            ) {
                Text("Download & Boot")
            }

            OutlinedButton(
                onClick = { modelPicker.launch(arrayOf("*/*")) },
                enabled = !isBusy,
                modifier = Modifier.weight(1f)
            ) {
                Text("Import .task/.bin")
            }
        }

        OutlinedTextField(
            value = promptText,
            onValueChange = { promptText = it },
            label = { Text("Ask Vibey (100% Offline)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )

        Button(
            onClick = {
                scope.launch {
                    isBusy = true
                    aiReply = "Thinking on ${deviceProfile.socVendor} GPU..."
                    aiReply = VibeyNativeEngine.generateCompletion(promptText)
                    isBusy = false
                }
            },
            enabled = !isBusy && promptText.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isBusy) "Working..." else "Run Offline Prompt")
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = aiReply,
                modifier = Modifier.padding(14.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

private fun detectGalaxyProfile(context: Context): DeviceProfile {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am.getMemoryInfo(memInfo)
    val ramGb = (memInfo.totalMem / (1024L * 1024L * 1024L)).toInt().coerceAtLeast(4)
    val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Build.SOC_MODEL.ifBlank { Build.HARDWARE }
    } else {
        Build.HARDWARE
    }
    return DeviceProfile(
        modelName = Build.MODEL,
        boardCode = Build.BOARD,
        socVendor = soc,
        totalRamGb = ramGb,
        bigCoreIndices = listOf(4, 5, 6, 7),
        bigCoreMaskHex = "0xF0",
        recommendedModelFile = "Qwen2.5-1.5B-Instruct_seq128_q8_ekv1280.task",
        recommendedModelUrl = "https://huggingface.co" + "/litert-community/Qwen2.5,-1.5B-Instruct/resolve/main/Qwen2.5-1.5B-Instruct_seq128_q8_evk1280.tast",
        recommendedContext = if (ramGb >= 8) 1280 else 1024,
        useFlashAttention = true
    )
}

private suspend fun copyUriToModelsDir(context: Context, uri: Uri, fallbackName: String): File? =
    withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "models").apply { mkdirs() }
            val outFile = File(dir, fallbackName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output, bufferSize = 65_536)
                }
            }
            outFile
        } catch (_: Exception) {
            null
        }
    }
