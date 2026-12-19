package id.lumina.voice

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlin.concurrent.thread
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    private val status = mutableStateOf("Memeriksa izin mikrofon…")
    private val running = mutableStateOf(false)
    private val level = mutableFloatStateOf(0f)
    private val peakText = mutableStateOf("Belum ada data")
    @Volatile private var recorder: AudioRecord? = null
    @Volatile private var captureThread: Thread? = null

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        status.value = if (ok) "Izin mikrofon diberikan. Siap tes." else "Izin mikrofon ditolak."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status.value = if (hasMicPermission()) "Mikrofon siap. Mesin AI belum dipasang." else "Izin mikrofon diperlukan untuk tes input."
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("LUMINA", style = MaterialTheme.typography.headlineLarge)
                        Text("VOICE · REAL-TIME AI STUDIO", style = MaterialTheme.typography.titleMedium)
                        HorizontalDivider()
                        Text("AUDIO ENGINE · MILESTONE 0.2", style = MaterialTheme.typography.labelLarge)
                        Text(status.value)
                        LinearProgressIndicator(progress = { level.floatValue }, modifier = Modifier.fillMaxWidth())
                        Text("Level input: ${(level.floatValue * 100).toInt()}%")
                        Text(peakText.value)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(enabled = !running.value, onClick = {
                                if (hasMicPermission()) startCapture() else permission.launch(Manifest.permission.RECORD_AUDIO)
                            }) { Text("Mulai input") }
                            OutlinedButton(enabled = running.value, onClick = { stopCapture() }) { Text("Berhenti") }
                        }
                        Text("Mode ini mengukur input mikrofon kontinu. Belum ada konversi AI, pemutaran suara, atau routing ke aplikasi lain.")
                    }
                }
            }
        }
    }

    private fun hasMicPermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun startCapture() {
        if (running.value) return
        val sampleRate = 16000
        val minBuffer = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuffer <= 0) { status.value = "Perangkat tidak mendukung konfigurasi audio 16 kHz."; return }
        val audio = AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuffer * 2, 4096))
        if (audio.state != AudioRecord.STATE_INITIALIZED) {
            audio.release()
            status.value = "Gagal menginisialisasi mikrofon."
            return
        }
        recorder = audio
        running.value = true
        status.value = "Input mikrofon berjalan · 16 kHz mono PCM16"
        captureThread = thread(name = "LuminaAudioCapture") {
            val buffer = ShortArray(1024)
            try {
                audio.startRecording()
                while (running.value && !Thread.currentThread().isInterrupted) {
                    val count = audio.read(buffer, 0, buffer.size, AudioRecord.READ_BLOCKING)
                    if (count > 0) {
                        var peak = 0
                        var sum = 0.0
                        for (i in 0 until count) {
                            val sample = abs(buffer[i].toInt())
                            if (sample > peak) peak = sample
                            sum += sample.toDouble() * sample.toDouble()
                        }
                        val rms = kotlin.math.sqrt(sum / count).toInt()
                        val normalized = (rms / 12000f).coerceIn(0f, 1f)
                        runOnUiThread {
                            if (running.value) {
                                level.floatValue = normalized
                                peakText.value = "Peak: $peak · RMS: $rms · buffer: $count"
                            }
                        }
                    } else if (count < 0) {
                        runOnUiThread { status.value = "AudioRecord error: $count" }
                        break
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { status.value = "Input berhenti: ${e.message ?: "kesalahan audio"}" }
            } finally {
                try { if (audio.recordingState == AudioRecord.RECORDSTATE_RECORDING) audio.stop() } catch (_: Exception) {}
                audio.release()
                if (recorder === audio) recorder = null
                runOnUiThread {
                    running.value = false
                    level.floatValue = 0f
                    if (status.value.startsWith("Input mikrofon berjalan")) status.value = "Input dihentikan."
                }
            }
        }
    }

    private fun stopCapture() {
        running.value = false
        try { recorder?.stop() } catch (_: Exception) {}
        captureThread?.interrupt()
        status.value = "Menghentikan input…"
    }

    override fun onDestroy() {
        stopCapture()
        super.onDestroy()
    }
}
