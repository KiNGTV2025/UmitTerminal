# ÜmitTerminal: hazır paket kurulumu. Kendiliğinden çalışmaz; komut: umit_kur
umit_kur() (
    kilit="$HOME/.umit-kur.pid"
    [ -f "$kilit" ] && kill -0 "$(cat "$kilit")" 2>/dev/null && exit 0
    echo "${BASHPID:-$$}" > "$kilit"
    trap 'rm -f "$kilit"; termux-wake-unlock 2>/dev/null' EXIT
    termux-wake-lock 2>/dev/null
    echo "Paketler kuruluyor. İnternet gerekir, uzun sürebilir..."
    hata=""
    pkg update -y || { echo "Depoya ulaşılamadı, sonra tekrar deneyin."; exit 1; }
    pkg upgrade -y -o Dpkg::Options::=--force-confold || hata="$hata upgrade"
    pkg install -y python nodejs git curl wget openssh termux-api jq tmux \
        build-essential cmake ninja patchelf unzip || hata="$hata temel-paketler"
    # Telefonda derlemesi zor olanlar hazır paket olarak
    for p in python-cryptography python-lxml rust; do
        pkg install -y "$p" || hata="$hata $p"
    done
    pkg install -y python-pydantic-core 2>/dev/null
    export ANDROID_API_LEVEL="$(getprop ro.build.version.sdk)"
    for p in requests dropbox httpx beautifulsoup4 urllib3 lxml pymongo sqlmodel boto3 \
             cryptography pydantic pytelegrambotapi python-telegram-bot openpyxl; do
        pip install "$p" || hata="$hata $p"
    done
    if [ -z "$hata" ]; then
        echo "Kurulum tamamlandı."
    else
        echo "Kurulamayanlar:$hata"
        echo "Tekrar denemek için: umit_kur"
    fi
)
