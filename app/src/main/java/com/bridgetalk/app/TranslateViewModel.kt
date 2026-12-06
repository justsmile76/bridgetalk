package com.bridgetalk.app

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.ModelDownloadListener
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.common.model.DownloadConditions
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executor

/**
 * Faz 2/4: tek telefonda konuşma tanıma -> çeviri -> sesli okuma.
 * Sürekli dinleme: okuma bitince aynı dilde yeniden dinler; [stopAll] ile durur.
 * Tüm metotlar ana (UI) iş parçacığından çağrılmalıdır.
 */
/** Ses seçicide gösterilen TTS sesi. */
data class VoiceOption(val name: String, val label: String)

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
    /** Konuşma bitti sayılması için sessizlik süresi (ms). */
    var silenceMs by mutableStateOf(1200f)
        private set
    /** Dil başına kullanılabilir TTS sesleri (kaliteye göre sıralı). */
    var voices by mutableStateOf<Map<Lang, List<VoiceOption>>>(emptyMap())
        private set
    /** Dil başına seçilen ses adı; yoksa motorun varsayılan sesi. */
    var selectedVoice by mutableStateOf<Map<Lang, String>>(emptyMap())
        private set
    /** Araya girme: okurken konuşmaya başlarsan okuma durur. */
    var bargeIn by mutableStateOf(false)
        private set
    /** Çevrilmeyecek özel isimler (Barış gibi hem isim hem sözcük olanlar). */
    /** Konuşma hafızası: bu konuşmada bağlamdan isim sayılanlar ([clearHistory] ile sıfırlanır). */
    private val sessionNames = LinkedHashSet<String>()
    /** Kişilerin konuşma başında kendini tanıttığı isimler: her cümlede korunur ([clearHistory] ile sıfırlanır). */
    private var lastGender: Char? = null
    private var genderAge = 99
    var introducedNames by mutableStateOf(listOf<String>())
        private set
    fun removeIntroduced(name: String) { introducedNames = introducedNames - name }
    var protectedNames by mutableStateOf(listOf("Barış"))
        private set
    /** Çeviri modellerinin indirme durumu (ilk açılışta uzun sürebilir). */
    var modelStatus by mutableStateOf("Çeviri modelleri: indiriliyor (ilk açılışta ~1 dk sürebilir)...")
        private set
    /** Tanı satırı: son tanıyıcı olayları (hata ayıklama için). */
    var debug by mutableStateOf("")
        private set
    /** Sürekli dinleme açık mı (dinleme, çeviri veya okuma sırasında true). */
    var continuous by mutableStateOf(false)
        private set

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val translators = HashMap<String, Translator>()

    init {
        tts = TextToSpeech(app) { code ->
            ttsReady = code == TextToSpeech.SUCCESS
            if (ttsReady) refreshVoices()
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    handler.post { if (!listening) restartSoon(400) }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    handler.post { if (!listening) restartSoon(400) }
                }
            })
        }
        // Çeviri modellerini uygulama açılınca arka planda indir (sessizce).
        prefetch(Lang.TR, Lang.EN)
        prefetch(Lang.EN, Lang.TR)
    }

    private var modelsReady = 0

    private fun prefetch(from: Lang, to: Lang) {
        translatorFor(from, to).downloadModelIfNeeded(DownloadConditions.Builder().build())
            .addOnSuccessListener {
                modelsReady++
                modelStatus = if (modelsReady >= 2) "Çeviri modelleri: hazır ✓"
                else "Çeviri modelleri: $modelsReady/2 hazır, diğeri iniyor..."
            }
            .addOnFailureListener {
                modelStatus = "Çeviri modelleri indirilemedi (internet gerekli): ${it.message}"
            }
    }

    // --- Faz 4: konuşma geçmişi ve taşıma katmanı ---
    val history = mutableStateListOf<Entry>()

    /** Şimdilik aynı telefona geri döner; Faz 3'te Nearby Connections ile değişecek. */
    private val transport: Transport = LoopbackTransport()

    private fun receive(msg: WireMessage) {
        translate(msg.text, msg.lang)
    }

    fun clearHistory() {
        history.clear()
        sessionNames.clear()
        introducedNames = emptyList()
        lastGender = null
        genderAge = 99
        saveHistory()
    }

    /** Görüşmenin tamamını, orijinal ve çevirisiyle düz metin olarak verir. */
    fun transcript(): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        return history.joinToString("\n\n") { e ->
            val to = e.lang.other
            "[${fmt.format(Date(e.timeMs))}] ${e.lang.label}: ${e.original}\n" +
                "            → ${to.label}: ${e.translation ?: "(çevrilemedi)"}"
        }
    }

    private fun saveHistory() {
        val arr = JSONArray()
        history.forEach {
            arr.put(
                JSONObject()
                    .put("lang", it.lang.name)
                    .put("original", it.original)
                    .put("translation", it.translation ?: JSONObject.NULL)
                    .put("time", it.timeMs)
            )
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }

    private fun loadHistory() {
        runCatching {
            val arr = JSONArray(prefs.getString("history", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                history.add(
                    Entry(
                        Lang.valueOf(o.getString("lang")),
                        o.getString("original"),
                        if (o.isNull("translation")) null else o.getString("translation"),
                        o.getLong("time"),
                    )
                )
            }
        }
    }

    // Dil başına çalışan tanıma yöntemini kalıcı hatırla (her seferinde baştan denemesin).
    private val prefs = app.getSharedPreferences("bridgetalk", Context.MODE_PRIVATE)

    private fun savedMode(lang: Lang): Mode? {
        val name = prefs.getString("mode_${lang.name}", null) ?: return null
        return Mode.values().firstOrNull { it.name == name }
    }

    private fun saveMode(lang: Lang, m: Mode) {
        prefs.edit().putString("mode_${lang.name}", m.name).apply()
    }

    init {
        loadHistory()
        transport.onReceive = ::receive
        bargeIn = prefs.getBoolean("barge", false)
        prefs.getString("names", null)?.let { saved ->
            protectedNames = saved.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        }
        Lang.values().forEach { l ->
            prefs.getString("voice_${l.name}", null)?.let { selectedVoice = selectedVoice + (l to it) }
        }
    }

    /** Konuşma tanıma yöntemleri; hata olursa sırayla bir sonrakine geçilir. */
    private enum class Mode(val label: String) {
        ON_DEVICE("cihaz-içi"),
        STD_OFFLINE("standart-offline"),
        STD_ONLINE("standart-online"),
    }

    private fun modes(): List<Mode> = buildList {
        val ctx = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= 33 && SpeechRecognizer.isOnDeviceRecognitionAvailable(ctx)) {
            add(Mode.ON_DEVICE)
        }
        add(Mode.STD_OFFLINE)
        add(Mode.STD_ONLINE)
    }

    private var mode = Mode.STD_OFFLINE
    private var recognizerMode: Mode? = null
    private var retries = 0
    private val handler = Handler(Looper.getMainLooper())

    private val events = ArrayDeque<String>()
    private fun dbg(msg: String) {
        events.addLast(msg)
        while (events.size > 8) events.removeFirst()
        debug = events.joinToString(" > ")
    }

    // Kendi bitiş tespitimiz: metin silenceMs boyunca değişmezse sonucu iste.
    private val endpoint = Runnable {
        if (continuous && listening && sessionText.isNotBlank() && !waitingFinal) {
            dbg("sessizlik: bitir")
            requestFinal(stop = false)
        }
    }

    private var waitingFinal = false
    private var stopAfter = false

    /** Yalnızca BU dinleme oturumunda duyulan metin; ekrandaki eski cümle ([heard]) yeniden çevrilmesin diye ayrı tutulur. */
    private var sessionText = ""
    private var speechSeq = 0
    private var lastAcceptedSeq = -1

    // Tanıyıcı stopListening'den sonra sonuç vermezse eldeki kısmi metni çevir.
    private val fallback = Runnable {
        if (waitingFinal) {
            dbg("sonuç gelmedi: kısmi metin")
            recognizer?.cancel()
            finishWith(sessionText)
        }
    }

    private fun requestFinal(stop: Boolean) {
        waitingFinal = true
        stopAfter = stop
        recognizer?.stopListening()
        handler.postDelayed(fallback, 1500)
    }

    private var lastFinishText = ""
    private var lastFinishAt = 0L

    private fun finishWith(text: String) {
        handler.removeCallbacks(fallback)
        handler.removeCallbacks(endpoint)
        waitingFinal = false
        listening = false
        val stopNow = stopAfter
        stopAfter = false
        if (stopNow) continuous = false
        if (text.isBlank()) {
            if (continuous) restartSoon(500) else status = "Durduruldu."
            return
        }
        val now = System.currentTimeMillis()
        val key = text.trim().lowercase()
        if (key == lastFinishText && (speechSeq == lastAcceptedSeq || now - lastFinishAt < 2000)) {
            dbg("aynı cümle tekrar geldi, yok sayıldı")
            return
        }
        lastFinishText = key
        lastFinishAt = now
        lastAcceptedSeq = speechSeq
        heard = text
        transport.send(WireMessage(source, text))
    }

    fun setSilence(ms: Float) {
        silenceMs = ms
    }

    fun setRate(rate: Float) {
        speechRate = rate
    }

    fun startListening(lang: Lang) {
        continuous = true
        val available = modes()
        mode = savedMode(lang)?.takeIf { it in available } ?: available.first()
        retries = 0
        begin(lang, clear = true, stopTts = true)
    }

    /** Durdur: o ana kadar söylenenleri çevirip sonra durur; çevirecek metin yoksa hemen durur. */
    fun stopAll() {
        if (listening && sessionText.isNotBlank() && !waitingFinal) {
            status = "Bitiriliyor, çeviriyorum..."
            requestFinal(stop = true)
            return
        }
        hardStop()
    }

    private fun hardStop() {
        continuous = false
        waitingFinal = false
        stopAfter = false
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        recognizer = null
        tts?.stop()
        listening = false
        status = "Durduruldu. Bir düğmeye basıp tekrar başlat."
    }

    private fun restartSoon(delayMs: Long) {
        if (!continuous) return
        handler.postDelayed({ if (continuous && !listening) begin(source, clear = false) }, delayMs)
    }

    private var lastIntent: Intent? = null
    private val packTried = HashSet<Lang>()

    private fun buildIntent(lang: Lang): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang.tag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, mode == Mode.STD_OFFLINE)
        }

    /**
     * Cihaz-içi tanıyıcıda dil paketi yoksa (hata 12/13) Android 14+'ta paketi uygulamanın
     * içinden indirir; bitince cihaz-içi yöntemle yeniden dener. Olmazsa sıradaki yönteme geçer.
     */
    private fun downloadPack(lang: Lang) {
        val rec = recognizer
        val intent = lastIntent
        if (rec == null || intent == null || Build.VERSION.SDK_INT < 34) {
            fallbackAfterPack(lang)
            return
        }
        dbg("paket indirme isteği")
        status = "${lang.label} ses tanıma paketi indiriliyor..."
        rec.triggerModelDownload(
            intent,
            Executor { handler.post(it) },
            object : ModelDownloadListener {
                override fun onProgress(completedPercent: Int) {
                    if (continuous) status = "${lang.label} ses tanıma paketi indiriliyor %$completedPercent..."
                }

                override fun onSuccess() {
                    if (!continuous) return
                    dbg("paket hazır")
                    status = "${lang.label} paketi hazır, dinliyorum..."
                    mode = Mode.ON_DEVICE
                    retries = 0
                    handler.postDelayed({ if (continuous) begin(lang, clear = false) }, 500)
                }

                override fun onScheduled() {
                    if (continuous) status = "${lang.label} paketi indirmesi sıraya alındı (Wi-Fi gerekebilir)..."
                }

                override fun onError(error: Int) {
                    dbg("paket indirilemedi $error")
                    if (continuous) fallbackAfterPack(lang)
                }
            },
        )
    }

    private fun fallbackAfterPack(lang: Lang) {
        mode = Mode.STD_OFFLINE
        retries = 0
        status = "Paket indirilemedi, standart yöntemi deniyorum..."
        handler.postDelayed({ if (continuous) begin(lang, clear = false) }, 500)
    }

    private fun begin(lang: Lang, clear: Boolean = true, stopTts: Boolean = false) {
        val ctx = getApplication<Application>()
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            status = "Bu telefonda konuşma tanıma servisi yok."
            return
        }
        if (stopTts) tts?.stop() // düğmeye basınca eski okumayı kes
        source = lang
        if (clear) {
            heard = ""
            translated = ""
        }
        handler.removeCallbacks(endpoint)
        sessionText = ""
        // Aynı yöntemle çalışan tanıyıcıyı yeniden kullan; sürekli yok edip oluşturmak servisi koparıyor (hata 11).
        if (recognizer == null || recognizerMode != mode) {
            recognizer?.destroy()
            recognizer = if (mode == Mode.ON_DEVICE && Build.VERSION.SDK_INT >= 33) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(ctx)
            } else {
                SpeechRecognizer.createSpeechRecognizer(ctx)
            }.apply { setRecognitionListener(listener) }
            recognizerMode = mode
        }
        val intent = buildIntent(lang)
        lastIntent = intent
        recognizer?.startListening(intent)
        dbg("başla(${mode.label})")
        listening = true
        status = "Dinliyorum (${lang.label})..."
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { dbg("hazır") }
        override fun onBeginningOfSpeech() {
            speechSeq++
            dbg("ses başladı")
        }
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {
            dbg("ses bitti")
            if (listening) status = "Anlaşılıyor..."
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
            if (!text.isNullOrBlank()) {
                if (sessionText.isBlank()) dbg("kısmi sonuç geldi")
                if (bargeIn && tts?.isSpeaking == true) {
                    tts?.stop()
                    dbg("araya girildi: okuma kesildi")
                }
                heard = text
                sessionText = text
                handler.removeCallbacks(endpoint)
                handler.postDelayed(endpoint, silenceMs.toLong())
            }
        }

        override fun onResults(results: Bundle?) {
            handler.removeCallbacks(endpoint)
            if (!continuous && !waitingFinal) return
            if (!listening && !waitingFinal) {
                dbg("yinelenen sonuç yok sayıldı")
                return
            }
            retries = 0
            saveMode(source, mode)
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
            dbg("sonuç: ${if (text.isNullOrBlank()) "boş" else "var"}")
            finishWith(if (text.isNullOrBlank() && waitingFinal) sessionText else text.orEmpty())
        }

        override fun onError(error: Int) {
            handler.removeCallbacks(endpoint)
            dbg("hata $error")
            if (waitingFinal) {
                finishWith(sessionText)
                return
            }
            if (!continuous) return
            // Servis koptu (11), dil paketi yok (12, 13) veya ağ hatası:
            // önce taze tanıyıcıyla bir kez dene, olmazsa sıradaki yönteme geç.
            val recoverable = error == 11 || error == 12 || error == 13 ||
                error == SpeechRecognizer.ERROR_NETWORK ||
                error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
            if (recoverable) {
                val lang = source
                if ((error == 12 || error == 13) && mode == Mode.ON_DEVICE &&
                    Build.VERSION.SDK_INT >= 34 && packTried.add(lang)
                ) {
                    downloadPack(lang)
                    return
                }
                if (error == 11 && retries < 1) {
                    retries++
                    status = "Tanıyıcı servisi koptu, yeniden bağlanıyorum..."
                    handler.postDelayed({
                        recognizer?.destroy()
                        recognizer = null
                        if (continuous) begin(lang, clear = false)
                    }, 1000)
                    return
                }
                val list = modes()
                val next = list.getOrNull(list.indexOf(mode) + 1)
                if (next != null) {
                    mode = next
                    retries = 0
                    status = "Başka tanıma yöntemi deniyorum (${next.label})..."
                    handler.postDelayed({ if (continuous) begin(lang, clear = false) }, 800)
                    return
                }
            }
            listening = false
            // Sessizlik / eşleşme yok / meşgul: sürekli modda sessizce yeniden dinle.
            if (error == SpeechRecognizer.ERROR_NO_MATCH ||
                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
            ) {
                restartSoon(500)
                return
            }
            if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                restartSoon(800)
                return
            }
            continuous = false // diğer hatalarda döngüye girmemek için dur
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
        val stamp = System.currentTimeMillis()
        history.add(Entry(from, text, null, stamp))
        saveHistory()

        // 1) Bilinen günlük kalıpsa hazır çeviri: modele gitmez.
        val direct = Glossary.exact(text, from == Lang.TR)
        if (direct != null) {
            dbg("sözlük: hazır çeviri")
            onTranslated(direct, stamp, to)
            return
        }
        // 2) Argo/kısaltmaları standart söyleyişe çevirip modele ver.
        val prepared = Glossary.prepare(text, from == Lang.TR)
        if (prepared != text) dbg("sözlük: düzeltildi")

        // Zamir bağlamı: önceki cümlelerde cinsiyeti belli biri geçtiyse "o" ona göre çevrilir
        val gCur = Pronoun.genderOf(text, from.tag.substringBefore('-'))
        if (gCur != null) { lastGender = gCur; genderAge = 0 } else genderAge++
        val gender = gCur ?: if (genderAge <= 4) lastGender else null

        // Bilinen ismin yanlış yazımını düzelt ("Radvan" -> "Rıdvan"), sonra isimleri yakala
        val canon = NameMatch.canonicalize(prepared, protectedNames + introducedNames)
        if (canon != prepared) dbg("isim yazımı düzeltildi")
        // Hem isim hem sözcük olanları bağlamdan yakala + kullanıcının listesi
        val detected = NameDetector.detect(canon, from.tag.substringBefore('-'), sessionNames)
        sessionNames.addAll(detected)
        if (detected.isNotEmpty()) dbg("isim bulundu: ${detected.joinToString()}")
        val lang2 = from.tag.substringBefore('-')
        val intro = NameDetector.introduced(canon, lang2)
        if (intro.isNotEmpty()) dbg("tanıtılan isim: ${intro.joinToString()}")
        introducedNames = (introducedNames + intro).distinctBy { it.lowercase() }
            .filter { n -> protectedNames.none { it.equals(n, ignoreCase = true) } }
        val allNames = (protectedNames + introducedNames + detected).distinctBy { it.lowercase() }
        val prot = Glossary.protect(canon, allNames, from == Lang.TR)
        if (prot.text != canon) dbg("isim korundu")
        dbg("korunan isimler: ${allNames.joinToString().ifEmpty { "-" }}")
        // 3) Cümlenin tamamı tanıtmaysa ("benim adım X, senin adın Y") modele gitmeden kesin çeviri
        val tpl = IntroTemplate.render(canon, from == Lang.TR, gender)
        if (tpl != null) {
            dbg("tanıtma kalıbı: hazır çeviri")
            onTranslated(tpl, stamp, to)
            return
        }

        val translator = translatorFor(from, to)
        status = "Çeviri modeli hazırlanıyor (ilk seferde indirilir)..."
        dbg("çeviri: model bekleniyor")
        translator.downloadModelIfNeeded(DownloadConditions.Builder().build())
            .addOnSuccessListener {
                status = "Çevriliyor..."
                dbg("çeviri: model hazır")
                translator.translate(prot.text)
                    .addOnSuccessListener { out ->
                        val res = prot.restore(out)
                        val fixed = if (from == Lang.TR) Pronoun.fix(res, text, gender) else res
                        if (fixed != res) dbg("zamir bağlamdan düzeltildi")
                        onTranslated(fixed, stamp, to)
                    }
                    .addOnFailureListener {
                        dbg("çeviri hatası")
                        continuous = false
                        status = "Çeviri hatası: ${it.message}"
                    }
            }
            .addOnFailureListener {
                dbg("model indirilemedi")
                continuous = false
                status = "Model indirilemedi (internet gerekli): ${it.message}"
            }
    }

    /** Çeviri hazır: ekrana, geçmişe yaz ve sesli oku. */
    private fun onTranslated(raw: String, stamp: Long, to: Lang) {
        dbg("çeviri bitti")
        val out = raw.replaceFirstChar { c -> c.toString().uppercase(Locale.forLanguageTag(to.tag)) }
        translated = out
        val idx = history.indexOfFirst { it.timeMs == stamp }
        if (idx >= 0) {
            history[idx] = history[idx].copy(translation = out)
            saveHistory()
        }
        status = "Okunuyor (${to.label})..."
        speak(out, to)
    }

    private var lastSpoken = ""
    private var lastSpokenAt = 0L

    private fun applyVoice(engine: TextToSpeech, lang: Lang): Boolean {
        val r = engine.setLanguage(Locale.forLanguageTag(lang.tag))
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) return false
        val name = selectedVoice[lang]
        if (name != null) {
            engine.voices?.firstOrNull { it.name == name }?.let { engine.voice = it }
        }
        return true
    }

    private fun refreshVoices() {
        val engine = tts ?: return
        val all = runCatching { engine.voices }.getOrNull().orEmpty()
        voices = Lang.values().associateWith { lang ->
            val code = lang.tag.substringBefore('-')
            all.filter {
                it.locale.language == code &&
                    !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
            }
                .sortedWith(compareByDescending<android.speech.tts.Voice> { it.quality }.thenBy { it.name })
                .mapIndexed { i, v ->
                    val q = when {
                        v.quality >= 500 -> "çok yüksek"
                        v.quality >= 400 -> "yüksek"
                        v.quality >= 300 -> "normal"
                        else -> "düşük"
                    }
                    val net = if (v.isNetworkConnectionRequired) ", internet" else ", çevrimdışı"
                    VoiceOption(v.name, "${i + 1}. ${v.locale.displayCountry.ifBlank { v.locale.language }} - $q$net")
                }
        }
    }

    fun selectVoice(lang: Lang, name: String?) {
        selectedVoice = if (name == null) selectedVoice - lang else selectedVoice + (lang to name)
        prefs.edit().apply {
            if (name == null) remove("voice_${lang.name}") else putString("voice_${lang.name}", name)
        }.apply()
    }

    fun previewVoice(lang: Lang) {
        val engine = tts ?: return
        if (!ttsReady || !applyVoice(engine, lang)) {
            status = "${lang.label} ses verisi yüklü değil."
            return
        }
        engine.setSpeechRate(speechRate)
        lastSpoken = ""
        engine.speak(
            if (lang == Lang.TR) "Merhaba, ben Bridgetalk. Bu şekilde konuşuyorum."
            else "Hello, I am Bridgetalk. This is how I sound.",
            TextToSpeech.QUEUE_FLUSH, null, "preview",
        )
    }

    fun addName(name: String) {
        val n = name.trim()
        if (n.isEmpty() || protectedNames.size >= 8 || protectedNames.any { it.equals(n, ignoreCase = true) }) return
        protectedNames = protectedNames + n
        saveNames()
    }

    fun removeName(name: String) {
        protectedNames = protectedNames - name
        saveNames()
    }

    private fun saveNames() {
        prefs.edit().putString("names", protectedNames.joinToString("|")).apply()
    }

    fun updateBargeIn(on: Boolean) {
        bargeIn = on
        prefs.edit().putBoolean("barge", on).apply()
    }

    private fun speak(text: String, lang: Lang) {
        val engine = tts
        if (engine == null || !ttsReady) {
            continuous = false
            status = "Sesli okuma henüz hazır değil."
            return
        }
        if (!applyVoice(engine, lang)) {
            continuous = false
            status = "${lang.label} ses verisi yüklü değil (telefon ayarlarından indir)."
            return
        }
        engine.setSpeechRate(speechRate)
        val nowMs = System.currentTimeMillis()
        if (text == lastSpoken && (engine.isSpeaking || nowMs - lastSpokenAt < 3000)) {
            dbg("aynı çeviri tekrar okunmadı")
            return
        }
        lastSpoken = text
        lastSpokenAt = nowMs
        dbg("okunuyor")
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "bridgetalk")
        if (bargeIn && continuous) {
            // Okurken de dinle: kullanıcı konuşmaya başlarsa okuma kesilir.
            handler.postDelayed({
                if (continuous && !listening && bargeIn) begin(source, clear = false)
            }, 400)
        }
        status = "Okunuyor (${lang.label}). Bitince ${source.label} dinlemeye devam ederim."
    }

    override fun onCleared() {
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        tts?.shutdown()
        translators.values.forEach { it.close() }
    }
}
