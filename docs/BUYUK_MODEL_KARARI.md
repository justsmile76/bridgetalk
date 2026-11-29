# Büyük model / bağlam sorunu: karar notu

**Sorun:** ML Kit (çevrimdışı) ismi/kelimeyi bağlamdan ayırt edemiyor ("Barış okula gitti" -> "Peace went to school", "Özgür" -> "Freedom").
**Kullanıcı kararı:** Çevrimdışı kalınacak; bulut zorunlu olmayacak. Telefon: Samsung A53 5G, 8 GB RAM, Android 16 (Exynos 1280, orta seviye, Gemini Nano yok).

## Seçilen yön: "isim hakemi" (çeviri değil, sınıflandırma)
1. Cümlede belirsiz kelime (Barış, Özgür, Umut, Deniz, Yağmur, Ceren...) varsa küçük yerel model sorulur: "Bu cümlede X isim mi, sözcük mü?"
2. Model tek kelime döner: İSİM / SÖZCÜK.
3. İSİM ise mevcut yer-tutucu korumasıyla (Glossary.protect) ML Kit çevirir.
Avantaj: çıktı 1 kelime => hızlı; çeviri ML Kit'te kalır (uydurma riski yok); çevrimdışı; 0 TL.
Yedek: model yok/yavaşsa kural + kullanıcı isim listesi.

## Aşamalar (her biri sonrakine kapı)
1. **Bedava, hemen:** belirsiz isim kuralları (özne + geçmiş zaman fiil, "arkadaşım/abim" sonrası), sözlük büyütme, "Çeviri yanlış" düğmesi + hatırlama.
2. **Ölçüm (A53):** hakem prototipi: 30 cümlelik test seti, model yükleme süresi, cevap süresi, RAM, doğruluk. Eşik: cevap <= ~2 sn ve kural tabanından belirgin iyi.
3. **Karar:** eşik geçilirse isteğe bağlı "gelişmiş mod"; geçilmezse sırayla: ev bilgisayarı (Ollama, 0 TL, yalnız evde) -> yalnız belirsiz cümlelerde token başı bulut (varsayılan kapalı, gizlilik uyarılı).

## Maliyet özeti (yaklaşık; fiyatlar doğrulanmadı)
- 7/24 kiralık GPU: ~$100-300/ay (sabit) => mantıksız.
- Serverless GPU: ~$3-30/ay (soğuk açılışa bağlı).
- Token başı küçük model: kuruşlar; Haiku sınıfı: ayda birkaç dolar (tüm cümleler), yalnız belirsiz cümlelerde < $1.
- Telefon/ev bilgisayarı: 0 TL.

## Açık sorular
- Model seçimi: çeviriye özel TranslateGemma sınıflandırma için ideal olmayabilir; genel amaçlı küçük Gemma (1B-4B) daha uygun. LİSANS kontrol edilmeli (ticari/reklam kullanımı hedefi).
- Çalışma motoru: LiteRT / llama.cpp; model indirme yöneticisi (0,6-2,5 GB).
- A53'te gerçek hız ölçülmedi (tahmin: 4B için cümle çevirisi saniyeler-onlarca saniye).
