# Sunucu / bulut maliyeti (tahmin, 2026-12)

Kaynaklar birbirini tutmuyor; kesin fiyat için ai.google.dev/pricing ve runpod.io/pricing'e bakın.

## Birim fiyatlar
- API (Gemini Flash-Lite sınıfı): 1M token için ~0,25-0,30 $ girdi, ~1,50-2,50 $ çıktı.
- Cümle (talimat dahil ~150 token girdi, ~30 çıktı): ~0,00008-0,00012 $ -> 1000 cümle ~0,1 $.
- Kiralık GPU: sunucusuz ~0,7-1,1 $/saat; sürekli açık ~250 $/ay (topluluk 4090) - 700 $/ay (L4).
- Oracle Free: 0 $, yalnızca CPU (küçük hakem modeli).

## Aylık senaryolar (kullanıcı başına günde 50 cümle = ayda 1500)
| Kullanıcı | Cümle/ay | API (hepsi bulut) | API (%10 belirsiz cümle) | Kiralık GPU |
|---|---|---|---|---|
| 100 | 150 bin | 12-18 $ | 1,2-1,8 $ | 250-700 $ |
| 1.000 | 1,5 milyon | 120-180 $ | 12-18 $ | 250-700 $ |
| 10.000 | 15 milyon | 1.200-1.800 $ | 120-180 $ | 250-700 $ (tek GPU yetmeyebilir) |

Başabaş: GPU (~250 $) ancak ayda ~2-3 milyon bulut cümlesinden sonra API'den ucuzlar.

## Karar
Varsayılan ML Kit + kurallar (0 $); güçlü telefonda yerel model (0 $); bulut API yalnızca isteğe bağlı, belirsiz cümlede, ara sunucu + kullanıcı başına günlük sınır; kendi GPU yalnızca trafik büyürse.
