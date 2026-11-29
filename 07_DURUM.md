# Durum

**Güncel faz:** 2 - Tek telefon prototipi (kod yazıldı, CI ve kullanıcı testi bekleniyor)

## Tamamlanan
- Faz 1: iskelet, CI, dokümanlar (kullanıcı APK'yı kurdu, açıldı)
- Faz 2: iki düğme (Türkçe konuş / Speak English) -> SpeechRecognizer (offline tercihli, kısmi sonuç) -> ML Kit çeviri (model ilk seferde indirilir) -> TextToSpeech

## Test bulguları (Faz 2)
- Türkçe -> İngilizce çalıştı. İngilizce konuşmada "dil paketi yüklü değil" hatası: v0.2.1 ile çevrimiçi yedek eklendi.

- v0.2.2 testi: Türkçe->İngilizce çalıştı ama sesli okuma çok hızlı; İngilizce düğmesi "Konuşma hatası (11)" verdi. v0.2.3: okuma hızı 0.8x + kaydırıcı, hata 11 için gecikmeli yeniden deneme.

- v0.2.3 testi: İngilizce düzeldi (Android 16 telefon). İstek: konuşma bitince çeviri otomatik. v0.2.4: sürekli dinleme + model ön indirme.

- v0.2.5 testi: otomatik bitişte çeviri hiç gelmiyor. v0.2.6: Durdur çevirir + sonuç gelmezse kısmi metin çevrilir + ekranda "Tanı" satırı (kök neden için).

- v0.2.6 testi (Android 16, ekran görüntüsü): Tanı satırı "başla > hata 11 > başla > hazır > hata 7 > başla > hata 11": servis başlar başlamaz kopuyor. v0.2.7: tanıyıcı yeniden kullanımı + yöntem sırası.

- v0.2.7 testi: Türkçe tanıma (cihaz-içi) çalıştı ama çeviri ekranda görünmedi (çeviri aşaması takılıyor, nedeni bilinmiyor; model indirme şüphesi). İngilizce: cihaz-içi 13, offline 13, online 11 sonra çalıştı; yöntem arama uzun sürüyor. v0.2.8: yöntem kalıcı hatırlanır, çeviri/model durumu ekranda.
- Not: CI her derlemede farklı debug imzası kullanıyorsa güncelleme üstüne kurulmaz / veri silinir (modeller yeniden iner). Kalıcı çözüm: sabit debug keystore (CLAUDE.md kuralı nedeniyle kullanıcı onayı gerekir).

- v0.2.9: sabit debug imzası. Bu sürümden itibaren güncellemeler üstüne kurulur (veri ve modeller korunur). Eski (rastgele imzalı) sürümden geçişte uygulamayı BİR KEZ kaldırmak gerekir. Kaldırıp yeniden kurunca Android uygulama verisini siler: çeviri modelleri (~60 MB) ve hatırlanan tanıma yöntemi sıfırlanır; uygulama açılınca modelleri kendi indirir (ekranda durum satırı).

- v0.2.9 testi: Türkçe çalıştı (cihaz-içi). İngilizce: cihaz-içi paketi yok (13), standart-online ses duyuyor ama kısmi sonuç yok, hata 7. v0.2.10: İngilizce cihaz-içi paketi triggerModelDownload ile indirilir (Android 14+).

## APK dağıtımı
Güncel APK'lar kullanıcının Google Drive klasörüne yüklenir (dosya adı: bridgetalk-vX.Y.Z.apk).

## Not
Bulut ortamında Android SDK yok; derleme yalnızca GitHub Actions'ta doğrulanır.

## Kullanıcı testi (Faz 2)
APK: GitHub > Actions > faz-2-prototip çalışması > Artifacts. İlk açılışta mikrofon izni ver, internet açık olsun (çeviri modeli ~30 MB iner).
1. Türkçe düğmesine bas, Türkçe bir cümle söyle: "Duyulan" kutusunda doğru çıkıyor mu?
2. İngilizce çeviri doğru mu, telefon sesli okuyor mu?
3. İngilizce düğmesiyle ters yönü dene.
4. Uçak modunda (modeller inince) çalışıyor mu?
5. Hata mesajı çıkarsa tam metnini yaz.

## Sıradaki
Faz 3 - Nearby Connections ile iki telefon eşleştirme
