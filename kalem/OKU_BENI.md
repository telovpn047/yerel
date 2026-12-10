# Kalem Kaydır

Galaxy S24 Ultra'nın S Pen'i ile TikTok, Instagram Reels, YouTube Shorts gibi uygulamalarda videoları kaydırmak için küçük bir Android uygulaması.

## Ne yapar
- Seçili uygulama açılınca ekranın kenarında küçük bir **▲ ♥ ▼** paneli belirir, uygulamadan çıkınca kaybolur.
- **▼** sonraki video, **▲** önceki video, **♥** beğen (ortaya çift dokunur).
- **Dokunmadan kaydırma:** kalem ucunu düğmenin üzerinde ekrana değdirmeden tut (süre ayarlanabilir).
- Kalem havadayken düğmenin üzerinde **yan tuşa basmak** anında tetikler.
- Panel sürüklenebilir, uzun basınca küçülür. Boyut, görünürlük, kaydırma hızı ve mesafesi ayarlanabilir.
- Hızlı ayarlar kutucuğu: **Kalem paneli** (aç/kapat).
- İnternet izni yok, ekran içeriğini okumaz, hiçbir veri toplamaz.

## İki sürüm
| | `KalemKaydir-shizuku.apk` | `KalemKaydir.apk` (ana sürüm) |
|---|---|---|
| Kaydırma yöntemi | Shizuku (ADB yetkisi) | Erişilebilirlik servisi |
| Play Protect | Engellemez | Engelleyebilir |
| Ek uygulama | Shizuku (Play Store, ücretsiz) | Yok |
| Ses tuşlarıyla kaydırma | Yok | Var |
| Yeniden başlatınca | Shizuku'yu bir kez başlat | Bir şey gerekmez |

## Kurulum (ana sürüm)
1. Play Store → profil → Play Protect → ⚙️ → "Uygulamaları Play Protect ile tara"yı geçici kapat.
2. `KalemKaydir.apk`'yı kur, taramayı tekrar aç.
3. Ayarlar → Uygulamalar → Kalem Kaydır → ⋮ → **Kısıtlı ayarlara izin ver**.
4. Ayarlar → Erişilebilirlik → Yüklü uygulamalar → Kalem Kaydır → aç.

## Kurulum (Shizuku sürümü)
1. Play Store'dan **Shizuku**'yu yükle.
2. Shizuku'yu aç → **Kablosuz hata ayıklama ile başlat** (Wi-Fi açık olmalı):
   - Ayarlar → Telefon hakkında → Yazılım bilgileri → **Yapım numarası**'na 7 kez dokun (Geliştirici seçenekleri açılır).
   - Shizuku'da **Eşleştirme**'ye bas, sonra Geliştirici seçenekleri → **Kablosuz hata ayıklama** → **Eşleştirme koduyla cihaz eşleştir**. Çıkan kodu Shizuku bildirimine yaz.
   - Shizuku'ya dön → **Başlat**.
3. `KalemKaydir-shizuku.apk`'yı kur ve aç. Kurulum kartındaki adımları sırayla yap:
   Shizuku izni → diğer uygulamaların üzerinde gösterme → (isteğe bağlı) kullanım erişimi.
4. TikTok'u aç, panel görünür.

Telefon yeniden başlarsa Shizuku'yu açıp tekrar **Başlat**'a basman yeterli (eşleştirme bir kez yapılır).

APK'lar GitHub Actions ile derlenir (`.github/workflows/kalem.yml`), `kalem/` klasöründe değişiklik olunca otomatik çalışır.
