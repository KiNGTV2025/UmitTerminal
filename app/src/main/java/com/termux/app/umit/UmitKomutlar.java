package com.termux.app.umit;

import android.content.Intent;
import android.view.Gravity;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.termux.app.TermuxActivity;
import com.termux.R;
import com.termux.terminal.TerminalSession;

/** Kategoriden komut seçilir; komut terminale yazılır, Enter'a kullanıcı basar. */
public final class UmitKomutlar {

    /** Terminale yazılmaz, güncelleme denetimini başlatır. */
    private static final String GUNCELLE = "Güncellemeyi denetle";

    private static final String[] KATEGORILER = {"Kurulum", "Paketler", "Dosyalar", "Python", "Git ve ağ", "Sistem"};

    private static final String[] MERKEZ = {"Favoriler", "Dosyalar", "Görünüm",
        "Kurulum", "Paketler", "Komutlar", "Python", "Git ve ağ", "Sistem", "Çevir"};
    private static final int[] SIMGELER = {
        R.drawable.ic_merkez_favori, R.drawable.ic_merkez_dosya, R.drawable.ic_merkez_gorunum,
        R.drawable.ic_merkez_kurulum, R.drawable.ic_merkez_paket, R.drawable.ic_merkez_komut,
        R.drawable.ic_merkez_python, R.drawable.ic_merkez_git, R.drawable.ic_merkez_sistem,
        R.drawable.ic_merkez_komut};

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
            {GUNCELLE, "Yeni sürüm var mı bakar"},
            {"tmux", "Kapanmayan oturum açar"},
            {"top", "Çalışan işlemleri gösterir"},
            {"df -h", "Boş alanı gösterir"},
            {"termux-wake-lock", "Arka planda uykuya geçmeyi engeller"},
            {"clear", "Ekranı temizler"},
            {"exit", "Oturumu kapatır"}
        }
    };

    public static void goster(TermuxActivity activity) {
        BottomSheetDialog sayfa = new BottomSheetDialog(activity);
        LinearLayout kok = new LinearLayout(activity);
        kok.setOrientation(LinearLayout.VERTICAL);
        kok.setBackground(UmitTema.sayfa(activity));
        int b = UmitStil.dp(activity, 12);
        kok.setPadding(b, b, b, b * 2);

        // Tutma çizgisi
        View tutamac = new View(activity);
        GradientDrawable cizgi = new GradientDrawable();
        cizgi.setColor(UmitTema.saydam(UmitTema.vurgu(), 0x88));
        cizgi.setCornerRadius(UmitStil.dp(activity, 3));
        tutamac.setBackground(cizgi);
        LinearLayout.LayoutParams orta = new LinearLayout.LayoutParams(UmitStil.dp(activity, 44), UmitStil.dp(activity, 5));
        orta.gravity = Gravity.CENTER_HORIZONTAL;
        kok.addView(tutamac, orta);
        kok.addView(UmitStil.baslik(activity, "Merkez"));

        LinearLayout satir = null;
        for (int i = 0; i < MERKEZ.length; i++) {
            if (i % 3 == 0) {
                satir = new LinearLayout(activity);
                kok.addView(satir);
            }
            final int sira = i;
            TextView kart = UmitStil.kart(activity, MERKEZ[i]);
            kart.setBackground(UmitTema.kart3b(activity));
            kart.setCompoundDrawablesWithIntrinsicBounds(0, SIMGELER[i], 0, 0);
            kart.setCompoundDrawablePadding(UmitStil.dp(activity, 6));
            kart.setTypeface(Typeface.DEFAULT_BOLD);
            kart.setPadding(0, UmitStil.dp(activity, 14), 0, UmitStil.dp(activity, 12));
            kart.setGravity(Gravity.CENTER_HORIZONTAL);
            kart.setOnClickListener(v -> {
                sayfa.dismiss();
                if (sira == 0) UmitFavoriler.goster(activity);
                else if (sira == 1) activity.startActivity(new Intent(activity, UmitDosyaActivity.class));
                else if (sira == 2) UmitGorunum.goster(activity);
                else if (sira == 9) UmitCevir.sor(activity);
                else kategori(activity, sira - 3);
            });
            LinearLayout.LayoutParams yer = new LinearLayout.LayoutParams(0, UmitStil.dp(activity, 104), 1);
            yer.setMargins(b / 2, b / 2, b / 2, b / 2);
            satir.addView(kart, yer);
        }
        ScrollView kaydir = new ScrollView(activity);
        kaydir.addView(kok);
        sayfa.setContentView(kaydir);
        View tasiyici = (View) kaydir.getParent();
        tasiyici.setBackgroundColor(0);
        sayfa.getBehavior().setSkipCollapsed(true);
        sayfa.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        sayfa.show();
    }

    private static void kategori(TermuxActivity activity, int k) {
        String[][] liste = KOMUTLAR[k];
        CharSequence[] satirlar = new CharSequence[liste.length];
        for (int i = 0; i < liste.length; i++) {
            int bas = GUNCELLE.equals(liste[i][0]) ? UmitDil.c("Güncellemeyi denetle").length() : liste[i][0].length();
            SpannableString s = new SpannableString((GUNCELLE.equals(liste[i][0]) ? UmitDil.c("Güncellemeyi denetle") + "\n" : liste[i][0] + "\n" + UmitDil.c(liste[i][1])));
            s.setSpan(new ForegroundColorSpan(UmitTema.soluk()), bas, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            s.setSpan(new RelativeSizeSpan(0.8f), bas, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            satirlar[i] = s;
        }
        AlertDialog pencere = new AlertDialog.Builder(activity)
            .setTitle(UmitDil.c(KATEGORILER[k]))
            .setItems(satirlar, (d, i) -> {
                if (GUNCELLE.equals(liste[i][0])) {
                    UmitGuncelleme.denetle(activity, true);
                    return;
                }
                TerminalSession oturum = activity.getCurrentSession();
                if (oturum != null) oturum.write(liste[i][0]);
            })
            .setNegativeButton("Geri", (d, w) -> goster(activity))
            .create();
        pencere.show();
        UmitTema.boya(pencere);
        // Basılı tutunca favorilere ekler
        pencere.getListView().setOnItemLongClickListener((p, v, i, id) -> {
            if (GUNCELLE.equals(liste[i][0])) return true;
            UmitFavoriler.ekle(activity, UmitDil.c(liste[i][1]), liste[i][0]);
            return true;
        });
    }
}
