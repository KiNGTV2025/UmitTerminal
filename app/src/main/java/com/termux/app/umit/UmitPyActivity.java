package com.termux.app.umit;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.termux.app.TermuxActivity;
import com.termux.app.TermuxService;
import com.termux.shared.net.uri.UriUtils;
import com.termux.shared.termux.TermuxConstants;
import com.termux.shared.termux.TermuxConstants.TERMUX_APP.TERMUX_SERVICE;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Seçilen, paylaşılan veya "birlikte aç" ile gelen .py dosyasını yeni bir oturumda çalıştırır. */
public class UmitPyActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(android.content.Context c) {
        super.attachBaseContext(com.termux.app.umit.UmitDil.sar(c));
    }

    private static final int DOSYA_SEC = 1;
    private static final int IZIN = 2;

    /** $1 dosya yoludur; yol komut metnine gömülmez. */
    private static final String CALISTIR_BAS =
        "trap : INT; k=\"$PREFIX/libexec/umit/calistir.py\"; [ -f \"$k\" ] || k=; python ${k:+\"$k\"} \"$1\"; kod=$?; trap - INT; " +
        "echo; echo \"[ÜmitTerminal] ";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) return; // seçici veya onay penceresi zaten açıktı

        if (!new File(TermuxConstants.TERMUX_BIN_PREFIX_DIR_PATH, "python").exists()) {
            com.termux.app.umit.UmitTema.tost(this, UmitDil.c("Önce kurulum tamamlanmalı, sonra tekrar deneyin."), Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, TermuxActivity.class));
            finish();
            return;
        }

        Intent intent = getIntent();
        Uri uri = Intent.ACTION_SEND.equals(intent.getAction())
            ? intent.getParcelableExtra(Intent.EXTRA_STREAM)
            : intent.getData();

        if (uri != null) {
            hazirla(uri);
        } else {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED)
                dosyaSec();
            else
                requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE}, IZIN);
        }
    }

    @Override
    public void onRequestPermissionsResult(int kod, String[] izinler, int[] sonuc) {
        super.onRequestPermissionsResult(kod, izinler, sonuc);
        if (kod == IZIN) dosyaSec(); // reddedilirse de seçici denenir
    }

    /** Telefondaki ve ev klasöründeki .py dosyalarını listeler; başka uygulamanın seçicisine gerek kalmaz. */
    private void dosyaSec() {
        new Thread(() -> {
            List<File> liste = new ArrayList<>();
            tara(Environment.getExternalStorageDirectory(), 4, liste);
            tara(new File(TermuxConstants.TERMUX_HOME_DIR_PATH), 4, liste);
            Collections.sort(liste, (x, y) -> Long.compare(y.lastModified(), x.lastModified()));
            runOnUiThread(() -> listele(liste));
        }).start();
    }

    private static void tara(File klasor, int derinlik, List<File> liste) {
        File[] icerik = klasor.listFiles();
        if (icerik == null) return;
        for (File f : icerik) {
            String ad = f.getName().toLowerCase(Locale.ROOT);
            if (f.isDirectory()) {
                // gizli klasörler, uygulama verileri ve bağlantılar (~/storage) atlanır
                if (derinlik > 0 && !ad.startsWith(".") && !ad.equals("android") && !ad.equals("storage"))
                    tara(f, derinlik - 1, liste);
            } else if (ad.endsWith(".py") || ad.endsWith(".pyw")) {
                liste.add(f);
            }
        }
    }

    private void listele(List<File> liste) {
        if (isFinishing() || isDestroyed()) return;
        if (liste.isEmpty()) {
            sistemSecici();
            return;
        }
        String[] adlar = new String[liste.size()];
        for (int i = 0; i < adlar.length; i++)
            adlar[i] = liste.get(i).getName() + "\n" + liste.get(i).getParent();
        UmitTema.goster(new AlertDialog.Builder(this)
            .setTitle("Çalıştırılacak Python dosyası")
            .setItems(adlar, (d, i) -> calistir(liste.get(i)))
            .setNeutralButton("Başka yerden seç", (d, w) -> sistemSecici())
            .setNegativeButton(android.R.string.cancel, (d, w) -> finish())
            .setOnCancelListener(d -> finish())
            );
    }

    private void sistemSecici() {
            Intent sec = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            sec.addCategory(Intent.CATEGORY_OPENABLE);
            sec.setType("*/*");
            try {
                startActivityForResult(sec, DOSYA_SEC);
            } catch (Exception e) {
                hata(UmitDil.c("Bu cihazda dosya seçici yok. Terminalde: python dosya.py"));
            }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != DOSYA_SEC) return;
        if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null)
            hazirla(data.getData());
        else
            finish();
    }

    private void hazirla(Uri uri) {
        try {
            File yerel = yerelDosya(uri);
            String ad = yerel != null ? yerel.getName() : gorunenAd(uri);
            String kucuk = ad.toLowerCase(Locale.ROOT);
            if (!kucuk.endsWith(".py") && !kucuk.endsWith(".pyw")) {
                hata(UmitDil.c("Bu bir Python dosyası değil:") + " " + ad);
                return;
            }

            String aciklama = yerel != null
                ? yerel.getAbsolutePath()
                : ad + "\n\n" + UmitDil.c("Dosya ~/gelen klasörüne kopyalanacak. Yanındaki diğer modüller kopyalanmaz; yerinde çalıştırmak için terminalde bir kez termux-setup-storage yazın.");

            UmitTema.goster(new AlertDialog.Builder(this)
                .setTitle("Bu dosya çalıştırılsın mı?")
                .setMessage(aciklama)
                .setPositiveButton("Çalıştır", (d, w) -> {
                    try {
                        calistir(yerel != null ? yerel : kopyala(uri, ad));
                    } catch (Exception e) {
                        hata(UmitDil.c("Dosya okunamadı. Silinmiş veya taşınmış olabilir; klasöründen yeniden seçin.") + "\n" + e.getMessage() + "\n" + UmitDil.c("Kaynak:") + " " + uri.getAuthority());
                    }
                })
                .setNegativeButton(android.R.string.cancel, (d, w) -> finish())
                .setOnCancelListener(d -> finish())
                );
        } catch (Exception e) {
            hata(String.valueOf(e.getMessage()));
        }
    }

    /** Dosya doğrudan okunabiliyorsa gerçek yolunu döndürür, yoksa null. */
    private File yerelDosya(Uri uri) {
        String yol = null;
        if ("file".equals(uri.getScheme())) {
            yol = uri.getPath();
        } else if ("com.android.externalstorage.documents".equals(uri.getAuthority())
            && DocumentsContract.isDocumentUri(this, uri)) {
            String[] parca = DocumentsContract.getDocumentId(uri).split(":", 2);
            if (parca.length == 2)
                yol = new File("primary".equals(parca[0]) ? Environment.getExternalStorageDirectory()
                    : new File("/storage", parca[0]), parca[1]).getPath();
        } else {
            yol = kayitliYol(uri);
        }
        if (yol == null) return null;
        File dosya = new File(yol);
        return dosya.isFile() && dosya.canRead() ? dosya : null;
    }

    /** İndirilenler ve medya seçicilerinin verdiği adresten dosya yolunu bulmayı dener. */
    private String kayitliYol(Uri uri) {
        try {
            if (DocumentsContract.isDocumentUri(this, uri)) {
                String id = DocumentsContract.getDocumentId(uri);
                if (id.startsWith("raw:")) return id.substring(4);
                int ayrac = id.indexOf(':');
                String no = id.substring(ayrac + 1);
                if (no.matches("\\d+"))
                    return veriSutunu(MediaStore.Files.getContentUri("external"), "_id=" + no);
            }
            return veriSutunu(uri, null);
        } catch (Exception e) {
            return null;
        }
    }

    private String veriSutunu(Uri uri, String kosul) {
        try (Cursor c = getContentResolver().query(uri, new String[]{"_data"}, kosul, null, null)) {
            return c != null && c.moveToFirst() ? c.getString(0) : null;
        }
    }

    private String gorunenAd(Uri uri) {
        String ad = null;
        if ("content".equals(uri.getScheme())) {
            try (Cursor c = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (c != null && c.moveToFirst()) ad = c.getString(0);
            }
        }
        if (ad == null) ad = uri.getLastPathSegment();
        if (ad == null) ad = "betik.py";
        return new File(ad).getName();
    }

    private File kopyala(Uri uri, String ad) throws IOException {
        File klasor = new File(TermuxConstants.TERMUX_HOME_DIR_PATH, "gelen");
        if (!klasor.isDirectory() && !klasor.mkdirs())
            throw new IOException(UmitDil.c("Klasör oluşturulamadı") + ": " + klasor);
        File hedef = new File(klasor, ad);
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException(UmitDil.c("Dosya açılamadı"));
            try (OutputStream out = new FileOutputStream(hedef)) {
                byte[] tampon = new byte[8192];
                int n;
                while ((n = in.read(tampon)) != -1) out.write(tampon, 0, n);
            }
        }
        return hedef;
    }

    private void calistir(File dosya) {
        Intent i = new Intent(TERMUX_SERVICE.ACTION_SERVICE_EXECUTE,
            UriUtils.getFileUri(TermuxConstants.TERMUX_BIN_PREFIX_DIR_PATH + "/bash"));
        i.setClass(this, TermuxService.class);
        i.putExtra(TERMUX_SERVICE.EXTRA_ARGUMENTS,
            new String[]{"-l", "-c", CALISTIR_BAS + UmitDil.c("çıkış kodu") + ": $kod\"; exec bash -l", "umitpy", dosya.getAbsolutePath()});
        i.putExtra(TERMUX_SERVICE.EXTRA_WORKDIR, dosya.getParent());
        i.putExtra(TERMUX_SERVICE.EXTRA_SHELL_NAME, dosya.getName());
        // Ekranı kendimiz açıyoruz; böylece "diğer uygulamaların üzerinde göster" izni gerekmez.
        i.putExtra(TERMUX_SERVICE.EXTRA_SESSION_ACTION, String.valueOf(
            TERMUX_SERVICE.VALUE_EXTRA_SESSION_ACTION_SWITCH_TO_NEW_SESSION_AND_DONT_OPEN_ACTIVITY));
        startService(i);
        startActivity(new Intent(this, TermuxActivity.class));
        finish();
    }

    private void hata(String mesaj) {
        com.termux.app.umit.UmitTema.tost(this, mesaj, Toast.LENGTH_LONG).show();
        finish();
    }
}
