# Sistem gereksinimleri (minimum)

Kullanıcı tarafı (telefon):
- Android 5.0 (API 21) veya üstü (ML Kit ve Compose'un tabanı). API 21 üstü her çağrı sürüm kontrolüyle korunur; CI'da lint (NewApi) bunu denetler. Eski sürümlerde gerçek cihaz testi yapılmadı; Android 8 altında Bluetooth ses yönlendirmesi ve arka plan kuralları Faz 5/7'de ayrıca ele alınacak.
- Google Play Hizmetleri (Faz 3'te Nearby Connections ve ML Kit için gerekli). Huawei HMS gibi Play'siz telefonlar desteklenmez.
- İşlemci: ARM (64 bit veya 32 bit). x86 desteklenmez.
- RAM: 2 GB yeterli olmalı (Faz 6'da ölçülecek).
- Depolama: uygulama ~35-40 MB + her dil çifti için ~30 MB çeviri modeli.
- Mikrofon izni; ilk kullanımda model indirmek için internet (sonra çevrimdışı çalışır).
- Telefonda Türkçe/İngilizce konuşma tanıma ve TTS ses verisi yüklü olmalı (yoksa konuşma tanıma çevrimiçi yedeğe geçer).
- Faz 3'ten itibaren: Bluetooth + konum/yakındaki cihazlar izni (Nearby Connections).

Geliştirici tarafı: bulutta (GitHub Actions) derlenir; yerel kurulum gerekmez.
