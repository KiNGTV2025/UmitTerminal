#!/usr/bin/env python3
"""com.termux için derlenmiş dosyaları com.umterm yoluna uyarlar.

İki paket adı aynı uzunlukta olduğu için ELF dosyaları bozulmadan,
bayt düzeyinde değiştirme yapılabilir. İki yerde kullanılır:
  * derlemede:  umit_yama.py bootstrap GIRIS.zip CIKIS.zip
  * telefonda:  apt kancası olarak (stdin'den .deb yolları) veya
                umit_yama.py deb paket.deb [...]
"""
import bz2
import gzip
import hashlib
import io
import lzma
import os
import shutil
import sys
import tarfile
import tempfile
import zipfile
import zlib

ESKI = b"com.termux"
YENI = b"com.umterm"
assert len(ESKI) == len(YENI)

# Java sınıf adları paket adı değildir: uygulama ve termux-am sınıfları com.termux kalır.
KORUMA = (
    (YENI + b".termuxam", ESKI + b".termuxam"),
    (YENI + b"/" + YENI + b".app.", YENI + b"/" + ESKI + b".app."),
)


def yamala(veri: bytes) -> bytes:
    if ESKI not in veri:
        return veri
    veri = veri.replace(ESKI, YENI)
    for yanlis, dogru in KORUMA:
        veri = veri.replace(yanlis, dogru)
    return veri


def yamala_str(s: str) -> str:
    return yamala(s.encode("utf-8", "surrogateescape")).decode("utf-8", "surrogateescape")


# ---------------------------------------------------------------- arşiv içleri

SIKISTIRMALAR = (
    (b"\x1f\x8b\x08", gzip.decompress, lambda v: gzip.compress(v, 9, mtime=0)),
    (b"\xfd7zXZ\x00", lzma.decompress, lzma.compress),
    (b"BZh", bz2.decompress, bz2.compress),
)


def dex_yamala(veri: bytes) -> bytes:
    """DEX dizgi tablosu sıralı olmak zorundadır. Sıra bozulacaksa dosyaya dokunulmaz."""
    yeni = bytearray(yamala(veri))
    if bytes(yeni) == veri:
        return veri
    adet = int.from_bytes(yeni[0x38:0x3C], "little")
    tablo = int.from_bytes(yeni[0x3C:0x40], "little")
    onceki = None
    for i in range(adet):
        konum = int.from_bytes(yeni[tablo + 4 * i:tablo + 4 * i + 4], "little")
        while yeni[konum] & 0x80:  # uleb128 uzunluk
            konum += 1
        konum += 1
        ham = bytes(yeni[konum:yeni.index(0, konum)]).replace(b"\xc0\x80", b"\x00")
        dizgi = ham.decode("utf-8", "surrogatepass").encode("utf-16-be", "surrogatepass")
        if onceki is not None and dizgi <= onceki:
            print("umit-yama: dex dizgi sırası bozulacağı için atlandı", file=sys.stderr)
            return veri
        onceki = dizgi
    yeni[12:32] = hashlib.sha1(yeni[32:]).digest()
    yeni[8:12] = zlib.adler32(yeni[12:]).to_bytes(4, "little")
    return bytes(yeni)


def zip_yamala(veri: bytes, derinlik: int) -> bytes:
    """zip, jar, apk, whl: girdileri açıp yamalar."""
    with zipfile.ZipFile(io.BytesIO(veri)) as z:
        girdiler, degisti = [], False
        for b in z.infolist():
            eski = z.read(b)
            icerik = yamala_derin(eski, derinlik + 1)
            ad = yamala_str(b.filename)
            degisti |= icerik != eski or ad != b.filename
            girdiler.append((b, ad, icerik))
        if not degisti:
            return veri
        cikis = io.BytesIO()
        with zipfile.ZipFile(cikis, "w") as y:
            y.comment = z.comment
            for b, ad, icerik in girdiler:
                # Değişen bir jar'ın eski imzası geçersizdir
                if ad.startswith("META-INF/") and ad.endswith((".SF", ".RSA", ".DSA", ".EC")):
                    continue
                yeni = zipfile.ZipInfo(ad, b.date_time)
                yeni.external_attr = b.external_attr
                yeni.compress_type = b.compress_type
                y.writestr(yeni, icerik)
        return cikis.getvalue()


