package com.termux.app.umit;

import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;

import androidx.appcompat.app.AlertDialog;

import com.termux.app.TermuxActivity;
import com.termux.terminal.TerminalSession;

/** Kategoriden komut seçilir; komut terminale yazılır, Enter'a kullanıcı basar. */
public final class UmitKomutlar {

    private static final String[] KATEGORILER = {"Kurulum", "Paketler", "Dosyalar", "Python", "Git ve ağ", "Sistem"};

    private static final String[] MERKEZ = {"★ Favoriler", "Dosyalar ve editör", "Görünüm",
        "Kurulum", "Paketler", "Dosya komutları", "Python", "Git ve ağ", "Sistem"};

    private static final String[][][] KOMUTLAR = {
        {
            {"umit_kur", "Hepsini kurar (büyük, uzun sürer)"},
            {"pkg install -y python nodejs git curl wget openssh jq tmux unzip", "Temel araçlar"},
            {"pkg install -y build-essential cmake ninja patchelf rust", "Derleme araçları"},
            {"pip install requests httpx urllib3 beautifulsoup4", "Web istekleri ve sayfa okuma"},
            {"pkg install -y python-lxml", "Hızlı HTML/XML okuma"},
            {"pip install pytelegrambotapi python-telegram-bot", "Telegram bot"},
            {"pip install dropbox boto3 pymongo sqlmodel", "Bulut ve veritabanı"},
            {"pkg install -y python-cryptography", "Şifreleme"},
            {"pip install openpyxl", "Excel dosyaları"}
        },
        {
            {"pkg update && pkg upgrade -y", "Tüm paketleri günceller"},
            {"pkg search ", "Paket arar"},
            {"pkg install ", "Paket kurar"},
            {"pkg uninstall ", "Paket kaldırır"},
            {"pip install ", "Python kütüphanesi kurar"},
            {"pip list", "Kurulu kütüphaneleri listeler"}
        },
        {
            {"termux-setup-storage", "Telefon depolamasına izin verir"},
            {"ls -la", "Klasör içeriğini gösterir"},
            {"cd /sdcard/Download", "İndirilenler klasörüne gider"},
            {"cp -r ", "Kopyalar"},
            {"mv ", "Taşır veya yeniden adlandırır"},
            {"rm -i ", "Onay sorarak siler"},
            {"nano ", "Dosya düzenler"},
            {"unzip ", "ZIP açar"},
            {"du -sh *", "Klasör boyutlarını gösterir"}
        },
        {
            {"python ", "Betik çalıştırır"},
            {"python -m http.server 8080", "Klasörü yerel web sunucusu yapar"},
            {"python -m venv venv", "Sanal ortam oluşturur"}
        },
        {
            {"git clone ", "Depoyu indirir"},
            {"git pull", "Depoyu günceller"},
            {"curl -I ", "Adresin yanıt başlıklarını gösterir"},
            {"wget -c ", "Yarım kalan indirmeyi sürdürür"},
            {"ssh ", "Uzak sunucuya bağlanır"},
            {"sshd", "SSH sunucusunu başlatır (port 8022)"},
            {"node ", "JavaScript çalıştırır"},
            {"jq . ", "JSON dosyasını düzenli gösterir"}
        },
        {
            {"tmux", "Kapanmayan oturum açar"},
            {"top", "Çalışan işlemleri gösterir"},
            {"df -h", "Boş alanı gösterir"},
            {"termux-wake-lock", "Arka planda uykuya geçmeyi engeller"},
            {"clear", "Ekranı temizler"},
            {"exit", "Oturumu kapatır"}
        }
    };

    public static void goster(TermuxActivity activity) {
        new AlertDialog.Builder(activity)
            .setTitle("Merkez")
            .setItems(MERKEZ, (d, i) -> {
                if (i == 0) UmitFavoriler.goster(activity);
                else if (i == 1) activity.startActivity(new android.content.Intent(activity, UmitDosyaActivity.class));
                else if (i == 2) UmitGorunum.goster(activity);
                else kategori(activity, i - 3);
            })
            .setNegativeButton("Kapat", null)
            .show();
    }

    private static void kategori(TermuxActivity activity, int k) {
        String[][] liste = KOMUTLAR[k];
        CharSequence[] satirlar = new CharSequence[liste.length];
        for (int i = 0; i < liste.length; i++) {
            int bas = liste[i][0].length();
            SpannableString s = new SpannableString(liste[i][0] + "\n" + liste[i][1]);
            s.setSpan(new ForegroundColorSpan(0xFF918C7C), bas, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            s.setSpan(new RelativeSizeSpan(0.8f), bas, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            satirlar[i] = s;
        }
        AlertDialog pencere = new AlertDialog.Builder(activity)
            .setTitle(KATEGORILER[k])
            .setItems(satirlar, (d, i) -> {
                TerminalSession oturum = activity.getCurrentSession();
                if (oturum != null) oturum.write(liste[i][0]);
            })
            .setNegativeButton("Geri", (d, w) -> goster(activity))
            .create();
        pencere.show();
        // Basılı tutunca favorilere ekler
        pencere.getListView().setOnItemLongClickListener((p, v, i, id) -> {
            UmitFavoriler.ekle(activity, liste[i][1], liste[i][0]);
            return true;
        });
    }
}
