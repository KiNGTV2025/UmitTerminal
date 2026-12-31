package com.termux.app.umit;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.text.InputType;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.termux.app.TermuxActivity;
import com.termux.shared.termux.TermuxConstants;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Tema, yazı tipi ve tuş satırı. Termux'un kendi ayar dosyalarını yazar. */
public final class UmitGorunum {

    /** Terminal ekranda değilken değişiklik yapıldıysa dönüşte uygulanır. */
    public static boolean bekleyen;

    /** ad, arka plan, yazı, imleç */
    private static final String[][] TEMALAR = {
        {"Ümit yeşil cam (varsayılan)"},
        // Tvizle temaları: 9 ana + 12 takım/renk teması
        {"Amber (TV varsayılanı)", "#180b00", "#fff8f0", "#f97316"},
        {"MaviNeon", "#000d14", "#eafcff", "#22d3ee"},
        {"Netflix", "#140303", "#fdf5f5", "#e50914"},
        {"Spotify", "#0a1712", "#f2fff6", "#1db954"},
        {"Ocean", "#04101f", "#eef4ff", "#2563eb"},
        {"Premium", "#120e08", "#faf5e9", "#c9a24b"},
        {"Beyaz", "#fffaf0", "#231a05", "#ea580c"},
        {"Mor", "#130a1e", "#f6f0ff", "#9333ea"},
        {"Pembe", "#1d040f", "#fff0f7", "#ec4899"},
        {"Klasik Koyu", "#0a0a0f", "#ffffff", "#00ff88"},
        {"Premium Gold", "#141210", "#f5efe0", "#D4AF37"},
        {"Mor ve Beyaz", "#1c1c2b", "#ffffff", "#B47AFF"},
        {"Galatasaray", "#5f0213", "#ffffff", "#FDB913"},
        {"Fenerbahçe", "#001a40", "#ffffff", "#FFFF00"},
        {"Beşiktaş", "#000000", "#ffffff", "#ffffff"},
        {"Trabzonspor", "#560410", "#ffffff", "#3BB4E5"},
        {"Türkiye", "#2e0205", "#ffffff", "#E30A17"},
        {"Bursaspor", "#052e16", "#ffffff", "#44b366"},
        {"Eskişehirspor", "#1f0304", "#ffffff", "#bd151b"},
        {"Ümit Blue", "#0f2027", "#ffffff", "#00d2ff"},
        {"Sakarya", "#000000", "#ffffff", "#00ff00"},
        {"Dracula", "#282a36", "#f8f8f2", "#ff79c6"},
        {"Nord", "#2e3440", "#d8dee9", "#88c0d0"},
        {"Matrix", "#000000", "#33ff66", "#33ff66"},
        {"Gruvbox", "#282828", "#ebdbb2", "#fe8019"},
        {"Solarized koyu", "#002b36", "#93a1a1", "#b58900"},
        {"Açık", "#fafafa", "#202020", "#1565c0"},
        {"Gece Mavisi", "#0b1021", "#c8d3f5", "#82aaff"},
        {"Zümrüt", "#03140d", "#c9f7dc", "#2ecc71"},
        {"Yakut", "#160508", "#ffd9de", "#ff3b5c"},
        {"Safir", "#04101f", "#d6e9ff", "#3d9bff"},
        {"Ametist", "#120a1f", "#e6dbff", "#b388ff"},
        {"Okyanus", "#011627", "#d6deeb", "#7fdbca"},
        {"Tokyo Night", "#1a1b26", "#c0caf5", "#7aa2f7"},
        {"Catppuccin", "#1e1e2e", "#cdd6f4", "#f5c2e7"},
        {"One Dark", "#282c34", "#abb2bf", "#61afef"},
        {"Monokai", "#272822", "#f8f8f2", "#a6e22e"},
        {"Synthwave", "#241b2f", "#f4eeff", "#ff7edb"},
        {"Cyberpunk", "#0d0221", "#00f0ff", "#ff2a6d"},
        {"Rose Pine", "#191724", "#e0def4", "#ebbcba"},
        {"Everforest", "#2d353b", "#d3c6aa", "#a7c080"},
        {"Kanagawa", "#1f1f28", "#dcd7ba", "#7e9cd8"},
        {"Ayu", "#0f1419", "#e6e1cf", "#ffb454"},
        {"GitHub Koyu", "#0d1117", "#c9d1d9", "#58a6ff"},
        {"Kehribar CRT", "#0a0600", "#ffb000", "#ffcc33"},
        {"Buz", "#eef6fb", "#17324d", "#0288d1"},
        {"Krem", "#fbf1d3", "#3c3836", "#af3a03"}
    };