def yamala_derin(veri: bytes, derinlik: int = 0) -> bytes:
    """yamala() gibidir; sıkıştırılmış arşivlerin içine de girer."""
    if derinlik > 5:
        return veri
    try:
        if veri.startswith(b"dex\n"):
            return dex_yamala(veri)
        if veri.startswith(b"PK\x03\x04"):
            return zip_yamala(veri, derinlik)
        for imza, ac, kapat in SIKISTIRMALAR:
            if veri.startswith(imza):
                ham = ac(veri)
                yeni = yamala_derin(ham, derinlik + 1)
                return veri if yeni == ham else kapat(yeni)
        if veri[257:262] == b"ustar":
            # Ad değişince tar başlık toplamı da değişir: arşiv yeniden yazılır
            yeni, degisti = tar_yamala(veri, {}, False, "w", derinlik + 1)
            return yeni if degisti else veri
    except Exception as hata:  # bozuk/şifreli arşiv (ör. test verisi): olduğu gibi bırak
        print(f"umit-yama: arşiv atlandı: {hata}", file=sys.stderr)
        return veri
    return yamala(veri)


# ---------------------------------------------------------------- bootstrap zip

MOTD_DOSYASI = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "assets", "umit_motd")


def ek_dosyalar(prefix: str):
    """Bootstrap'a eklenen ÜmitTerminal dosyaları."""
    with open(os.path.abspath(__file__), "rb") as f:
        kaynak = f.read()
    with open(MOTD_DOSYASI, "rb") as f:
        motd = f.read()
    with open(os.path.join(os.path.dirname(MOTD_DOSYASI), "umit_kur.sh"), "rb") as f:
        kur = f.read()
    kanca = prefix + "/libexec/umit/apt-kanca"
    betik = prefix + "/libexec/umit/umit_yama.py"
    return {
        "libexec/umit/umit_yama.py": kaynak,
        "libexec/umit/apt-kanca": (
            f"#!{prefix}/bin/sh\nexec {prefix}/bin/python {betik} apt\n").encode(),
        "bin/umit-yama": (
            f"#!{prefix}/bin/sh\nexec {prefix}/bin/python {betik} deb \"$@\"\n").encode(),
        "etc/apt/apt.conf.d/99-umit-yama": (
            f'DPkg::Pre-Install-Pkgs {{ "{kanca}"; }};\n').encode(),
        "etc/motd": motd,
        "etc/profile.d/99-umit-kur.sh": kur,
    }


