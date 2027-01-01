package id.mudah.webvideoscraper

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var url by remember { mutableStateOf("") }
                var results by remember { mutableStateOf<List<VideoCandidate>>(emptyList()) }
                var status by remember { mutableStateOf("Masukkan URL halaman yang boleh kamu akses.") }
                var loading by remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Text("WebVideoScraper", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(url, { url = it }, label = { Text("URL halaman") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        loading = true; results = emptyList(); status = "Memindai halaman…"
                        scope.launch {
                            runCatching { VideoScanner.scan(url) }
                                .onSuccess { results = it; status = if (it.isEmpty()) "Tidak menemukan URL media langsung di HTML halaman." else "Ditemukan ${it.size} sumber." }
                                .onFailure { status = it.message ?: "Gagal memindai halaman." }
                            loading = false
                        }
                    }, enabled = url.isNotBlank() && !loading) { Text(if (loading) "Memindai…" else "Cari video") }
                    Spacer(Modifier.height(8.dp))
                    Text(status, style = MaterialTheme.typography.bodyMedium)
                    LazyColumn {
                        items(results) { item ->
                            Column(Modifier.fillMaxWidth().clickable {
                                startActivity(Intent(this@MainActivity, PlayerActivity::class.java).putExtra("url", item.url).putExtra("title", item.title))
                            }.padding(vertical = 12.dp)) {
                                Text("${item.title} • ${item.type}", style = MaterialTheme.typography.titleMedium)
                                Text(item.url, style = MaterialTheme.typography.bodySmall)
                            }
                            HorizontalDivider()
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text("Hanya sumber publik yang dapat diakses langsung. DRM, login, dan proteksi akses tidak dibypass.", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
