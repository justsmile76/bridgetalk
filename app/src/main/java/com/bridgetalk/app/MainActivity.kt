package com.bridgetalk.app

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) { Screen() }
            }
        }
    }
}

@Composable
private fun Screen(vm: TranslateViewModel = viewModel()) {
    var pending by remember { mutableStateOf<Lang?>(null) }
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val lang = pending
        pending = null
        if (granted && lang != null) vm.startListening(lang)
    }

    val context = LocalContext.current

    fun share() {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Bridgetalk görüşme çevirisi")
            putExtra(Intent.EXTRA_TEXT, vm.transcript())
        }
        context.startActivity(Intent.createChooser(send, "Görüşmeyi paylaş"))
    }

    fun talk(lang: Lang) {
        pending = lang
        permission.launch(Manifest.permission.RECORD_AUDIO)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Bridgetalk – Faz 4", style = MaterialTheme.typography.headlineMedium)
        Text(vm.status, style = MaterialTheme.typography.bodyMedium)
        Text(vm.modelStatus, style = MaterialTheme.typography.labelMedium)

        Button(onClick = { talk(Lang.TR) }, enabled = !vm.continuous, modifier = Modifier.fillMaxWidth().height(64.dp)) {
            Text("Türkçe konuş → English")
        }
        Button(onClick = { talk(Lang.EN) }, enabled = !vm.continuous, modifier = Modifier.fillMaxWidth().height(64.dp)) {
            Text("Speak English → Türkçe")
        }
        if (vm.continuous) {
            Button(onClick = vm::stopAll, modifier = Modifier.fillMaxWidth()) { Text("Durdur") }
        }

        Text("Okuma hızı: ${"%.1f".format(vm.speechRate)}x", style = MaterialTheme.typography.labelLarge)
        Slider(value = vm.speechRate, onValueChange = vm::setRate, valueRange = 0.5f..1.2f)

        Text("Susma bekleme süresi: ${"%.1f".format(vm.silenceMs / 1000)} sn (bu kadar susarsan cümle bitmiş sayılır)", style = MaterialTheme.typography.labelLarge)
        Slider(value = vm.silenceMs, onValueChange = vm::setSilence, valueRange = 600f..2500f)

        Spacer(Modifier.height(8.dp))
        Text("Duyulan (${vm.source.label})", style = MaterialTheme.typography.labelLarge)
        Text(vm.heard.ifBlank { "—" }, style = MaterialTheme.typography.titleLarge)
        Text("Çeviri (${vm.source.other.label})", style = MaterialTheme.typography.labelLarge)
        Text(vm.translated.ifBlank { "—" }, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        Text("Konuşma geçmişi (${vm.history.size})", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = ::share, enabled = vm.history.isNotEmpty()) { Text("Paylaş") }
            Button(onClick = vm::clearHistory, enabled = vm.history.isNotEmpty()) { Text("Temizle") }
        }
        if (vm.history.isEmpty()) {
            Text("Henüz konuşma yok.", style = MaterialTheme.typography.bodyMedium)
        }
        vm.history.asReversed().forEach { e ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${e.lang.label}: ${e.original}", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "→ ${e.lang.other.label}: ${e.translation ?: "çevriliyor..."}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Tanı: ${vm.debug.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall)
    }
}
