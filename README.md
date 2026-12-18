# SunucuLobi (Paper 1.21.11)

Aternos sunucun için lobi plugin'i. Yaptıkları:

- Oyuncu girince lobiye ışınlar, hotbar'a **Oyun Seçici** pusulası verir
- Pusulaya sağ tıklayınca (veya `/oyunlar`) **oyun seçme menüsü** açılır: Bedwars, Skyblock, SkyWars, Survival Games
- Lobi koruması: blok kırma/koyma, hasar, açlık, mob doğması kapalı; hep gündüz; boşluğa düşeni geri ışınlar
- Lobide yan panel (scoreboard), giriş/çıkış mesajı
- Her şey `config.yml` içinden değiştirilebilir

## Komutlar

| Komut | Ne yapar | Yetki |
|---|---|---|
| `/lobi` (`/hub`) | Lobiye ışınlar | herkes |
| `/oyunlar` | Oyun menüsünü açar | herkes |
| `/setlobi` | Bulunduğun yeri lobi spawn'ı yapar | `lobi.admin` |
| `/lobireload` | config.yml'i yeniden yükler | `lobi.admin` |

Lobide yapı kurmak için: OP ol ve yaratıcı moda geç.

## 1) Derleme (jar dosyasını elde etme)

**Kolay yol, bilgisayara bir şey kurmadan (GitHub):**
1. github.com'da ücretsiz hesap aç, yeni bir repo oluştur.
2. Bu klasördeki tüm dosyaları (`.github` klasörü dahil) repoya yükle.
3. Repoda **Actions** sekmesine gir, "Plugin Derle" çalışınca bitmesini bekle.
4. Çalışmanın içinden **SunucuLobi** artifact'ını indir, içinden `SunucuLobi.jar` çıkar.

**Kendi bilgisayarında:** Java 21 ve Maven kurulu olsun, klasörde `mvn package` çalıştır. Jar `target/SunucuLobi.jar` olarak çıkar.

## 2) Aternos'a kurulum

1. Aternos'ta yazılımın **Paper**, sürümün **1.21.11** olduğundan emin ol.
2. Sunucuyu aç, **Dosyalar (Files)** sekmesinden `plugins` klasörüne `SunucuLobi.jar` dosyasını yükle.
3. Sunucuyu yeniden başlat. `plugins/SunucuLobi/config.yml` oluşur.
4. Lobide durup `/setlobi` yaz.

## 3) Oyunları bağlama

Bu plugin lobi ve menüyü yapar. Oyunların kendisi için ayrı pluginler kurmalısın (Aternos'un plugin listesinden veya jar yükleyerek):

- **Bedwars:** örn. BedWars1058 / BedWars2023 türü bir plugin
- **Skyblock:** örn. BentoBox + BSkyBlock
- **SkyWars / Survival Games:** istersen ilgili plugin

Sonra `config.yml` içinde `menu.games.<oyun>.command` kısmını o pluginin **gerçek komutuna** göre düzelt (ör. `bw join`, `island`). Menüye tıklayan oyuncu bu komutu kendisi yazmış gibi çalıştırır. Komutlar plugin ve sürüme göre değişir, doğru komutu o pluginin kendi belgesinden kontrol et.

Aternos'un RAM ve eşzamanlı oyuncu sınırı küçüktür. Birden fazla oyun modu ve birçok dünya birlikte ağır gelebilir, önce az sayıda oyunla dene.

## Not

Kodu yazdığım ortamdan Paper API deposuna erişemediğim için bu proje derlenip test edilmedi. Derleme sırasında bir hata çıkarsa hata mesajını bana yapıştır, düzeltirim.
