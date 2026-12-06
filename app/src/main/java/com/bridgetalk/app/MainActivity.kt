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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Switch(checked = vm.bargeIn, onCheckedChange = vm::updateBargeIn)
            Text(
                "Araya girme: okurken konuşursan okuma durur (kulaklıkla kullan; hoparlörde telefon kendi sesini duyup kesilebilir)",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
        }
        VoicePicker(vm, Lang.TR)
        VoicePicker(vm, Lang.EN)
        NamesSection(vm)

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

@Composable
private fun VoicePicker(vm: TranslateViewModel, lang: Lang) {
    var open by remember { mutableStateOf(false) }
    val options = vm.voices[lang].orEmpty()
    val chosen = options.firstOrNull { it.name == vm.selectedVoice[lang] }
    Column {
        Text("Ses (${lang.label})", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                OutlinedButton(onClick = { open = true }, enabled = options.isNotEmpty()) {
                    Text(chosen?.label ?: if (options.isEmpty()) "Ses bulunamadı" else "Varsayılan ses")
                }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    DropdownMenuItem(text = { Text("Varsayılan ses") }, onClick = {
                        vm.selectVoice(lang, null)
                        open = false
                    })
                    options.forEach { o ->
                        DropdownMenuItem(text = { Text(o.label) }, onClick = {
                            vm.selectVoice(lang, o.name)
                            open = false
                        })
                    }
                }
            }
            Button(onClick = { vm.previewVoice(lang) }, enabled = options.isNotEmpty()) { Text("Dene") }
        }
    }
}

@Composable
private fun NamesSection(vm: TranslateViewModel) {
    var field by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Çevrilmeyecek isimler", style = MaterialTheme.typography.labelLarge)
        Text(
            "Barış, Umut gibi hem isim hem sözcük olanları ekle; çeviride olduğu gibi kalsın.",
            style = MaterialTheme.typography.bodySmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = field,
                onValueChange = { field = it },
                singleLine = true,
                label = { Text("İsim") },
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { vm.addName(field); field = "" }, enabled = field.isNotBlank()) { Text("Ekle") }
        }
        if (vm.introducedNames.isNotEmpty()) {
            Text("Kaydedilen isimler (bu konuşma)", style = MaterialTheme.typography.labelLarge)
            vm.introducedNames.forEach { n ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(n, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = { vm.removeIntroduced(n) }) { Text("Sil") }
                }
            }
        }
        vm.protectedNames.forEach { n ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(n, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                TextButton(onClick = { vm.removeName(n) }) { Text("Sil") }
            }
        }
    }
}
