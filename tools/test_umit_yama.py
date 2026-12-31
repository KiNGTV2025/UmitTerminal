#!/usr/bin/env python3
"""umit_yama.py testleri (Linux'ta çalışır; .deb testleri için dpkg-deb gerekir)."""
import gzip
import hashlib
import io
import os
import pathlib
import shutil
import subprocess
import sys
import tarfile
import tempfile
import unittest
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import umit_yama as u

ESKI = "/data/data/com.termux/files/usr"
YENI = "/data/data/com.umterm/files/usr"


class Metin(unittest.TestCase):
    def test_yol_ve_eylem(self):
        self.assertEqual(u.yamala(ESKI.encode()), YENI.encode())
        self.assertEqual(u.yamala(b"-a com.termux.service_wake_lock"), b"-a com.umterm.service_wake_lock")

    def test_sinif_adlari_korunur(self):
        self.assertEqual(u.yamala(b'"com.termux/com.termux.app.TermuxService"'),
                         b'"com.umterm/com.termux.app.TermuxService"')
        self.assertEqual(u.yamala(b'"com.termux.termuxam.Am"'), b'"com.termux.termuxam.Am"')

    def test_ikili_boyut_degismez(self):
        veri = b"\x7fELF\0" + ESKI.encode() + b"\0\xff"
        self.assertEqual(len(u.yamala(veri)), len(veri))


class Bootstrap(unittest.TestCase):
    def test_zip(self):
        with tempfile.TemporaryDirectory() as t:
            giris, cikis = f"{t}/g.zip", f"{t}/c.zip"
            with zipfile.ZipFile(giris, "w") as z:
                for ad in ("bin/bash", "bin/apt", "bin/dpkg", "lib/python3.14/site-packages/pip/__init__.py"):
                    z.writestr(ad, f"#!{ESKI}/bin/sh\n")
                z.writestr("SYMLINKS.txt", f"python3.14←./bin/python\n{ESKI}/bin/bash←./bin/x\n")
                z.writestr("etc/motd", "eski")
            u.main(["x", "bootstrap", giris, cikis])
            with zipfile.ZipFile(cikis) as z:
                self.assertEqual(z.read("bin/bash").decode(), f"#!{YENI}/bin/sh\n")
                self.assertIn(f"{YENI}/bin/bash←", z.read("SYMLINKS.txt").decode())
                self.assertEqual(len(z.namelist()), len(set(z.namelist())))
                self.assertIn("ÜmitTerminal", z.read("etc/motd").decode())
                self.assertIn(YENI, z.read("etc/apt/apt.conf.d/99-umit-yama").decode())
                # Gömülü yama betiği kendini değiştirmemeli
                self.assertIn(b'ESKI = b"com.termux"', z.read("libexec/umit/umit_yama.py"))

    def test_eksik_python_hata_verir(self):
        with tempfile.TemporaryDirectory() as t:
            with zipfile.ZipFile(f"{t}/g.zip", "w") as z:
                z.writestr("SYMLINKS.txt", "")
            with self.assertRaises(SystemExit):
                u.main(["x", "bootstrap", f"{t}/g.zip", f"{t}/c.zip"])


def sahte_dex(*dizgiler):
    tablo, veri = 0x70, b""
    bas = tablo + 4 * len(dizgiler)
    konumlar = b""
    for d in dizgiler:
        konumlar += (bas + len(veri)).to_bytes(4, "little")
        veri += bytes([len(d)]) + d.encode() + b"\0"
    b = bytearray(0x70)
    b[:8] = b"dex\n035\0"
    b[0x38:0x3C] = len(dizgiler).to_bytes(4, "little")
    b[0x3C:0x40] = tablo.to_bytes(4, "little")
    return bytes(b) + konumlar + veri


class Arsiv(unittest.TestCase):
    def jar(self, **girdiler):
        c = io.BytesIO()
        with zipfile.ZipFile(c, "w", zipfile.ZIP_DEFLATED) as z:
            for ad, v in girdiler.items():
                z.writestr(ad, v)
        return c.getvalue()

    def test_ic_ice_jar(self):
        ic = self.jar(a=ESKI, b=gzip.compress(ESKI.encode()))
        dis = self.jar(**{"ic.jar": ic, "META-INF/X.SF": "imza"})
        with zipfile.ZipFile(io.BytesIO(u.yamala_derin(dis))) as z:
            self.assertNotIn("META-INF/X.SF", z.namelist())
            with zipfile.ZipFile(io.BytesIO(z.read("ic.jar"))) as i:
                self.assertEqual(i.read("a").decode(), YENI)
                self.assertEqual(gzip.decompress(i.read("b")).decode(), YENI)

    def test_tar_gz(self):
        c = io.BytesIO()
        with tarfile.open(fileobj=c, mode="w:gz") as t:
            bilgi = tarfile.TarInfo("data/data/com.termux/x")
            bilgi.size = len(ESKI)
            t.addfile(bilgi, io.BytesIO(ESKI.encode()))
        with tarfile.open(fileobj=io.BytesIO(u.yamala_derin(c.getvalue()))) as t:
            self.assertEqual(t.getnames(), ["data/data/com.umterm/x"])
            self.assertEqual(t.extractfile(t.getnames()[0]).read().decode(), YENI)

    def test_degismeyen_arsiv_aynen_kalir(self):
        veri = self.jar(a="merhaba")
        self.assertIs(u.yamala_derin(veri), veri)

    def test_dex(self):
        cikti = u.yamala_derin(sahte_dex("a", "com.termux", "z"))
        self.assertIn(b"com.umterm", cikti)
        self.assertEqual(cikti[12:32], hashlib.sha1(cikti[32:]).digest())
        bozulur = sahte_dex("com.tz", "com.umaaaa")
        self.assertEqual(u.yamala_derin(bozulur), bozulur)
        bozulur = sahte_dex("com.termux", "com.tz")
        self.assertEqual(u.yamala_derin(bozulur), bozulur)


