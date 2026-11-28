# Bridgetalk

İki telefon arasında gerçek zamanlı konuşma çevirisi. Herkes kendi dilinde konuşur, karşı tarafın sözünü kendi dilinde telefon hoparlöründen veya Bluetooth kulaklıktan dinler.

- Başlangıç dil çifti: Türkçe <-> İngilizce
- Platform: Android (8.0+), sonra iPhone
- Mimari: her telefon kendi STT -> çeviri -> TTS hattını cihazda çalıştırır; telefonlar arasında yalnızca metin gider.

**Durum:** Faz 1 (iskelet). Ayrıntı: [07_DURUM.md](07_DURUM.md), plan: [docs/YOL_PLANI.md](docs/YOL_PLANI.md).

## APK nasıl alınır
GitHub > Actions sekmesi > son "Android CI" çalışması > Artifacts > `bridgetalk-debug-apk`. İndirip telefona kurun (bilinmeyen kaynaklardan kuruluma izin gerekir).

Lisans: açık kaynak lisansı yoktur; tüm hakları saklıdır.
