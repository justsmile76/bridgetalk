# Yol Planı

1. **Kurulum:** repo, iskelet, CI, boş APK.
2. **Tek telefon prototipi:** SpeechRecognizer (tr/en) -> ML Kit çeviri -> TextToSpeech. Test: Türkçe ses tanınıyor mu, çeviri doğru mu.
3. **Eşleştirme:** Nearby Connections ile iki telefon bağlanır, metin gider/gelir.
4. **Görüşme kaydı ve çeviri:** her cümle orijinal + çeviriyle geçmişe yazılır, kalıcıdır, görüşme sonunda metin olarak paylaşılır. `Transport` katmanı eklendi (şimdilik aynı telefona dönen sahte sürüm). *Faz 3 (eşleştirme) kullanıcı kararıyla Faz 4'ten sonraya bırakıldı: ikinci telefon yok.*
5. **Bluetooth:** kulaklık ses yönlendirmesi, mikrofon/hoparlör seçimi.
6. **Akışlı çeviri:** kısmi sonuçlarla düşük gecikme; yankı önleme.
7. **Sağlamlık:** arka plan, ağ kopması, gürültü, farklı cihazlar.
8. **Beta sürüm:** imzalı APK, geri bildirim turu.
9. **iPhone:** Apple Speech, Translation, AVSpeechSynthesizer.

Sonra: İspanyolca, Almanca, Fransızca, Arapça, Rusça, Çince.

Her faz sonunda kullanıcı cihazda elle test eder; sonuçlara göre düzeltilir.
