# Durum

**Güncel faz:** 4 (kod yazıldı, CI ve kullanıcı testi bekleniyor, v0.4.0). Faz 3 (eşleştirme) ikinci telefon olmadığı için kullanıcı kararıyla ertelendi.

## Tamamlanan
- Faz 1: iskelet, CI, dokümanlar
- Faz 2: tek telefonda sürekli dinleme -> çeviri -> sesli okuma (Türkçe <-> English), v0.2.10
  - Tanıma yöntemi sırası: cihaz-içi (Android 13+) > standart-offline > standart-online; dil başına çalışan yöntem hatırlanır
  - Cihaz-içi dil paketi yoksa Android 14+'ta uygulama içinden indirilir
  - Kendi konuşma-bitti tespiti (susma süresi kaydırıcısı), okuma hızı kaydırıcısı
  - Çeviri modelleri açılışta arka planda iner (ekranda durum satırı)
  - Ekranda tanı satırı (hata ayıklama)
  - Sabit debug imzası: güncellemeler üstüne kurulur (`app/debug.keystore`)

- Faz 4 (v0.4.0): konuşma geçmişi (orijinal + çeviri, kalıcı), "Paylaş" ile tüm görüşmeyi metin olarak paylaşma, "Temizle"; `Transport` arayüzü + `LoopbackTransport` (Faz 3'te Nearby Connections ile değişecek)

## Kullanıcı testi (Faz 4)
1. Birkaç cümle konuş (Türkçe ve English karışık): geçmiş listesinde orijinal ve çeviri çiftleri görünüyor mu (en yeni üstte)?
2. Uygulamayı tamamen kapatıp aç: geçmiş duruyor mu?
3. "Paylaş": WhatsApp/Notlar'a düzgün metin düşüyor mu (saat, dil, orijinal, çeviri)?
4. "Temizle" geçmişi siliyor mu?
5. Faz 2'deki konuşma/çeviri/okuma hâlâ çalışıyor mu?

## Kullanıcı testi sonucu (Faz 2)
Android 16 telefonda Türkçe ve English çalıştı ("Hi Mommy" -> "Merhaba anne").

## Faz 4 sonrası (v0.4.6)
- minSdk 26 -> 21 (kullanıcı önceliği); CI'da lint NewApi denetimi.
- İsim algılama altyapısı: `NameData` (dil başına veri), `NameDetector` (bağlam puanlaması), TR+EN kuralları, zıt çift testleri. Yeni dil = yeni veri sabiti.

## v0.4.8 (kullanıcı testi bekliyor)
- Selamlama sonrası sözcük isim sayılır (merhaba Yağmur, hi Hope); konuşma hafızası: bir kez isim sayılan kelime aynı konuşmada sonraki cümlelerde de isim (olumsuz sinyaller ağır basar; Temizle sıfırlar).
- Test: "Merhaba Yağmur nasılsın" -> "Hello Yağmur, how are you"; sonra "bunu yağmur söyledi" -> isim korunur; "yağmur yağıyor" -> rain.
- Planlı: kişi listesi + "Bu bir isim" düzeltmesi; Faz 3'te karşı telefon adı.

## v0.4.9 (kullanıcı testi bekliyor)
- Tanıtılan isimler: "adım Rüzgar", "my name is Dawn", "call me Sky" (zayıf: "ben Ayşe", "I'm Mark", yalnızca baş harf büyükse) listede olmasa da konuşma boyunca korunur; Temizle sıfırlar. Kalıcı kişi listesi hâlâ planlı.

## v0.4.10 (kullanıcı testi bekliyor)
- Toplu tanıtma: "benim adım Ali, onun adı Ayşe", "buradaki isimler şunlar Ali, Ayşe ve Can", "the names are Ali and Dawn" -> tüm isimler hafızaya alınır (konuşma boyunca; Temizle sıfırlar).

## v0.4.11 (kullanıcı testi bekliyor)
- Tanıtma kalıpları: TR ismim/ismin/ismi/adım/adın/adı, "de/da" dolgusu, "seninkisi Yunus" (aynı cümlede isim sözcüğü varsa); EN my/your/his/her/its/our/their name is, call him/her, named, he/she is X (büyük harfle).
- Ayarlarda "Kaydedilen isimler (bu konuşma)" listesi (Sil ile); tanı satırında "korunan isimler".
- Test: "benim ismim Rıdvan, senin ismin Yunus, onun ismi Ali"; "my name is Rıdvan, his name is Yunus".

## v0.4.12 (kullanıcı testi bekliyor)
- İsim yazım düzeltme: konuşma tanıma bilinen ismi yanlış yazarsa (Radvan, Ridvan) kayıtlı isimle eşleşir (1 harf fark, 5+ harf). Kayıtlı isim yoksa düzeltemez: Ayarlar'dan elle yazımı ekle.
- Zamir bağlamı (TR->EN): "benim halam iyidir. O konuşkandır" -> "She is talkative". Cinsiyet ipucu: halam/teyze/abla/anne/kız.. (kadın), amca/dayı/abi/baba/oğlum.. (erkek); 4 cümle geçerli, Temizle sıfırlar. İsimlerin cinsiyeti bilinmiyor.

## v0.4.13-0.4.14 (kullanıcı testi bekliyor)
- Yazım düzeltme: ünsüz iskeleti aynıysa (en az 4 ünsüz) eşleşir: rudevan/radvan/ridvan -> Rıdvan (kayıtlı isim gerekir).
- Tanıtma kalıbı: cümlenin tamamı "benim adım X, senin adın Y" / "my name is X, your name is Y" ise ML Kit'e gitmeden kesin çeviri (IntroTemplate). Başka söz de varsa normal çeviri.

## Karar (2026-12-06): model/bulut kararı sonraya
İsim/zamir sorunu için cihazda ~2,5 GB model (hakem) veya bulut modeli seçenekleri konuşuldu; karar sonraya bırakıldı. Şimdilik kural tabanlı v0.4.14 + elle isim listesi. Ayrıntı: docs/BUYUK_MODEL_KARARI.md, docs/MALIYET.md.

## Karar (2026-12-05): bedava yol, yalnızca TR+EN
Başlangıçta yalnızca mevcut hat (ML Kit + Android STT/TTS + kurallar), sıfır harcama. Başka dil ve bulut şimdilik yok. Model/bulut seçenekleri ve maliyetler: `docs/BUYUK_MODEL_KARARI.md`, `docs/MALIYET.md` (gerçek kullanıcı/gelir gelince yeniden bakılır).

## Bilinen notlar
- Uygulama kaldırılıp kurulursa Android verisini siler: çeviri modelleri ve hatırlanan yöntem yeniden iner/öğrenilir.
- Android 13 altında cihaz-içi paket indirme yok; standart yöntem denenir (başarısı telefona bağlı).
- Bulut ortamında Android SDK yok; derleme GitHub Actions'ta doğrulanır.
- Drive aracı 10 MB üstünü yükleyemiyor; APK'lar sohbetten dosya olarak verilir.

## Sıradaki
Faz 3 - Nearby Connections ile iki telefon eşleştirme (`Transport` arayüzünün gerçek uygulaması). Test için iki Android telefon gerekir. Sonra Faz 5: Bluetooth.
