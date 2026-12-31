"""Betiği çalıştırır; eksik modül varsa onayla kurup yeniden başlatır."""
import importlib.util
import os
import runpy
import subprocess
import sys

# içe aktarma adı -> pip paket adı
PAKETLER = {
    "bs4": "beautifulsoup4", "PIL": "pillow", "yaml": "pyyaml", "Crypto": "pycryptodome",
    "telebot": "pytelegrambotapi", "telegram": "python-telegram-bot", "dotenv": "python-dotenv",
    "Cryptodome": "pycryptodomex", "socks": "pysocks", "dateutil": "python-dateutil",
}


def main():
    ben = os.path.abspath(__file__)
    yol = os.path.abspath(sys.argv[1])
    sys.argv = sys.argv[1:]
    sys.path[0] = os.path.dirname(yol)
    try:
        runpy.run_path(yol, run_name="__main__")
    except ModuleNotFoundError as hata:
        ad = (hata.name or "").split(".")[0]
        if not ad or importlib.util.find_spec(ad) is not None:
            raise
        paket = PAKETLER.get(ad, ad)
        print(f"\n\033[93mEksik modül: {ad}\033[0m\n\n  \033[92mpip install {paket}\033[0m\n")
        try:
            input("Kurmak için Enter'a basın (vazgeçmek için Ctrl+C)... ")
        except (KeyboardInterrupt, EOFError):
            sys.exit(1)
        if subprocess.call([sys.executable, "-m", "pip", "install", paket]) != 0:
            sys.exit("Kurulamadı: " + paket)
        os.execv(sys.executable, [sys.executable, ben, yol] + sys.argv[1:])


main()
