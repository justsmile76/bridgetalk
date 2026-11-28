# Durum

**Güncel faz:** 1 - Repo iskeleti (kod yazıldı, CI derlemesi doğrulanacak)

## Yapıldı
- Android projesi (Kotlin, Compose, minSdk 26), boş ekran
- Gradle wrapper 8.9, GitHub Actions ile debug APK
- CLAUDE.md, README, .gitignore, yol planı

## Not
Bulut ortamında Android SDK yok; derleme yalnızca GitHub Actions'ta doğrulanır.

## Kullanıcı testi (Faz 1)
1. GitHub > Actions: son çalışma yeşil mi?
2. Artifact'taki APK telefona kuruluyor mu, "Bridgetalk" ekranı açılıyor mu?
Sonucu bildir.

## Sıradaki
Faz 2 - tek telefonda prototip (STT -> çeviri -> TTS)