def bootstrap_yamala(giris: str, cikis: str):
    prefix = "/data/data/" + YENI.decode() + "/files/usr"
    ekler = ek_dosyalar(prefix)
    with zipfile.ZipFile(giris) as z, zipfile.ZipFile(cikis, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as y:
        adlar = set()
        for bilgi in z.infolist():
            ad = yamala_str(bilgi.filename)
            if ad in ekler:
                continue
            yeni = zipfile.ZipInfo(ad, bilgi.date_time)
            yeni.external_attr = bilgi.external_attr
            yeni.compress_type = zipfile.ZIP_DEFLATED
            y.writestr(yeni, b"" if bilgi.is_dir() else yamala_derin(z.read(bilgi)))
            adlar.add(ad)
        for ad, veri in ekler.items():
            yeni = zipfile.ZipInfo(ad)
            yeni.external_attr = 0o100700 << 16
            yeni.compress_type = zipfile.ZIP_DEFLATED
            y.writestr(yeni, veri)  # kendi kaynağımız yamalanmaz


def bootstrap_denetle(yol: str):
    """APK'ya girmeden önce zip'te olması gerekenleri doğrular."""
    with zipfile.ZipFile(yol) as z:
        adlar = set(z.namelist())
        baglar = z.read("SYMLINKS.txt").decode()
        eksik = [a for a in ("bin/bash", "bin/apt", "bin/dpkg") if a not in adlar]
        if "←./bin/python\n" not in baglar and "bin/python" not in adlar:
            eksik.append("bin/python")
        if not any(a.startswith("lib/python3.") and a.endswith("site-packages/pip/__init__.py") for a in adlar):
            eksik.append("pip")
        if eksik:
            raise SystemExit(f"{yol}: eksik: {', '.join(eksik)}")


# ---------------------------------------------------------------- .deb

def ar_oku(yol: str):
    with open(yol, "rb") as f:
        if f.read(8) != b"!<arch>\n":
            raise ValueError(f"{yol} bir .deb dosyası değil")
        while True:
            baslik = f.read(60)
            if len(baslik) < 60:
                return
            ad = baslik[:16].decode().strip().rstrip("/")
            boyut = int(baslik[48:58])
            veri = f.read(boyut)
            if boyut % 2:
                f.read(1)
            yield ad, veri


def ar_yaz(yol: str, uyeler):
    with open(yol, "wb") as f:
        f.write(b"!<arch>\n")
        for ad, veri in uyeler:
            f.write(f"{ad:<16}{0:<12}{0:<6}{0:<6}{'100644':<8}{len(veri):<10}`\n".encode())
            f.write(veri)
            if len(veri) % 2:
                f.write(b"\n")


def tar_yamala(veri: bytes, ozetler: dict, md5_yaz: bool, kip: str = "w:gz", derinlik: int = 0):
    """Bir control/data tar arşivini yamalar. (yeni_bytes, degisti) döndürür."""
    degisti = False
    cikis = io.BytesIO()
    with tarfile.open(fileobj=io.BytesIO(veri), mode="r:*") as g, \
            tarfile.open(fileobj=cikis, mode=kip, format=tarfile.GNU_FORMAT,
                         **({"compresslevel": 1} if kip == "w:gz" else {})) as c:
        for uye in g:
            ad, bag = yamala_str(uye.name), yamala_str(uye.linkname)
            degisti |= ad != uye.name or bag != uye.linkname
            icerik = None
            if uye.isfile():
                eski = g.extractfile(uye).read()
                icerik = yamala_derin(eski, derinlik)
                degisti |= icerik != eski
                if md5_yaz and os.path.basename(ad) == "md5sums":
                    satirlar = []
                    for satir in icerik.decode("utf-8", "surrogateescape").splitlines():
                        ozet, _, yol = satir.partition("  ")
                        satirlar.append(f"{ozetler.get(yol, ozet)}  {yol}\n")
                    icerik = "".join(satirlar).encode("utf-8", "surrogateescape")
                elif not md5_yaz:
                    ozetler[ad[2:] if ad.startswith("./") else ad] = hashlib.md5(icerik).hexdigest()
                uye.size = len(icerik)
            uye.name, uye.linkname = ad, bag
            uye.pax_headers = {}
            uye.mtime = int(uye.mtime)
            c.addfile(uye, None if icerik is None else io.BytesIO(icerik))
    return cikis.getvalue(), degisti


def deb_yamala(yol: str) -> bool:
    """.deb dosyasını yerinde yamalar. Değişiklik gerekmediyse False."""
    uyeler = list(ar_oku(yol))
    ozetler, yeni, degisti = {}, {}, False
    # Önce data (md5 özetleri çıkar), sonra control.
    for onek, md5_yaz in (("data.tar", False), ("control.tar", True)):
        ad, veri = next((a, v) for a, v in uyeler if a.startswith(onek))
        cikti, d = tar_yamala(veri, ozetler, md5_yaz)
        yeni[ad] = (onek + ".gz", cikti)
        degisti |= d
    if not degisti:
        return False
    gecici_fd, gecici = tempfile.mkstemp(dir=os.path.dirname(os.path.abspath(yol)), suffix=".umit")
    os.close(gecici_fd)
    try:
        ar_yaz(gecici, [yeni.get(a, (a, v)) for a, v in uyeler])
        shutil.copymode(yol, gecici)
        os.replace(gecici, yol)
    finally:
        if os.path.exists(gecici):
            os.remove(gecici)
    return True


def main(argv):
    if len(argv) == 4 and argv[1] == "bootstrap":
        bootstrap_yamala(argv[2], argv[3])
        bootstrap_denetle(argv[3])
    elif len(argv) == 2 and argv[1] == "apt":
        for satir in sys.stdin:
            yol = satir.strip()
            if yol.endswith(".deb"):
                deb_yamala(yol)
    elif len(argv) >= 3 and argv[1] == "deb":
        for yol in argv[2:]:
            print(f"{yol}: {'yamalandı' if deb_yamala(yol) else 'değişiklik yok'}")
    else:
        raise SystemExit(__doc__)


if __name__ == "__main__":
    main(sys.argv)
