<p align="center"><img src="docs/assets/banner.svg" alt="Vitrin" width="100%"></p>

<h1 align="center">Vitrin</h1>
<p align="center"><b>Release'lerin, vitrinde.</b><br>Kendi GitHub release'lerindeki APK'lar için kişisel bir Android uygulama mağazası.</p>

<p align="center">
  <a href="https://github.com/firatnexus/vitrin/actions/workflows/build.yml"><img alt="Derleme" src="https://github.com/firatnexus/vitrin/actions/workflows/build.yml/badge.svg"></a>
  <a href="https://github.com/firatnexus/vitrin/releases/latest"><img alt="Release" src="https://img.shields.io/github/v/release/firatnexus/vitrin?include_prereleases&label=release"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84">
  <img alt="Kotlin + Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF">
  <a href="LICENSE"><img alt="MIT" src="https://img.shields.io/badge/lisans-MIT-E0482B"></a>
</p>

<p align="center"><a href="README.md">English</a> · <b>Türkçe</b></p>

> Vitrin **GitHub ile bağlantılı resmi bir uygulama değildir**. GitHub, Inc. tarafından onaylanmamış veya desteklenmemektedir.

## Ne yapar

Vitrin, GitHub'da **sana ait** repoları okur, içinde `.apk` olan en son release'i bulur ve bunları bir
uygulama mağazası gibi gösterir: göz at, release notlarını oku, README'deki ekran görüntülerini gör,
indir, sistem yükleyicisiyle kur ve yeni sürüm yayınlandığında bildirim al.

## Ekran görüntüleri

> Yer tutucu — gerçek cihaz ekran görüntüleri daha sonra eklenecek. Bilerek sahte görsel kullanılmadı.

| Bugün | Detay | Güncellemeler | Ayarlar |
|---|---|---|---|
| _görüntü bekleniyor_ | _görüntü bekleniyor_ | _görüntü bekleniyor_ | _görüntü bekleniyor_ |

## Özellikler

- **Bugün** — kaydırılabilir, parallax'lı büyük öne çıkan kartla (en son güncellenen uygulama) editoryal
  ana sayfa; *Yeni çıkanlar*, *Güncellemeler var* ve *Tüm uygulamalar* bölümleri.
- **Keşfet** — son release'inde en az bir `.apk` bulunan, sana ait tüm repolar (public ve private, tüm
  sayfalar). Başka hesaplara ait repolar asla listelenmez ve kurulmaz.
- **Detay** — ad, sürüm, boyut, tarih, Markdown release notları (uzun notlar ~8 satırdan sonra
  "Devamını oku" ile açılır), `docs/screenshots/` klasöründen ya da README'den alınan **dikey telefon
  ekran görüntüleri** galerisi (banner, logo, rozet, SVG ve yatay görseller elenir; uygun görsel yoksa
  bölüm hiç gösterilmez), eski sürümler ve düğmenin neden Güncelle / Aç dediğinin açıklaması.
- **Kurulum** — ilerleme halkalı, iptal edilebilir indirme; GitHub'ın yayınladığı asset digest'ine karşı
  SHA-256 doğrulaması; Android `PackageInstaller`. **Her kurulumda sistem onayı gelir**, hiçbir şey
  sessizce kurulmaz. "Bilinmeyen uygulamaları yükle" izni yoksa ayara yönlendiren net bir ekran.
- **Al / Güncelle / Aç** durumu paket adı, versionCode, versionName ve — iki release aynı sürümü
  içeriyorsa — kurulu dosyanın SHA-256'sı ile belirlenir. Etiket ile APK içindeki sürüm farklıysa
  gösterilir ("Etiket v2.0.1 · uygulama 2.0.0 (kod 2)"). Ön sürümler (rc, beta, alpha) "Ön sürüm"
  rozeti alır ve ayarlardan açılmadıkça güncelleme sayılmaz.
