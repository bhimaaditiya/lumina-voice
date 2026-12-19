package id.lumina.voice

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.AudioFormat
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

class MainActivity : ComponentActivity() {
    private val status = mutableStateOf("Memeriksa izin mikrofon…")
    private val busy = mutableStateOf(false)
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> status.value = if (ok) "Izin mikrofon diberikan. Siap tes." else "Izin mikrofon ditolak." }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status.value = if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) "Mikrofon siap. Mesin AI belum dipasang." else "Izin mikrofon diperlukan untuk tes input."
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("LUMINA", style = MaterialTheme.typography.headlineLarge)
                        Text("VOICE  ·  REAL-TIME AI STUDIO", style = MaterialTheme.typography.titleMedium)
                        HorizontalDivider()
                        Text("STATUS PERANGKAT", style = MaterialTheme.typography.labelLarge)
                        Text(status.value)
                        Text("Milestone 0.1 — fondasi aplikasi", style = MaterialTheme.typography.titleSmall)
                        Text("Tes input mikrofon saja. RVC, model suara, dan routing ke aplikasi lain belum aktif.")
                        Button(enabled = !busy.value, onClick = {
                            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) testMic() else permission.launch(Manifest.permission.RECORD_AUDIO)
                        }) { Text(if (busy.value) "Menguji…" else "Tes mikrofon") }
                    }
                }
            }
        }
    }
    private fun testMic() {
        busy.value = true; status.value = "Membuka input mikrofon…"
        thread {
            val rate = 16000
            val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            if (min <= 0) { runOnUiThread { status.value = "Konfigurasi input audio tidak didukung."; busy.value = false }; return@thread }
            val recorder = AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, rate))
            try {
                recorder.startRecording()
                val buf = ShortArray(1024); val n = recorder.read(buf, 0, buf.size)
                val peak = if (n > 0) buf.take(n).maxOf { kotlin.math.abs(it.toInt()) } else 0
                recorder.stop()
                runOnUiThread { status.value = if (n > 0) "Mikrofon aktif. Sampel: $n · peak: $peak. Belum ada konversi AI." else "Gagal membaca input (kode $n)."; busy.value = false }
            } catch (e: Exception) {
                runOnUiThread { status.value = "Tes gagal: ${e.message ?: "kesalahan audio"}"; busy.value = false }
            } finally { recorder.release() }
        }
    }
}