    private static final String[][] TUSLAR = {
        {"Varsayılan (iki satır)", null},
        {"Tek satır", "[['ESC','TAB','CTRL','ALT','-','/','LEFT','DOWN','UP','RIGHT']]"},
        {"Kodlama", "[['ESC','/','-','_','=','|','HOME','UP','END','PGUP'],['TAB','CTRL','ALT','{','}','(','LEFT','DOWN','RIGHT','PGDN']]"},
        {"Python", "[['TAB',':','(',')','[',']','_','=','#','PGUP'],['ESC','CTRL','ALT','\\\"','{','}','LEFT','DOWN','UP','RIGHT']]"},
        {"Oklar büyük", "[['ESC','TAB','UP','CTRL','ALT'],['KEYBOARD','LEFT','DOWN','RIGHT','PASTE']]"},
        {"Kendim yazacağım", ""}
    };

    private UmitGorunum() {}

    static void goster(TermuxActivity activity) {
        UmitTema.goster(new AlertDialog.Builder(activity)
            .setTitle("Görünüm")
            .setItems(new String[]{"Tema", "Yazı tipi", "Klavye üstü tuşlar (ESC, CTRL…)", "Dil / Language"}, (d, i) -> {
                if (i == 0) tema(activity);
                else if (i == 1) yaziTipi(activity);
                else if (i == 2) tuslar(activity);
                else UmitDil.sec(activity);
            })
            .setNegativeButton("Kapat", null)
            );
    }

    private static void tema(TermuxActivity activity) {
        CharSequence[] adlar = new CharSequence[TEMALAR.length];
        for (int i = 0; i < adlar.length; i++) {
            String[] t = TEMALAR[i];
            SpannableString s = new SpannableString("●●●  " + UmitDil.c(t[0]));
            for (int k = 0; k < 3; k++)
                s.setSpan(new ForegroundColorSpan(Color.parseColor(t.length == 1 ? "#45E06A" : t[k + 1])), k, k + 1, 0);
            adlar[i] = s;
        }
        UmitTema.goster(new AlertDialog.Builder(activity).setTitle("Tema").setItems(adlar, (d, i) -> {
            File f = TermuxConstants.TERMUX_COLOR_PROPERTIES_FILE;
            String[] t = TEMALAR[i];
            try {
                yedekle(f);
                if (t.length == 1) {
                    if (f.exists() && !f.delete()) throw new IOException(UmitDil.c("Silinemedi"));
                } else {
                    yaz(f, "background=" + t[1] + "\nforeground=" + t[2] + "\ncursor=" + t[3]
                        + "\ncolor2=" + t[3] + "\ncolor10=" + t[3] + "\n");
                }
                uygula(activity);
            } catch (IOException e) {
                hata(activity, e);
            }
        }));
    }

    private static void yaziTipi(TermuxActivity activity) {
        List<File> liste = new ArrayList<>();
        try {
            File klasor = new File(activity.getFilesDir(), "fontlar");
            if (!klasor.isDirectory() && !klasor.mkdirs()) throw new IOException(UmitDil.c("Klasör oluşturulamadı"));
            for (String ad : activity.getAssets().list("fontlar")) {
                if (!ad.endsWith(".ttf")) continue;
                File f = new File(klasor, ad);
                try (InputStream in = activity.getAssets().open("fontlar/" + ad);
                     OutputStream out = new FileOutputStream(f)) {
                    byte[] t = new byte[8192];
                    int n;
                    while ((n = in.read(t)) != -1) out.write(t, 0, n);
                }
                liste.add(f);
            }
        } catch (IOException e) {
            hata(activity, e);
        }
        File[] sistem = new File("/system/fonts").listFiles();
        if (sistem != null)
            for (File f : sistem)
                if (f.getName().toLowerCase(Locale.ROOT).contains("mono")) liste.add(f);
        String[] adlar = new String[liste.size() + 1];
        adlar[0] = UmitDil.c("Varsayılan");
        for (int i = 0; i < liste.size(); i++) adlar[i + 1] = liste.get(i).getName().replace(".ttf", "").replace('-', ' ');
        ArrayAdapter<String> ornekli = new ArrayAdapter<String>(activity, android.R.layout.simple_list_item_1, adlar) {
            @Override
            public View getView(int i, View eski, ViewGroup ust) {
                TextView v = (TextView) super.getView(i, eski, ust);
                Typeface tip = Typeface.MONOSPACE;
                try {
                    if (i > 0) tip = Typeface.createFromFile(liste.get(i - 1));
                } catch (RuntimeException ignored) { }
                v.setTypeface(tip);
                v.setTextColor(UmitTema.vurgu());
                return v;
            }
        };
        UmitTema.goster(new AlertDialog.Builder(activity).setTitle("Yazı tipi (kendi .ttf dosyanız: Dosyalar > basılı tut)")
            .setAdapter(ornekli, (d, i) -> {
                try {
                    yaziTipiYap(i == 0 ? null : liste.get(i - 1));
                    uygula(activity);
                } catch (IOException e) {
                    hata(activity, e);
                }
            }));
    }

