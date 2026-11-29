package com.bridgetalk.app

/** İki telefon arasında giden tek mesaj: söylenen dil + o dildeki metin (ses gitmez). */
data class WireMessage(val lang: Lang, val text: String)

/**
 * Telefonlar arası taşıma katmanı. Faz 3'te Nearby Connections ile gerçeklenecek;
 * uygulamanın geri kalanı yalnızca bu arayüzü bilir.
 */
interface Transport {
    var onReceive: ((WireMessage) -> Unit)?
    fun send(msg: WireMessage)
}

/** Tek telefonda test için: gönderilen mesaj aynı telefona geri gelir. */
class LoopbackTransport : Transport {
    override var onReceive: ((WireMessage) -> Unit)? = null
    override fun send(msg: WireMessage) {
        onReceive?.invoke(msg)
    }
}
