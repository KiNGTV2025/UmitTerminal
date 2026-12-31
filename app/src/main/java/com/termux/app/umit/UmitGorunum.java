package com.termux.app.umit;

import android.content.Context;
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
        {"Ümit altın (varsayılan)"},
        {"Dracula", "#282a36", "#f8f8f2", "#ff79c6"},
        {"Nord", "#2e3440", "#d8dee9", "#88c0d0"},
        {"Matrix", "#000000", "#33ff66", "#33ff66"},
        {"Gruvbox", "#282828", "#ebdbb2", "#fe8019"},
        {"Solarized koyu", "#002b36", "#93a1a1", "#b58900"},
        {"Açık", "#fafafa", "#202020", "#1565c0"}
    };

    private static final String[][] TUSLAR = {
        {"Varsayılan (iki satır)", null},
        {"Tek satır", "[['ESC','TAB','CTRL','ALT','-','/','LEFT','DOWN','UP','RIGHT']]"},
        {"Kodlama", "[['ESC','/','-','_','=','|','HOME','UP','END','PGUP'],['TAB','CTRL','ALT','{','}','(','LEFT','DOWN','RIGHT','PGDN']]"},
        {"Kendim yazacağım", ""}
    };

    private UmitGorunum() {}

    static void goster(TermuxActivity activity) {
        new AlertDialog.Builder(activity)
            .setTitle("Görünüm")
            .setItems(new String[]{"Tema", "Yazı tipi", "Tuş satırı"}, (d, i) -> {
                if (i == 0) tema(activity);
                else if (i == 1) yaziTipi(activity);
                else tuslar(activity);
            })
            .setNegativeButton("Kapat", null)
            .show();
    }

    private static void tema(TermuxActivity activity) {
        String[] adlar = new String[TEMALAR.length];
        for (int i = 0; i < adlar.length; i++) adlar[i] = TEMALAR[i][0];
        new AlertDialog.Builder(activity).setTitle("Tema").setItems(adlar, (d, i) -> {
            File f = TermuxConstants.TERMUX_COLOR_PROPERTIES_FILE;
            String[] t = TEMALAR[i];
            try {
                yedekle(f);
                if (t.length == 1) {
                    if (f.exists() && !f.delete()) throw new IOException("Silinemedi");
                } else {
                    yaz(f, "background=" + t[1] + "\nforeground=" + t[2] + "\ncursor=" + t[3] + "\n");
                }
                uygula(activity);
            } catch (IOException e) {
                hata(activity, e);
            }
        }).show();
    }

    private static void yaziTipi(TermuxActivity activity) {
        List<File> liste = new ArrayList<>();
        File[] sistem = new File("/system/fonts").listFiles();
        if (sistem != null)
            for (File f : sistem)
                if (f.getName().toLowerCase(Locale.ROOT).contains("mono")) liste.add(f);
        String[] adlar = new String[liste.size() + 1];
        adlar[0] = "Varsayılan";
        for (int i = 0; i < liste.size(); i++) adlar[i + 1] = liste.get(i).getName();
        new AlertDialog.Builder(activity).setTitle("Yazı tipi (kendi .ttf dosyanız: Dosyalar > basılı tut)")
            .setItems(adlar, (d, i) -> {
                try {
                    yaziTipiYap(i == 0 ? null : liste.get(i - 1));
                    uygula(activity);
                } catch (IOException e) {
                    hata(activity, e);
                }
            }).show();
    }

    static void yaziTipiYap(File kaynak) throws IOException {
        File hedef = TermuxConstants.TERMUX_FONT_FILE;
        yedekle(hedef);
        if (kaynak == null) {
            if (hedef.exists() && !hedef.delete()) throw new IOException("Silinemedi");
        } else if (!kaynak.getCanonicalFile().equals(hedef.getCanonicalFile())) {
            kopyala(kaynak, hedef);
        }
        bekleyen = true;
    }

    private static void tuslar(TermuxActivity activity) {
        String[] adlar = new String[TUSLAR.length];
        for (int i = 0; i < adlar.length; i++) adlar[i] = TUSLAR[i][0];
        new AlertDialog.Builder(activity).setTitle("Tuş satırı").setItems(adlar, (d, i) -> {
            if (!"".equals(TUSLAR[i][1])) {
                tusYaz(activity, TUSLAR[i][1]);
                return;
            }
            EditText e = new EditText(activity);
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            e.setText(TUSLAR[1][1]);
            new AlertDialog.Builder(activity).setTitle("Tuşlar")
                .setView(e)
                .setPositiveButton("Uygula", (p, w) -> tusYaz(activity, e.getText().toString().replace("\n", " ").trim()))
                .setNegativeButton("Vazgeç", null)
                .show();
        }).show();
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
        TermuxActivity.updateTermuxActivityStyling(activity, false);
    }

    private static void hata(Context c, Exception e) {
        Toast.makeText(c, "Yapılamadı: " + e.getMessage(), Toast.LENGTH_LONG).show();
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
        if (!k.isDirectory() && !k.mkdirs()) throw new IOException("Klasör oluşturulamadı");
        try (OutputStream o = new FileOutputStream(f)) {
            o.write(metin.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void kopyala(File kaynak, File hedef) throws IOException {
        byte[] veri = oku(kaynak);
        File k = hedef.getParentFile();
        if (!k.isDirectory() && !k.mkdirs()) throw new IOException("Klasör oluşturulamadı");
        try (OutputStream o = new FileOutputStream(hedef)) {
            o.write(veri);
        }
    }
}