    static void yaziTipiYap(File kaynak) throws IOException {
        File hedef = TermuxConstants.TERMUX_FONT_FILE;
        yedekle(hedef);
        if (kaynak == null) {
            if (hedef.exists() && !hedef.delete()) throw new IOException(UmitDil.c("Silinemedi"));
        } else if (!kaynak.getCanonicalFile().equals(hedef.getCanonicalFile())) {
            kopyala(kaynak, hedef);
        }
        bekleyen = true;
    }

    private static void tuslar(TermuxActivity activity) {
        String[] adlar = new String[TUSLAR.length];
        for (int i = 0; i < adlar.length; i++) adlar[i] = TUSLAR[i][0];
        UmitTema.goster(new AlertDialog.Builder(activity).setTitle("Klavye üstü tuşlar (ESC, CTRL…)").setItems(adlar, (d, i) -> {
            if (!"".equals(TUSLAR[i][1])) {
                tusYaz(activity, TUSLAR[i][1]);
                return;
            }
            EditText e = new EditText(activity);
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            e.setText(TUSLAR[1][1]);
            UmitTema.goster(new AlertDialog.Builder(activity).setTitle("Tuşlar")
                .setView(e)
                .setPositiveButton("Uygula", (p, w) -> tusYaz(activity, e.getText().toString().replace("\n", " ").trim()))
                .setNegativeButton("Vazgeç", null));
        }));
    }

    private static void tusYaz(TermuxActivity activity, String deger) {
        File klasor = new File(TermuxConstants.TERMUX_HOME_DIR_PATH);
        File f = new File(klasor, ".termux/termux.properties");
        File ikinci = new File(klasor, ".config/termux/termux.properties");
        if (!f.exists() && ikinci.exists()) f = ikinci;
        try {
            StringBuilder yeni = new StringBuilder();
            boolean atla = false;
            if (f.exists()) {
                yedekle(f);
                for (String satir : new String(oku(f), StandardCharsets.UTF_8).split("\n")) {
                    if (!atla && !satir.trim().matches("extra-keys\\s*([=:].*)?")) {
                        yeni.append(satir).append('\n');
                        continue;
                    }
                    atla = satir.endsWith("\\"); // devam satırları da eski ayarın parçası
                }
            }
            if (deger != null) yeni.append("extra-keys = ").append(deger).append('\n');
            yaz(f, yeni.toString());
            uygula(activity);
        } catch (IOException e) {
            hata(activity, e);
        }
    }

    private static void uygula(TermuxActivity activity) {
        UmitMotd.yaz(activity); // açılış yazısı yeni oturumlarda tema renginde
        TermuxActivity.updateTermuxActivityStyling(activity, false);
    }

    private static void hata(Context c, Exception e) {
        com.termux.app.umit.UmitTema.tost(c, UmitDil.c("Yapılamadı:") + " " + e.getMessage(), Toast.LENGTH_LONG).show();
    }

    /** İlk değişiklikten önceki dosya .yedek adıyla saklanır. */
    private static void yedekle(File f) throws IOException {
        File y = new File(f.getPath() + ".yedek");
        if (f.isFile() && !y.exists()) kopyala(f, y);
    }

    static byte[] oku(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            java.io.ByteArrayOutputStream c = new java.io.ByteArrayOutputStream();
            byte[] t = new byte[8192];
            int n;
            while ((n = in.read(t)) != -1) c.write(t, 0, n);
            return c.toByteArray();
        }
    }

    private static void yaz(File f, String metin) throws IOException {
        File k = f.getParentFile();
        if (!k.isDirectory() && !k.mkdirs()) throw new IOException(UmitDil.c("Klasör oluşturulamadı"));
        try (OutputStream o = new FileOutputStream(f)) {
            o.write(metin.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void kopyala(File kaynak, File hedef) throws IOException {
        byte[] veri = oku(kaynak);
        File k = hedef.getParentFile();
        if (!k.isDirectory() && !k.mkdirs()) throw new IOException(UmitDil.c("Klasör oluşturulamadı"));
        try (OutputStream o = new FileOutputStream(hedef)) {
            o.write(veri);
        }
    }
}
