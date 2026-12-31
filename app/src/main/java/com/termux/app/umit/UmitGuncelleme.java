package com.termux.app.umit;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.termux.BuildConfig;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** GitHub Releases'teki yeni sürümü bulur, indirir ve Android kurucusuna verir. */
public class UmitGuncelleme extends AppCompatActivity {

    private static final String DURUM = "com.umterm.GUNCELLEME_DURUMU";
    private static long sonDenetim;
    private static final Handler ZAMANLAYICI = new Handler(Looper.getMainLooper());
    private static AlertDialog acik;
    /** "Sonra" denen sürüm, uygulama kapanana kadar kendiliğinden yeniden sorulmaz. */
    private static int ertelenen;

    public static void denetle(Activity a) {
        denetle(a, false);
    }

    /** elle: kullanıcı istediyse bekleme süresi atlanır ve sonuç her durumda bildirilir. */
    static void denetle(Activity a, boolean elle) {
        if (BuildConfig.UMIT_DEPO.isEmpty()) {
            if (elle) bildir(a, "Bu APK GitHub'da derlenmediği için güncelleme denetlenemiyor.");
            return;
        }
        // Uygulama açık kaldığı sürece 5 dakikada bir yeniden bakılır
        ZAMANLAYICI.removeCallbacksAndMessages(null);
        ZAMANLAYICI.postDelayed(() -> {
            if (!a.isFinishing() && !a.isDestroyed()) denetle(a, false);
        }, 5 * 60 * 1000);
        long simdi = System.currentTimeMillis();
        if (!elle && simdi - sonDenetim < 2 * 60 * 1000) return;
        sonDenetim = simdi;
        new Thread(() -> {
            try {
                JSONObject s = new JSONObject(oku("https://api.github.com/repos/" + BuildConfig.UMIT_DEPO + "/releases/latest"));
                String etiket = s.getString("tag_name"); // v1.0.0-42
                int yeni = Integer.parseInt(etiket.substring(etiket.lastIndexOf('-') + 1));
                if (yeni <= BuildConfig.VERSION_CODE) {
                    if (elle) bildir(a, "Güncel sürüm kurulu (#" + BuildConfig.VERSION_CODE + ")");
                    return;
                }
                if (!elle && yeni == ertelenen) return;
                String ad = "UmitTerminal_" + Build.SUPPORTED_ABIS[0] + ".apk";
                JSONArray dosyalar = s.getJSONArray("assets");
                for (int i = 0; i < dosyalar.length(); i++) {
                    JSONObject d = dosyalar.getJSONObject(i);
                    if (!ad.equals(d.getString("name"))) continue;
                    String adres = d.getString("browser_download_url");
                    a.runOnUiThread(() -> {
                        if (a.isFinishing() || a.isDestroyed()) return;
                        if (acik != null && acik.isShowing()) return;
                        acik = new AlertDialog.Builder(a)
                            .setTitle("Yeni sürüm var (#" + yeni + ")")
                            .setMessage("Şimdi güncellensin mi? Kurulum sırasında açık oturumlar kapanır.")
                            .setPositiveButton("Güncelle", (x, w) ->
                                a.startActivity(new Intent(a, UmitGuncelleme.class).putExtra("adres", adres)))
                            .setNegativeButton("Sonra", (x, w) -> ertelenen = yeni)
                            .setCancelable(false) // geri tuşu veya dışarı dokunma kapatmasın
                            .show();
                    });
                    return;
                }
                if (elle) bildir(a, "Yeni sürümde bu cihaza uygun APK yok.");
            } catch (Exception e) {
                // Kendiliğinden denetimde sessiz kalınır, sonraki açılışta yeniden denenir
                sonDenetim = 0;
                if (elle) bildir(a, "Denetlenemedi: " + e.getMessage());
            }
        }).start();
    }

    private static void bildir(Activity a, String mesaj) {
        a.runOnUiThread(() -> Toast.makeText(a, mesaj, Toast.LENGTH_LONG).show());
    }

    private static HttpURLConnection baglan(String adres) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(adres).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        if (c.getResponseCode() != 200) throw new Exception("Sunucu hatası " + c.getResponseCode());
        return c;
    }

    private static String oku(String adres) throws Exception {
        try (InputStream in = baglan(adres).getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] t = new byte[8192];
            int n;
            while ((n = in.read(t)) != -1) out.write(t, 0, n);
            return out.toString("UTF-8");
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle("Güncelleme indiriliyor...");
        setFinishOnTouchOutside(false);
        String adres = getIntent().getStringExtra("adres");
        if (b == null && adres != null) new Thread(() -> kur(adres)).start();
    }

    private void kur(String adres) {
        PackageInstaller kurucu = getPackageManager().getPackageInstaller();
        int no = -1;
        try {
            no = kurucu.createSession(new PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL));
            try (PackageInstaller.Session oturum = kurucu.openSession(no)) {
                try (InputStream in = baglan(adres).getInputStream();
                     OutputStream out = oturum.openWrite("umit.apk", 0, -1)) {
                    byte[] t = new byte[65536];
                    int n;
                    while ((n = in.read(t)) != -1) out.write(t, 0, n);
                    oturum.fsync(out);
                }
                Intent i = new Intent(this, UmitGuncelleme.class).setAction(DURUM);
                oturum.commit(PendingIntent.getActivity(this, no, i,
                    PendingIntent.FLAG_UPDATE_CURRENT).getIntentSender());
            }
        } catch (Exception e) {
            if (no != -1) {
                try { kurucu.abandonSession(no); } catch (Exception ignored) { }
            }
            runOnUiThread(() -> bitir("Güncelleme başarısız: " + e.getMessage()));
        }
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (!DURUM.equals(i.getAction())) return;
        int durum = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (durum == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent onay = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (onay != null) startActivity(onay);
        } else if (durum == PackageInstaller.STATUS_SUCCESS) {
            finish();
        } else {
            bitir("Kurulamadı: " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
        }
    }

    private void bitir(String mesaj) {
        Toast.makeText(this, mesaj, Toast.LENGTH_LONG).show();
        finish();
    }
}
