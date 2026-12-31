# ÜmitTerminal

[Termux](https://github.com/termux/termux-app) tabanlı Android terminali. Python ve pip APK'nın içindedir.
Paket adı `com.umterm` olduğu için Termux ile yan yana kurulur.

## APK nasıl alınır

Termux'ta (zip'i indirdikten sonra):

```sh
# İndirilenler'de: zip, umitlauncher*.jks, anahtar bilgisi .txt
termux-setup-storage
pkg install -y unzip
cd ~ && unzip -o ~/storage/downloads/UmitTerminal_premium_v11.zip
bash ~/UmitTerminal/gonder.sh
```

GitHub'daki **Actions** sekmesinde derleme bitince APK **Releases** sayfasında olur.

- `UmitTerminal_arm64-v8a.apk`: yeni telefonlar (ör. Samsung A80)
- `UmitTerminal_armeabi-v7a.apk`: 32 bit TV box

## Python dosyası çalıştırma

- Sol menüden **PY Çalıştır** ile dosya seçin.
- Dosya yöneticisinde `.py` dosyasına "Birlikte aç → ÜmitTerminal" deyin.
- Terminalde `python dosya.py` yazın.

Telefondaki klasörlerden yerinde çalıştırmak (yanındaki modüllerle birlikte) için bir kez
`termux-setup-storage` yazın. Ek kütüphane için `pip install requests` gibi.

## Nasıl çalışıyor

Termux paketleri `/data/data/com.termux` yoluna göre derlenmiştir. `com.umterm` aynı uzunlukta
olduğundan `tools/umit_yama.py` bu yolu dosyaların içinde değiştirir:

- Derlemede: Termux'un resmi `generate-bootstraps.sh` betiğiyle üretilen zip'e uygulanır.
- Telefonda: `pkg`/`apt` ile inen her paket kurulmadan önce yamalanır (apt kancası).
  Paketi elle `dpkg -i` ile kuracaksanız önce `umit-yama paket.deb` çalıştırın.

## Eklentiler

Releases sayfasındaki `UmitTerminal_Api.apk`, `_Boot.apk`, `_Widget.apk` dosyalarını kurun.
Termux'un kendi eklenti APK'ları çalışmaz; bunları kullanın.

- API: terminalde `pkg install termux-api`, sonra ör. `termux-battery-status`.
- Boot: uygulamayı bir kez açın, betikleri `~/.termux/boot/` içine koyun.
- Widget: betikleri `~/.shortcuts/` içine koyup ana ekrana widget ekleyin.

## İmza

APK'lar ÜmitTerminal anahtarıyla imzalanır ve uygulama başka imzayla açılmaz.
Anahtarı (`.jks`) ve şifre dosyasını depoya koymayın; yedeğini saklayın.
Test anahtarıyla imzalı eski sürüm kuruluysa önce yedek alıp kaldırın.

## Bilinen sınırlar

- zip/jar/apk, gzip, xz, bz2 ve tar içleri yamalanır; zstd ve 7z yamalanmaz.
- Arşiv içindeki bir DEX'in dizgi sırası bozulacaksa o DEX değiştirilmez.
- `pip`/`npm` ile inen dosyalar yamalanmaz (yalnızca `apt`/`pkg` paketleri).

Lisans: GPLv3 (bkz. `LICENSE.md`).
