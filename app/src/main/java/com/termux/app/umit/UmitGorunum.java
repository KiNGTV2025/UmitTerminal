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

    /** İki sütunlu, 3 boyutlu tema kartları. Her kart kendi renkleriyle önizlenir. */
    private static void tema(TermuxActivity activity) {
        android.widget.FrameLayout alan = new android.widget.FrameLayout(activity);
        AlertDialog pencere = UmitTema.goster(new AlertDialog.Builder(activity)
            .setTitle("Tema").setView(alan).setNegativeButton("Kapat", null));

        // Kartlar pencere boyandıktan sonra eklenir; kendi renkleri ezilmesin
        android.widget.LinearLayout liste = new android.widget.LinearLayout(activity);
        liste.setOrientation(android.widget.LinearLayout.VERTICAL);
        int bosluk = UmitStil.dp(activity, 5);
        liste.setPadding(bosluk * 3, bosluk * 2, bosluk * 3, bosluk * 2);
        String secili = seciliTema();
        android.widget.LinearLayout satir = null;
        for (int i = 0; i < TEMALAR.length; i++) {
            if (i % 2 == 0) {
                satir = new android.widget.LinearLayout(activity);
                liste.addView(satir);
            }
            String[] t = TEMALAR[i];
            boolean bu = t.length == 1 ? secili == null : (t[1] + t[2] + t[3]).equalsIgnoreCase(secili);
            android.widget.LinearLayout.LayoutParams lp =
                new android.widget.LinearLayout.LayoutParams(0, UmitStil.dp(activity, 92), 1);
            lp.setMargins(bosluk, bosluk, bosluk, bosluk);
            satir.addView(temaKarti(activity, t, bu, v -> {
                pencere.dismiss();
                temaUygula(activity, t);
            }), lp);
        }
        if (TEMALAR.length % 2 != 0)
            satir.addView(new View(activity), new android.widget.LinearLayout.LayoutParams(0, 1, 1));
        android.widget.ScrollView kaydir = new android.widget.ScrollView(activity);
        kaydir.addView(liste);
        alan.addView(kaydir);
    }

    /** Kayıtlı arka plan, yazı ve imleç renkleri; tema seçilmemişse null. */
    private static String seciliTema() {
        File f = TermuxConstants.TERMUX_COLOR_PROPERTIES_FILE;
        if (!f.isFile()) return null;
        java.util.Properties p = new java.util.Properties();
        try (InputStream in = new FileInputStream(f)) {
            p.load(in);
        } catch (IOException e) {
            return null;
        }
        return p.getProperty("background", "") + p.getProperty("foreground", "") + p.getProperty("cursor", "");
    }

    private static View temaKarti(Context c, String[] t, boolean secili, View.OnClickListener tikla) {
        int zemin = Color.parseColor(t.length == 1 ? "#08160D" : t[1]);
        int yazi = Color.parseColor(t.length == 1 ? "#EDE6D3" : t[2]);
        int vurgu = Color.parseColor(t.length == 1 ? "#45E06A" : t[3]);

        android.widget.LinearLayout kart = new android.widget.LinearLayout(c);
        kart.setOrientation(android.widget.LinearLayout.VERTICAL);
        kart.setGravity(android.view.Gravity.CENTER_VERTICAL);
        android.graphics.drawable.StateListDrawable d = new android.graphics.drawable.StateListDrawable();
        d.addState(new int[]{android.R.attr.state_pressed}, kartYuzu(c, zemin, vurgu, secili, true));
        d.addState(new int[]{android.R.attr.state_focused}, kartYuzu(c, zemin, vurgu, true, false)); // TV kumandası
        d.addState(new int[]{}, kartYuzu(c, zemin, vurgu, secili, false));
        kart.setBackground(d);
        kart.setPadding(UmitStil.dp(c, 12), UmitStil.dp(c, 8), UmitStil.dp(c, 10), UmitStil.dp(c, 14));
        kart.setClickable(true);
        kart.setFocusable(true);
        kart.setOnClickListener(tikla);

        TextView ornek = new TextView(c);
        SpannableString s = new SpannableString("●  >_ Aa");
        s.setSpan(new ForegroundColorSpan(vurgu), 0, 5, 0);
        ornek.setText(s);
        ornek.setTextColor(yazi);
        ornek.setTextSize(13);
        ornek.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        kart.addView(ornek);

        TextView ad = new TextView(c);
        ad.setText((secili ? "✓ " : "") + UmitDil.c(t[0]));
        ad.setTextColor(yazi);
        ad.setTextSize(14);
        ad.setTypeface(Typeface.DEFAULT_BOLD);
        ad.setMaxLines(2);
        ad.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ad.setPadding(0, UmitStil.dp(c, 6), 0, 0);
        kart.addView(ad);
        return kart;
    }

    /** Altta koyu yan yüz, üstte geçişli parlak yüz; basılınca içeri iner. */
    private static android.graphics.drawable.Drawable kartYuzu(Context c, int zemin, int vurgu,
                                                              boolean secili, boolean basili) {
        android.graphics.drawable.GradientDrawable yan = new android.graphics.drawable.GradientDrawable();
        yan.setColor(UmitTema.karistir(vurgu, Color.BLACK, 0.55f));
        yan.setCornerRadius(UmitStil.dp(c, 18));
        android.graphics.drawable.GradientDrawable yuz = new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
            new int[]{UmitTema.karistir(zemin, vurgu, 0.28f), zemin});
        yuz.setCornerRadius(UmitStil.dp(c, 18));
        yuz.setStroke(UmitStil.dp(c, secili ? 3 : 1), secili ? vurgu : UmitTema.karistir(zemin, vurgu, 0.55f));
        android.graphics.drawable.LayerDrawable l =
            new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{yan, yuz});
        int in = UmitStil.dp(c, basili ? 4 : 0);
        l.setLayerInset(0, 0, in, 0, 0);
        l.setLayerInset(1, 0, in, 0, UmitStil.dp(c, 5) - in);
        return l;
    }

    private static void temaUygula(TermuxActivity activity, String[] t) {
        File f = TermuxConstants.TERMUX_COLOR_PROPERTIES_FILE;
        try {
            yedekle(f);
            if (t.length == 1) {
                if (f.exists() && !f.delete()) throw new IOException(UmitDil.c("Silinemedi"));
            } else {
                yaz(f, "background=" + t[1] + "\nforeground=" + t[2] + "\ncursor=" + t[3]
                    + "\ncolor2=" + t[3] + "\ncolor10=" + t[3] + "\n");
            }
            uygula(activity);
            logoSor(activity, t);
        } catch (IOException e) {
            hata(activity, e);
        }
    }

    /** İki renkli takım temalarının kendi logosu, ötekilerde vurgu rengi; varsayılan yeşil. */
    private static String logoAdi(String[] t) {
        if (t.length == 1) return "yesil";
        switch (t[0]) {
            case "Galatasaray": return "gs";
            case "Fenerbahçe": return "fb";
            case "Beşiktaş": return "bjk";
            case "Trabzonspor": return "ts";
            case "Bursaspor": return "bursa";
            case "Eskişehirspor": return "eses";
            case "Sakarya": return "sakarya";
            case "Türkiye": return "turkiye";
            default: return t[3].substring(1).toLowerCase(Locale.ROOT);
        }
    }

    /** "yesil" ve temalardaki bütün vurgu renkleri. */
    private static java.util.Set<String> logolar() {
        java.util.Set<String> s = new java.util.LinkedHashSet<>();
        for (String[] t : TEMALAR) s.add(logoAdi(t));
        return s;
    }

    /** Güncellemede seçili logo kaldırıldıysa uygulama simgesiz kalmasın. */
    static void logoOnar(Context c) {
        android.content.pm.PackageManager pm = c.getPackageManager();
        for (String ad : logolar())
            if (pm.getComponentEnabledSetting(takma(c, ad))
                == android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return;
        pm.setComponentEnabledSetting(takma(c, "yesil"),
            android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            android.content.pm.PackageManager.DONT_KILL_APP);
    }

    private static android.content.ComponentName takma(Context c, String ad) {
        return new android.content.ComponentName(c, "com.termux.app.umit.Logo_" + ad);
    }

    private static void logoSor(TermuxActivity a, String[] tema) {
        String ad = logoAdi(tema);
        android.content.pm.PackageManager pm = a.getPackageManager();
        int durum = pm.getComponentEnabledSetting(takma(a, ad));
        boolean kullanimda = durum == android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            || (ad.equals("yesil") && durum == android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT);
        android.content.SharedPreferences depo = a.getSharedPreferences("umit_logo", Context.MODE_PRIVATE);
        depo.edit().remove("bekleyen").apply();
        if (kullanimda) return;
        UmitTema.goster(new AlertDialog.Builder(a)
            .setTitle("Uygulama logosu")
            .setMessage("Uygulama logosu seçilen tema renginde olsun mu?")
            .setPositiveButton("Evet", (d, w) -> {
                if (UmitYenidenAc.acabilir(a)) {
                    kapatGosterAc(a, depo, ad);
                    return;
                }
                // Android 10+ uygulamanın kendini açmasına yalnızca bu izinle olanak verir
                UmitTema.goster(new AlertDialog.Builder(a)
                    .setMessage("Uygulamanın kendiliğinden açılması için \"Diğer uygulamaların üzerinde göster\" iznini verin, sonra temayı yeniden seçin.")
                    .setPositiveButton("İzin ver", (x, y) -> {
                        try {
                            a.startActivity(new android.content.Intent(
                                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                android.net.Uri.parse("package:" + a.getPackageName())));
                        } catch (RuntimeException e) {
                            hata(a, e);
                        }
                    })
                    .setNegativeButton("Vazgeç", null));
            })
            .setNegativeButton("Hayır", null));
    }

    /** Ana ekrana iner, yeni logo görünür, birkaç saniye sonra uygulama geri açılır. */
    private static void kapatGosterAc(TermuxActivity a, android.content.SharedPreferences depo, String ad) {
        depo.edit().putString("bekleyen", ad).apply();
        UmitTema.tost(a.getApplicationContext(),
            UmitDil.c("Logo değiştiriliyor, uygulama birazdan yeniden açılacak."), Toast.LENGTH_LONG).show();
        Context c = a.getApplicationContext();
        android.content.Intent ac = new android.content.Intent(c, TermuxActivity.class)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
        // Alarm, süreç kapatılsa da çalışır
        android.app.AlarmManager alarm = (android.app.AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (alarm != null)
            alarm.setExact(android.app.AlarmManager.RTC, System.currentTimeMillis() + 4000,
                android.app.PendingIntent.getActivity(c, 77, ac, android.app.PendingIntent.FLAG_UPDATE_CURRENT));
        a.moveTaskToBack(true); // arka plana geçince logo değişir
    }

    /**
     * Logoyu uygulama arka plana geçince değiştirir: Android simge değişirken açık ekranı kapatır.
     * Süreç ve terminal oturumları çalışmaya devam eder.
     */
    public static void bekleyenLogoyuUygula(Context c) {
        android.content.SharedPreferences depo = c.getSharedPreferences("umit_logo", Context.MODE_PRIVATE);
        String ad = depo.getString("bekleyen", null);
        if (ad == null || !logolar().contains(ad)) return;
        depo.edit().remove("bekleyen").apply();
        android.content.pm.PackageManager pm = c.getPackageManager();
        try {
            // Önce yenisi açılır; uygulama hiçbir an simgesiz kalmaz
            pm.setComponentEnabledSetting(takma(c, ad),
                android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                android.content.pm.PackageManager.DONT_KILL_APP);
            for (String diger : logolar())
                if (!diger.equals(ad))
                    pm.setComponentEnabledSetting(takma(c, diger),
                        android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        android.content.pm.PackageManager.DONT_KILL_APP);
        } catch (RuntimeException e) {
            hata(c, e);
        }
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
