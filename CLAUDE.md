# Bridgetalk - Çalışma Kuralları

Android'de iki telefon arası gerçek zamanlı konuşma çevirisi (başlangıç: Türkçe <-> İngilizce).

## Kurallar
- Dil: Kotlin + Jetpack Compose. minSdk 21 (öncelik: en düşük Android sürümü; API 21 üstü çağrı sürüm kontrolüyle korunur). Paket: `com.bridgetalk.app`.
- Offline öncelikli: ML Kit Translate, Android SpeechRecognizer, TextToSpeech. Bulut yalnızca isteğe bağlı yedek.
- Telefonlar arası yalnızca METİN gider (Nearby Connections); ses gitmez.
- Her fazın sonunda `07_DURUM.md` ve `updates.txt` güncellenir.
- Faz bitince kullanıcının elle test sonuçları beklenir; sonraki faza onsuz geçilmez.
- Gizli anahtar, yayın keystore'u, `local.properties` repoya girmez. TEK İSTİSNA: herkese açık, sabit DEBUG anahtarı `app/debug.keystore` (şifre `android`); CI APK'ları aynı imzayı taşısın diye kullanıcı onayıyla eklendi.
- Kullanıcıya Türkçe yanıt verilir. Öncelikler: en düşük minSdk ve en az token (kısa, verimli çalış); önce Türkçe-İngilizce, sonra diğer yaygın diller.
- Plan: `docs/YOL_PLANI.md`. Durum: `07_DURUM.md`.
