# Kalem Kaydır

Galaxy S24 Ultra'nın S Pen'i ile TikTok, Instagram Reels, YouTube Shorts gibi uygulamalarda videoları kaydırmak için küçük bir Android uygulaması.

## Ne yapar
- Seçili uygulama açılınca ekranın kenarında küçük bir **▲ ♥ ▼** paneli belirir, uygulamadan çıkınca kaybolur.
- **▼** sonraki video, **▲** önceki video, **♥** beğen (ortaya çift dokunur).
- **Dokunmadan kaydırma:** kalem ucunu düğmenin üzerinde ekrana değdirmeden tut (süre ayarlanabilir).
- Kalem havadayken düğmenin üzerinde **yan tuşa basmak** anında tetikler.
- İsteğe bağlı: **ses tuşlarıyla** kaydırma (sadece seçili uygulamalarda), medya / Page Up-Down / ok tuşları (Bluetooth kumanda, klavye, Air Actions).
- Panel sürüklenebilir, uzun basınca küçülür. Boyut, görünürlük, kaydırma hızı ve mesafesi ayarlanabilir.
- Hızlı ayarlar kutucuğu: **Kalem paneli** (aç/kapat).
- İnternet izni yok, ekran içeriğini okumaz, hiçbir veri toplamaz.

## Kurulum
1. GitHub → **Releases** → en son `Kalem Kaydır` → `KalemKaydir.apk` indir ve kur.
2. Uygulamayı aç → **Erişilebilirlik ayarlarını aç** → Yüklü uygulamalar → **Kalem Kaydır** → aç.
3. "Kısıtlanmış ayar" uyarısı çıkarsa (Android 13+ dışarıdan yüklenen uygulamalar için):
   uygulamadaki **Uygulama bilgisi** → sağ üst **⋮** → **Kısıtlanmış ayarlara izin ver** → 2. adımı tekrarla.
4. TikTok'u aç, panel görünür.

APK GitHub Actions ile derlenir (`.github/workflows/kalem.yml`), `kalem/` klasöründe değişiklik olunca otomatik çalışır.