- **Gerçek ad ve ikonlar** — kurulu uygulamanın launcher etiketi, yoksa README başlığı, yoksa
  güzelleştirilmiş repo adı. İkonlar kurulu uygulamadan, repodaki bir PNG'den ya da release APK'sının
  HTTP Range istekleriyle okunan birkaç kilobaytından gelir (bkz. [DESIGN.md](docs/DESIGN.md#real-app-icons-v020)).
- **Güncellemeler sekmesi + arka plan kontrolü** (WorkManager: kapalı / 6 / 12 / 24 saat) ve
  “mira-atlas v0.2.0 hazır” gibi bildirimler. Ayarlarda MIUI / HyperOS pil rehberi.
- **İmza uyuşmazlığı** kurulumdan önce tespit edilir ve açıklanır: “Bu sürüm farklı anahtarla imzalanmış,
  önce eskisini kaldırman gerekir.” — sistem kaldırma ekranına giden düğmeyle.
- **Kendi güncellemesi** — Vitrin kendini `firatnexus/vitrin` release'lerinden diğer uygulamalar gibi günceller.
- ETag / koşullu isteklerle **çevrimdışı önbellek**; geçersiz token, eksik yetki, istek sınırı ve internet
  yok durumları için net hata mesajları.
- **Profil** — Bugün ekranındaki avatara dokun: ad, bio, konum/şirket/bağlantı; uygulama / kurulu /
  indirme sayıları, tüm repolardaki son 5 yayın ve profil README'si (sadece metin ve bağlantılar,
  daraltılmış başlar). "GitHub'da aç", "Token'ı değiştir" ve "Çıkış yap" burada.
- **Beş koyu palet** (Gece mürekkebi — varsayılan, Kakao, OLED siyah, Koyu orman, Grafit), her
  birinin uyumlu açık hali var; tüm metin çiftleri WCAG AA, birim testlerle denetlenir. Bkz. `docs/DESIGN.md`.
- **Xiaomi / Redmi / POCO** telefonlarda tek bir "Arka planda çalışmasına izin ver" düğmesi (pil
  muafiyeti yoksa görünür).
- **Türkçe ve İngilizce** (sistem diline uyar, ayarlardan değiştirilebilir), koyu ve açık tema,
  **animasyonları azalt** desteği.

## Nasıl çalışır

1. Token ile `GET /user` ve `GET /user/repos?affiliation=owner` (tüm sayfalar).
2. Her repo için `GET /repos/{owner}/{repo}/releases`; `.apk` içeren en yeni release seçilir.
3. Yanıtlar `ETag` ile diskte saklanır; sonraki istek `If-None-Match` ile gider (`304` istek sınırından düşmez).
4. İndirme, release asset API'si (`Accept: application/octet-stream`) üzerinden yapılır ve GitHub'ın
   release CDN'ine yönlendirilir. Token yalnızca `api.github.com`'a gönderilir, CDN'e asla.
5. Her yenilemeden sonra Vitrin yeni release APK'larının manifestini HTTP Range istekleriyle okur
   (paket adı, versionCode/versionName, etiket, ikon); dosyanın tamamını indirmez.
6. İnen APK'nın SHA-256'sı alınır ve GitHub'ın asset için yayınladığı `digest` ile (varsa) karşılaştırılır,
   paket adı/sürüm/imza okunur, ardından `PackageInstaller`'a verilir.

## Kurulum

1. Telefonundan [son release'i](https://github.com/firatnexus/vitrin/releases/latest) aç ve
   `vitrin-x.y.z.apk` dosyasını indir.
2. Android sorduğunda tarayıcına / dosya yöneticine bilinmeyen uygulama kurma izni ver.
3. Vitrin'i aç ve bir token yapıştır (aşağıya bak).

Derlemeler bu repodaki sabit bir anahtarla imzalanır; böylece yeni sürümler eskilerin üzerine güncelleme olarak kurulur.

## Token oluşturma

**Fine-grained personal access token** kullan:

1. GitHub → **Settings** → **Developer settings** → **Personal access tokens** → **Fine-grained tokens** → **Generate new token**
   ([doğrudan bağlantı](https://github.com/settings/personal-access-tokens/new)).
2. **Resource owner:** kendi hesabın. **Repository access:** *All repositories* (ya da yalnızca Vitrin'de görmek istediklerin).
3. **Repository permissions:**
   - **Contents → Read-only**
   - **Metadata → Read-only** (otomatik eklenir)
   - başka hiçbir şey.
4. Oluştur, kopyala, Vitrin'e yapıştır.

## Gizlilik ve güvenlik

- Token, **Android Keystore**'da tutulan bir AES-GCM anahtarıyla şifrelenir ve yalnızca cihazda saklanır. Asla log'a yazılmaz.
- Ağ trafiği HTTPS üzerinden yalnızca `api.github.com` ve GitHub'ın release/içerik sunucularına
  (`*.github.com`, `*.githubusercontent.com`) gider. Başka her adres kodda reddedilir; şifresiz trafik kapalıdır.
- Analitik, reklam, hata raporlayıcı veya üçüncü taraf servis yok.
- `allowBackup` kapalı; token bulut yedeklerine kopyalanmaz.
- Vitrin GitHub'dan yalnızca okur, hiçbir repoya yazmaz.
- Hangi uygulamalarının hangi sürümle kurulu olduğunu görebilmek için `QUERY_ALL_PACKAGES` izni ister.

## İmza uyuşmazlığı

Android bir güncellemeyi yalnızca kurulu uygulamayla **aynı anahtarla** imzalanmışsa kurar. Bir release
farklı bir anahtarla imzalanmışsa (örneğin başka bir makinede üretilmiş debug derlemesi) Vitrin şunu
gösterir: *“Bu sürüm farklı anahtarla imzalanmış, önce eskisini kaldırman gerekir.”* ve sistem kaldırma
ekranını açar. Kaldırmak o uygulamanın verilerini siler.

## Kaynaktan derleme

Bilgisayar gerekmez: GitHub Actions her push ve pull request'i derler (`.github/workflows/build.yml`):

- JDK 17 ile `./gradlew testReleaseUnitTest assembleRelease` (R8, kaynak küçültme, baseline profile),
  artifact'lar 3 gün saklanır.
- Gradle önbelleği yalnızca `main`'de yazılır.
- `v*` etiketi atıldığında `vitrin-<sürüm>.apk` GitHub Release'e eklenir.

Yerelde (isteğe bağlı): JDK 17 ve Android SDK (API 35) ile `./gradlew assembleRelease`.
Release derlemeleri repodaki sabit anahtarla (`app/debug.keystore`) imzalanır; eski Vitrin
sürümlerinin üzerine güncelleme olarak kurulur.

## Teknoloji

Kotlin 2.1 · Jetpack Compose (Material 3, paylaşılan öğe geçişleri) · Navigation Compose · WorkManager ·
DataStore · kotlinx.serialization · OkHttp · Coil · AndroidX Palette · Android Keystore. Hilt ve Room yok.
minSdk 26, targetSdk 35. Yazı tipleri: Instrument Serif, Instrument Sans, JetBrains Mono (SIL OFL).
Tasarım notları: [docs/DESIGN.md](docs/DESIGN.md).

## Yol haritası

- Bu README'ye gerçek ekran görüntüleri
- Uygulama sabitleme / gizleme, birden çok APK arasında seçim (ABI bölmeleri)
- Uygulama bazında ön sürüm kanalı (şimdilik tek bir genel ayar)
- İsteğe bağlı release imzalı derlemeler

## Lisans

[MIT](LICENSE) © firatnexus
