# Durum

**Güncel faz:** 2 TAMAMLANDI (kullanıcı testi geçti, v0.2.10) -> sıradaki: Faz 3

## Tamamlanan
- Faz 1: iskelet, CI, dokümanlar
- Faz 2: tek telefonda sürekli dinleme -> çeviri -> sesli okuma (Türkçe <-> English), v0.2.10
  - Tanıma yöntemi sırası: cihaz-içi (Android 13+) > standart-offline > standart-online; dil başına çalışan yöntem hatırlanır
  - Cihaz-içi dil paketi yoksa Android 14+'ta uygulama içinden indirilir
  - Kendi konuşma-bitti tespiti (susma süresi kaydırıcısı), okuma hızı kaydırıcısı
  - Çeviri modelleri açılışta arka planda iner (ekranda durum satırı)
  - Ekranda tanı satırı (hata ayıklama)
  - Sabit debug imzası: güncellemeler üstüne kurulur (`app/debug.keystore`)

## Kullanıcı testi sonucu (Faz 2)
Android 16 telefonda Türkçe ve English çalıştı ("Hi Mommy" -> "Merhaba anne").

## Bilinen notlar
- Uygulama kaldırılıp kurulursa Android verisini siler: çeviri modelleri ve hatırlanan yöntem yeniden iner/öğrenilir.
- Android 13 altında cihaz-içi paket indirme yok; standart yöntem denenir (başarısı telefona bağlı).
- Bulut ortamında Android SDK yok; derleme GitHub Actions'ta doğrulanır.
- Drive aracı 10 MB üstünü yükleyemiyor; APK'lar sohbetten dosya olarak verilir.

## Sıradaki
Faz 3 - Nearby Connections ile iki telefon eşleştirme (metin gönder/al). Test için iki Android telefon gerekir.
