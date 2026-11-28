package com.bridgetalk.app

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.common.model.DownloadConditions
import java.util.Locale

/**
 * Faz 2: tek telefonda konuşma tanıma -> çeviri -> sesli okuma.
 * Tüm metotlar ana (UI) iş parçacığından çağrılmalıdır.
 */
class TranslateViewModel(app: Application) : AndroidViewModel(app) {

    var source by mutableStateOf(Lang.TR)
        private set
    var heard by mutableStateOf("")
        private set
    var translated by mutableStateOf("")
        private set
    var status by mutableStateOf("Hazır. Bir düğmeye basıp konuş.")
        private set
    var listening by mutableStateOf(false)
        private set
    var speechRate by mutableStateOf(0.8f)
        private set

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val translators = HashMap<String, Translator>()

    init {
        tts = TextToSpeech(app) { code -> ttsReady = code == TextToSpeech.SUCCESS }
    }

    private var offlineMode = true
    private var retries = 0
    private val handler = Handler(Looper.getMainLooper())

    fun setRate(rate: Float) {
        speechRate = rate
    }

    fun startListening(lang: Lang) {
        offlineMode = true
        retries = 0
        begin(lang)
    }

    private fun begin(lang: Lang) {
        val ctx = getApplication<Application>()
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            status = "Bu telefonda konuşma tanıma servisi yok."
            return
        }
        tts?.stop() // kendi sesimizi dinlememek için
        source = lang
        heard = ""
        translated = ""
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(ctx).apply {
            setRecognitionListener(listener)
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang.tag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, offlineMode)
        }
        recognizer?.startListening(intent)
        listening = true
        status = "Dinliyorum (${lang.label})..."
    }

    fun stopListening() {
        recognizer?.stopListening()
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {
            status = "Anlaşılıyor..."
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
            if (!text.isNullOrBlank()) heard = text
        }

        override fun onResults(results: Bundle?) {
            listening = false
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
            if (text.isNullOrBlank()) {
                status = "Bir şey duyulmadı, tekrar dene."
                return
            }
            heard = text
            translate(text, source)
        }

        override fun onError(error: Int) {
            // Çevrimdışı paket yoksa (12, 13), ağ hatası veya servis kopması (11):
            // kısa gecikmeyle, çevrimiçi modla en fazla 2 kez yeniden dene.
            val retryable = error == 11 || error == 12 || error == 13 ||
                error == SpeechRecognizer.ERROR_NETWORK ||
                error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
            if (retryable && retries < 2) {
                retries++
                offlineMode = false
                status = "Tanıyıcı yeniden başlatılıyor, internetle dinleyeceğim..."
                val lang = source
                handler.postDelayed({ begin(lang) }, 400)
                return
            }
            listening = false
            status = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Bir şey duyulmadı, tekrar dene."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mikrofon izni gerekli."
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Ağ hatası (çevrimdışı dil paketi yüklü olmayabilir)."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Tanıyıcı meşgul, tekrar dene."
                11 -> "Konuşma tanıma servisi koptu (kod 11). Telefonda Google uygulamasını güncelleyip tekrar dene."
                12, 13 -> "${source.label} konuşma tanıma bu telefonda yüklü değil (dil paketi indir)."
                else -> "Konuşma tanıma hatası (kod $error)."
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun translatorFor(from: Lang, to: Lang): Translator =
        translators.getOrPut("${from.mlkit}>${to.mlkit}") {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(from.mlkit)
                    .setTargetLanguage(to.mlkit)
                    .build()
            )
        }

    private fun translate(text: String, from: Lang) {
        val to = from.other
        val translator = translatorFor(from, to)
        status = "Çeviri modeli hazırlanıyor (ilk seferde indirilir)..."
        translator.downloadModelIfNeeded(DownloadConditions.Builder().build())
            .addOnSuccessListener {
                status = "Çevriliyor..."
                translator.translate(text)
                    .addOnSuccessListener { out ->
                        translated = out
                        status = "Okunuyor (${to.label})..."
                        speak(out, to)
                    }
                    .addOnFailureListener { status = "Çeviri hatası: ${it.message}" }
            }
            .addOnFailureListener {
                status = "Model indirilemedi (internet gerekli): ${it.message}"
            }
    }

    private fun speak(text: String, lang: Lang) {
        val engine = tts
        if (engine == null || !ttsReady) {
            status = "Sesli okuma henüz hazır değil."
            return
        }
        val r = engine.setLanguage(Locale.forLanguageTag(lang.tag))
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            status = "${lang.label} ses verisi yüklü değil (telefon ayarlarından indir)."
            return
        }
        engine.setSpeechRate(speechRate)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "bridgetalk")
        status = "Bitti. Tekrar konuşabilirsin."
    }

    override fun onCleared() {
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        tts?.shutdown()
        translators.values.forEach { it.close() }
    }
}
