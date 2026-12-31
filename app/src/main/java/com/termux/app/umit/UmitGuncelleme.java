package com.termux.app.umit;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInstaller;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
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
import java.util.Locale;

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
                    long boyut = d.optLong("size");
                    a.runOnUiThread(() -> {
                        if (a.isFinishing() || a.isDestroyed()) return;
                        if (acik != null && acik.isShowing()) return;
                        acik = UmitTema.goster(new AlertDialog.Builder(a)
                            .setTitle("Yeni sürüm var (#" + yeni + ")")
                            .setMessage("Boyut: " + mb(boyut) + " MB\n\nŞimdi güncellensin mi? Kurulum sırasında açık oturumlar kapanır.")
                            .setPositiveButton("Güncelle", (x, w) ->
                                a.startActivity(new Intent(a, UmitGuncelleme.class)
                                    .putExtra("adres", adres).putExtra("boyut", boyut).putExtra("surum", yeni)))
                            .setNegativeButton("Sonra", (x, w) -> ertelenen = yeni)
                            .setCancelable(false) // geri tuşu veya dışarı dokunma kapatmasın
                            );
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

    private String adres;
    private long boyut;
    private volatile boolean iptal;
    private boolean calisiyor, gorunur;
    private int oturumNo = -1;
    /** Android'in kurulum onayı; ekrana dönülünce ya da düğmeyle açılır. */
    private Intent onay;

    private TextView yuzde, durum, indirilen, hiz, kalan;
    private UmitLogoBar logo, cubuk;
    private Button eylem, tarayici;

    private final BroadcastReceiver sonuc = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if (i.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1) != oturumNo) return;
            int kod = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
            if (kod == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                onay = i.getParcelableExtra(Intent.EXTRA_INTENT);
                durum.setText("Kurulum onayı bekleniyor");
                eylemGoster("Kur", () -> onayAc());
                if (gorunur) onayAc();
            } else if (kod == PackageInstaller.STATUS_SUCCESS) {
                finish();
            } else {
                hata("Kurulamadı: " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
            }
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        supportRequestWindowFeature(Window.FEATURE_NO_TITLE);
        setFinishOnTouchOutside(false);
        adres = getIntent().getStringExtra("adres");
        boyut = getIntent().getLongExtra("boyut", 0);
        if (adres == null) {
            finish();
            return;
        }
        ekraniKur(getIntent().getIntExtra("surum", 0));
        registerReceiver(sonuc, new IntentFilter(DURUM));
        basla();
    }

    @Override
    protected void onResume() {
        super.onResume();
        gorunur = true;
    }

    @Override
    protected void onPause() {
        super.onPause();
        gorunur = false;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (adres == null) return;
        iptal = true;
        unregisterReceiver(sonuc);
        if (isFinishing()) oturumBirak();
    }

    private void ekraniKur(int surum) {
        LinearLayout kok = new LinearLayout(this);
        kok.setOrientation(LinearLayout.VERTICAL);
        kok.setGravity(Gravity.CENTER_HORIZONTAL);
        int b = UmitStil.dp(this, 18);
        kok.setPadding(b, b, b, b / 2);

        logo = new UmitLogoBar(this, false);
        kok.addView(logo, new LinearLayout.LayoutParams(-1, UmitStil.dp(this, 130)));
        yuzde = yazi(kok, "%0", 30, UmitTema.vurgu());
        yazi(kok, "Yeni sürüm indiriliyor", 17, UmitTema.vurgu());
        yazi(kok, "ÜmitTerminal #" + surum, 12, UmitTema.soluk());
        cubuk = new UmitLogoBar(this, true);
        LinearLayout.LayoutParams yer = new LinearLayout.LayoutParams(-1, UmitStil.dp(this, 44));
        yer.setMargins(0, b / 2, 0, b / 2);
        kok.addView(cubuk, yer);

        LinearLayout satir = new LinearLayout(this);
        indirilen = kutu(satir, "İndirilen");
        hiz = kutu(satir, "Hız");
        kalan = kutu(satir, "Kalan süre");
        kok.addView(satir, new LinearLayout.LayoutParams(-1, -2));
        durum = yazi(kok, "", 12, UmitTema.yazi());

        LinearLayout dugmeler = new LinearLayout(this);
        dugmeler.setGravity(Gravity.END);
        eylem = UmitStil.dugme(this, "", () -> { });
        dugmeler.addView(eylem);
        tarayici = UmitStil.dugme(this, "Tarayıcıdan indir", this::tarayicidaAc);
        tarayici.setVisibility(View.GONE);
        dugmeler.addView(tarayici);
        Button vazgec = UmitStil.dugme(this, "İptal", this::finish);
        LinearLayout.LayoutParams ara = new LinearLayout.LayoutParams(-2, -2);
        ara.setMarginStart(UmitStil.dp(this, 8));
        dugmeler.addView(vazgec, ara);
        kok.addView(dugmeler, new LinearLayout.LayoutParams(-1, -2));

        ScrollView kaydir = new ScrollView(this);
        kaydir.addView(kok);
        setContentView(kaydir);
        GradientDrawable zemin = new GradientDrawable();
        zemin.setColor(UmitTema.zemin());
        zemin.setCornerRadius(UmitStil.dp(this, 24));
        zemin.setStroke(UmitStil.dp(this, 1), UmitTema.saydam(UmitTema.vurgu(), 0x60));
        getWindow().setBackgroundDrawable(zemin);
        int genislik = Math.min(UmitStil.dp(this, 360), getResources().getDisplayMetrics().widthPixels * 92 / 100);
        getWindow().setLayout(genislik, -2);
    }

    private TextView yazi(LinearLayout ust, String metin, int boy, int renk) {
        TextView t = new TextView(this);
        t.setText(metin);
        t.setTextSize(boy);
        t.setTextColor(renk);
        t.setGravity(Gravity.CENTER);
        if (boy >= 17) t.setTypeface(Typeface.DEFAULT_BOLD);
        ust.addView(t);
        return t;
    }

    private TextView kutu(LinearLayout satir, String ad) {
        LinearLayout k = new LinearLayout(this);
        k.setOrientation(LinearLayout.VERTICAL);
        k.setPadding(0, UmitStil.dp(this, 7), 0, UmitStil.dp(this, 7));
        GradientDrawable g = new GradientDrawable();
        g.setColor(UmitTema.saydam(UmitTema.vurgu(), 0x1A));
        g.setCornerRadius(UmitStil.dp(this, 12));
        k.setBackground(g);
        yazi(k, ad, 10, UmitTema.soluk());
        TextView deger = yazi(k, "…", 12, UmitTema.yazi());
        LinearLayout.LayoutParams yer = new LinearLayout.LayoutParams(0, -2, 1);
        yer.setMargins(UmitStil.dp(this, 3), 0, UmitStil.dp(this, 3), 0);
        satir.addView(k, yer);
        return deger;
    }

    private void eylemGoster(String ad, Runnable is) {
        eylem.setText(ad);
        eylem.setOnClickListener(v -> is.run());
        eylem.setVisibility(View.VISIBLE);
    }

    private void basla() {
        if (calisiyor) return;
        calisiyor = true;
        iptal = false;
        onay = null;
        oturumBirak();
        eylem.setVisibility(View.GONE);
        tarayici.setVisibility(View.GONE);
        durum.setText("Bağlanıyor…");
        ilerle(0, boyut, 0);
        new Thread(this::indirVeKur).start();
    }

    private void indirVeKur() {
        PackageInstaller kurucu = getPackageManager().getPackageInstaller();
        try {
            int no = kurucu.createSession(new PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL));
            oturumNo = no;
            try (PackageInstaller.Session oturum = kurucu.openSession(no)) {
                HttpURLConnection bag = baglan(adres);
                long toplam = boyut > 0 ? boyut : bag.getContentLength();
                long inen = 0;
                try (InputStream in = bag.getInputStream();
                     OutputStream out = oturum.openWrite("umit.apk", 0, -1)) {
                    byte[] t = new byte[65536];
                    int n;
                    long son = System.currentTimeMillis(), sonInen = 0;
                    double ortalama = 0;
                    while ((n = in.read(t)) != -1) {
                        if (iptal) return;
                        out.write(t, 0, n);
                        inen += n;
                        long simdi = System.currentTimeMillis();
                        if (simdi - son >= 500) {
                            double anlik = (inen - sonInen) * 1000.0 / (simdi - son);
                            ortalama = ortalama == 0 ? anlik : ortalama * 0.7 + anlik * 0.3;
                            son = simdi;
                            sonInen = inen;
                            long su = inen;
                            double h = ortalama;
                            runOnUiThread(() -> {
                                durum.setText("");
                                ilerle(su, toplam, h);
                            });
                        }
                    }
                    if (toplam > 0 && inen != toplam) throw new Exception("İndirme yarım kaldı");
                    oturum.fsync(out);
                }
                long su = inen;
                runOnUiThread(() -> {
                    ilerle(su, su, 0);
                    kalan.setText("Bitti");
                    durum.setText("Kuruluyor…");
                });
                if (iptal) return;
                Intent i = new Intent(DURUM).setPackage(getPackageName());
                // 0x02000000 = FLAG_MUTABLE: sistem sonucu bu niyetin içine yazar
                oturum.commit(PendingIntent.getBroadcast(this, no, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | 0x02000000).getIntentSender());
            }
        } catch (Exception e) {
            if (!iptal) runOnUiThread(() -> hata("Güncelleme başarısız: " + e.getMessage()));
        }
    }

    private void ilerle(long inen, long toplam, double bayt) {
        float oran = toplam > 0 ? Math.min(1f, inen / (float) toplam) : 0;
        yuzde.setText("%" + (int) (oran * 100));
        logo.oran(oran);
        cubuk.oran(oran);
        indirilen.setText(mb(inen) + " / " + mb(toplam) + " MB");
        hiz.setText(bayt > 0 ? mb((long) bayt) + " MB/sn" : "…");
        if (bayt > 0 && toplam > inen) {
            long sn = (long) Math.ceil((toplam - inen) / bayt);
            kalan.setText(sn < 60 ? sn + " sn" : sn / 60 + " dk " + sn % 60 + " sn");
        } else {
            kalan.setText("…");
        }
    }

    private static String mb(long bayt) {
        return String.format(new Locale("tr"), "%.1f", bayt / 1048576.0);
    }

    private void onayAc() {
        if (onay == null) return;
        try {
            startActivity(onay);
        } catch (Exception e) {
            hata("Kurulum ekranı açılamadı: " + e.getMessage());
        }
    }

    private void hata(String mesaj) {
        calisiyor = false;
        durum.setText(mesaj + "\nOlmazsa tarayıcıdan indirip elle kurun.");
        eylemGoster("Tekrar dene", this::basla);
        tarayici.setVisibility(View.VISIBLE);
    }

    private void tarayicidaAc() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(adres)));
            finish();
        } catch (Exception e) {
            Toast.makeText(this, "Tarayıcı açılamadı", Toast.LENGTH_LONG).show();
        }
    }

    private void oturumBirak() {
        if (oturumNo == -1) return;
        try {
            getPackageManager().getPackageInstaller().abandonSession(oturumNo);
        } catch (Exception ignored) { }
        oturumNo = -1;
    }
}
