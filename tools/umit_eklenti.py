#!/usr/bin/env python3
"""apktool ile açılmış resmi Termux eklentisini ÜmitTerminal'e uyarlar.

Kullanım: umit_eklenti.py KLASOR api|boot|widget

Eklentinin kendi sınıfları da com.umterm.<ad> olur (termux-api paketi
"com.umterm.api/.TermuxApiReceiver" diye çağırır). Ana uygulamanın
sınıf adları (com.termux.app.*) olduğu gibi kalır.
"""
import pathlib
import re
import sys

# com.termux ile başlayan sınıf adı: son parça BüyükKüçük harfli
SINIF_DEGILSE = r"(?!(?:\.[a-z0-9_]+)*\.[A-Z][A-Za-z0-9]*[a-z])(?![A-Za-z0-9_])"


def donustur(metin: str, ad: str) -> str:
    metin = re.sub(rf"com/termux/{ad}(?![A-Za-z0-9_])", f"com/umterm/{ad}", metin)
    metin = re.sub(rf"com\.termux\.{ad}(?![A-Za-z0-9_])", f"com.umterm.{ad}", metin)
    return re.sub(r"com\.termux" + SINIF_DEGILSE, "com.umterm", metin)


def main(argv):
    if len(argv) != 3 or argv[2] not in ("api", "boot", "widget"):
        raise SystemExit(__doc__)
    kok, ad = pathlib.Path(argv[1]), argv[2]
    if any(kok.glob("lib/*/*.so")):
        # JNI işlev adları sınıf adına bağlıdır, sessizce bozuk APK üretme
        raise SystemExit("eklentide yerel kitaplık var; bu araç uyarlayamaz")
    degisen = 0
    for dosya in [kok / "AndroidManifest.xml", *kok.glob("res/**/*.xml"), *kok.glob("smali*/**/*.smali")]:
        eski = dosya.read_text(encoding="utf-8")
        yeni = donustur(eski, ad)
        if yeni != eski:
            dosya.write_text(yeni, encoding="utf-8")
            degisen += 1
    manifest = (kok / "AndroidManifest.xml").read_text(encoding="utf-8")
    for gerekli in (f'package="com.umterm.{ad}"', 'android:sharedUserId="com.umterm"'):
        if gerekli not in manifest:
            raise SystemExit(f"manifestte {gerekli} yok")
    print(f"{ad}: {degisen} dosya uyarlandı")


if __name__ == "__main__":
    main(sys.argv)
