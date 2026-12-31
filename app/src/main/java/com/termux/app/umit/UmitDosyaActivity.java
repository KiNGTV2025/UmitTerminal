package com.termux.app.umit;

import android.content.Intent;
import android.os.Bundle;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.text.format.Formatter;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.termux.shared.termux.TermuxConstants;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Basit dosya yöneticisi: dokun = aç, basılı tut = işlemler. Kumandayla da kullanılır. */
public class UmitDosyaActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(android.content.Context c) {
        super.attachBaseContext(com.termux.app.umit.UmitDil.sar(c));
    }

    private File klasor;
    private TextView yol;
    private ListView liste;
    private final List<File> dosyalar = new ArrayList<>();

    @Override
    protected void onCreate(Bundle durum) {
        super.onCreate(durum);
        setTitle("Dosyalar");
        UmitTema.ekran(this);
        String kayitli = durum == null ? null : durum.getString("klasor");
        klasor = new File(kayitli != null ? kayitli : TermuxConstants.TERMUX_HOME_DIR_PATH);

        LinearLayout kok = new LinearLayout(this);
        kok.setOrientation(LinearLayout.VERTICAL);
        LinearLayout cubuk = new LinearLayout(this);
        cubuk.addView(dugme("Ev", () -> git(new File(TermuxConstants.TERMUX_HOME_DIR_PATH))));
        cubuk.addView(dugme("Telefon", () -> git(new File("/sdcard"))));
        cubuk.addView(dugme("Yeni", this::yeni));
        cubuk.addView(dugme("Terminal", () -> UmitCalistir.kabuk(this, klasor)));
        kok.setPadding(UmitStil.dp(this, 8), UmitStil.dp(this, 8), UmitStil.dp(this, 8), 0);
        kok.addView(UmitStil.baslik(this, "Dosyalar"));
        yol = new TextView(this);
        yol.setTextColor(UmitTema.soluk());
        yol.setPadding(24, 8, 24, 8);
        liste = new ListView(this);
        liste.setDivider(null);
        liste.setDividerHeight(UmitStil.dp(this, 6));
        liste.setOnItemClickListener((p, v, i, id) -> ac(dosyalar.get(i)));
        liste.setOnItemLongClickListener((p, v, i, id) -> {
            islemler(dosyalar.get(i));
            return true;
        });
        kok.addView(cubuk);
        kok.addView(yol);
        kok.addView(liste);
        setContentView(kok);
    }

    private Button dugme(String ad, Runnable is) {
        Button b = UmitStil.dugme(this, ad, is);
        LinearLayout.LayoutParams yer = new LinearLayout.LayoutParams(0, UmitStil.dp(this, 40), 1);
        yer.setMargins(UmitStil.dp(this, 4), 0, UmitStil.dp(this, 4), 0);
        b.setLayoutParams(yer);
        return b;
    }

    @Override
    protected void onResume() {
        super.onResume();
        yenile();
    }

    @Override
    protected void onSaveInstanceState(Bundle durum) {
        super.onSaveInstanceState(durum);
        durum.putString("klasor", klasor.getPath());
    }

    @Override
    public void onBackPressed() {
        File ust = klasor.getParentFile();
        if (klasor.getPath().equals(TermuxConstants.TERMUX_HOME_DIR_PATH) || klasor.getPath().equals("/sdcard")
            || ust == null) super.onBackPressed();
        else git(ust);
    }

    private void git(File hedef) {
        if (hedef.listFiles() == null) {
            mesaj("Klasör okunamadı. Telefon için terminalde termux-setup-storage yazın.");
            return;
        }
        klasor = hedef;
        yenile();
    }

    private void yenile() {
        yol.setText(klasor.getPath());
        dosyalar.clear();
        File[] hepsi = klasor.listFiles();
        if (hepsi != null) {
            Arrays.sort(hepsi, (a, b) -> a.isDirectory() != b.isDirectory()
                ? (a.isDirectory() ? -1 : 1)
                : a.getName().compareToIgnoreCase(b.getName()));
            dosyalar.addAll(Arrays.asList(hepsi));
        }
        liste.setAdapter(new ArrayAdapter<File>(this, android.R.layout.simple_list_item_2, android.R.id.text1, dosyalar) {
            @Override
            public View getView(int i, View eski, ViewGroup ust) {
                View v = super.getView(i, eski, ust);
                File f = dosyalar.get(i);
                v.setBackground(UmitTema.kart(getContext()));
                TextView ad = v.findViewById(android.R.id.text1);
                ad.setText((f.isDirectory() ? "📁  " : "📄  ") + f.getName());
                ad.setTextColor(UmitTema.yazi());
                TextView bilgi = v.findViewById(android.R.id.text2);
                bilgi.setText(f.isDirectory() ? UmitDil.c("Klasör") : Formatter.formatShortFileSize(getContext(), f.length()));
                bilgi.setTextColor(UmitTema.soluk());
                return v;
            }
        });
    }

    private void ac(File f) {
        if (f.isDirectory()) git(f);
        else startActivity(new Intent(this, UmitEditorActivity.class).putExtra("yol", f.getPath()));
    }

    private void islemler(File f) {
        List<String> secenekler = new ArrayList<>(Arrays.asList("Aç", "Yeniden adlandır", "Sil"));
        if (f.isFile() && UmitCalistir.calisabilir(f)) secenekler.add("Çalıştır");
        String ad = f.getName().toLowerCase(Locale.ROOT);
        if (f.isFile() && (ad.endsWith(".ttf") || ad.endsWith(".otf"))) secenekler.add("Yazı tipi yap");
        UmitTema.goster(new AlertDialog.Builder(this).setTitle(f.getName())
            .setItems(secenekler.toArray(new String[0]), (d, i) -> {
                switch (secenekler.get(i)) {
                    case "Aç":
                        ac(f);
                        break;
                    case "Yeniden adlandır":
                        adSor("Yeni ad", f.getName(), yeniAd -> {
                            File hedef = new File(klasor, yeniAd);
                            if (hedef.exists() || !f.renameTo(hedef)) mesaj("Yeniden adlandırılamadı");
                            yenile();
                        });
                        break;
                    case "Sil":
                        UmitTema.goster(new AlertDialog.Builder(this)
                            .setTitle("Silinsin mi?")
                            .setMessage(f.getPath() + "\n\n" + UmitDil.c("Bu işlem geri alınamaz."))
                            .setPositiveButton("Sil", (p, w) -> {
                                if (!sil(f)) mesaj("Silinemedi");
                                yenile();
                            })
                            .setNegativeButton("Vazgeç", null));
                        break;
                    case "Çalıştır":
                        UmitCalistir.betik(this, f);
                        break;
                    default:
                        try {
                            UmitGorunum.yaziTipiYap(f);
                            mesaj("Terminale dönünce uygulanır");
                        } catch (IOException e) {
                            mesaj(e.getMessage());
                        }
                }
            }));
    }

    /** Kısayolların (ör. ~/storage) hedefine girmez, yalnızca kısayolu siler. */
    private static boolean sil(File f) {
        try {
            if (!OsConstants.S_ISLNK(Os.lstat(f.getPath()).st_mode) && f.isDirectory()) {
                File[] icerik = f.listFiles();
                if (icerik == null) return false;
                for (File alt : icerik)
                    if (!sil(alt)) return false;
            }
        } catch (ErrnoException e) {
            return false;
        }
        return f.delete();
    }

    private void yeni() {
        UmitTema.goster(new AlertDialog.Builder(this)
            .setItems(new String[]{"Yeni dosya", "Yeni klasör"}, (d, i) -> adSor("Ad", "", ad -> {
                File f = new File(klasor, ad);
                try {
                    boolean oldu = i == 0 ? f.createNewFile() : f.mkdir();
                    if (!oldu) mesaj("Oluşturulamadı (aynı ad olabilir)");
                    else if (i == 0) ac(f);
                } catch (IOException e) {
                    mesaj(e.getMessage());
                }
                yenile();
            })));
    }

    private interface Ad {
        void al(String ad);
    }

    private void adSor(String baslik, String eski, Ad sonuc) {
        EditText e = new EditText(this);
        e.setSingleLine();
        e.setText(eski);
        UmitTema.goster(new AlertDialog.Builder(this).setTitle(baslik).setView(e)
            .setPositiveButton("Tamam", (d, w) -> {
                String ad = e.getText().toString().trim();
                if (ad.isEmpty() || ad.contains("/") || ad.equals(".") || ad.equals("..")) mesaj("Geçersiz ad");
                else sonuc.al(ad);
            })
            .setNegativeButton("Vazgeç", null)
            );
    }

    private void mesaj(String m) {
        com.termux.app.umit.UmitTema.tost(this, UmitDil.c(m), Toast.LENGTH_LONG).show();
    }
}