@unittest.skipUnless(shutil.which("dpkg-deb"), "dpkg-deb yok")
class Deb(unittest.TestCase):
    def kur(self, t, sikistirma):
        kok = f"{t}/kok"
        os.makedirs(f"{kok}/DEBIAN")
        os.makedirs(kok + ESKI + "/bin")
        uzun = kok + ESKI + "/lib/" + "a" * 120  # GNU uzun ad kaydı
        os.makedirs(uzun)
        pathlib.Path(uzun, "dosya").write_text(ESKI)
        with open(kok + ESKI + "/bin/selam", "w") as f:
            f.write(f"#!{ESKI}/bin/sh\necho {ESKI}\n")
        os.chmod(kok + ESKI + "/bin/selam", 0o700)
        os.symlink(ESKI + "/bin/selam", kok + ESKI + "/bin/bag")
        pathlib.Path(kok, "DEBIAN/control").write_text(
            "Package: selam\nVersion: 1\nArchitecture: all\nMaintainer: x\nDescription: x\n")
        with open(f"{kok}/DEBIAN/postinst", "w") as f:
            f.write(f"#!{ESKI}/bin/sh\nexit 0\n")
        os.chmod(f"{kok}/DEBIAN/postinst", 0o755)
        ozet = subprocess.check_output(["md5sum", ESKI[1:] + "/bin/selam"], cwd=kok, text=True)
        pathlib.Path(kok, "DEBIAN/md5sums").write_text(ozet)
        deb = f"{t}/selam.deb"
        subprocess.run(["dpkg-deb", "--root-owner-group", f"-Z{sikistirma}", "-b", kok, deb],
                       check=True, stdout=subprocess.DEVNULL)
        return deb

    def test_gercek_deb(self):
        for sikistirma in ("xz", "gzip", "none"):
            with self.subTest(sikistirma), tempfile.TemporaryDirectory() as t:
                deb = self.kur(t, sikistirma)
                self.assertTrue(u.deb_yamala(deb))
                c = f"{t}/c"
                subprocess.run(["dpkg-deb", "-R", deb, c], check=True)
                self.assertFalse(os.path.exists(c + "/data/data/com.termux"))
                self.assertEqual(pathlib.Path(c + YENI, "bin/selam").read_text(), f"#!{YENI}/bin/sh\necho {YENI}\n")
                self.assertEqual(os.stat(c + YENI + "/bin/selam").st_mode & 0o777, 0o700)
                # Bağlantı hedefini arşivden oku (açılmış kopyaya bağlı kalma)
                ham = subprocess.check_output(["dpkg-deb", "--fsys-tarfile", deb])
                with tarfile.open(fileobj=io.BytesIO(ham)) as tf:
                    bag = next(m for m in tf if m.name.endswith("/bin/bag"))
                self.assertEqual(bag.linkname, YENI + "/bin/selam")
                self.assertEqual(pathlib.Path(c + YENI, "lib", "a" * 120, "dosya").read_text(), YENI)
                self.assertIn(YENI, pathlib.Path(c, "DEBIAN/postinst").read_text())
                subprocess.run(["md5sum", "-c", "--quiet", "DEBIAN/md5sums"], cwd=c, check=True)
                self.assertFalse(u.deb_yamala(deb), "ikinci çalıştırma değiştirmemeli")

    def test_apt_kancasi(self):
        with tempfile.TemporaryDirectory() as t:
            deb = self.kur(t, "xz")
            subprocess.run([sys.executable, u.__file__, "apt"], input=deb + "\n", text=True, check=True)
            icerik = subprocess.check_output(["dpkg-deb", "-c", deb], text=True)
            self.assertIn("com.umterm", icerik)
            self.assertNotIn("com.termux", icerik)


if __name__ == "__main__":
    unittest.main(verbosity=1)
