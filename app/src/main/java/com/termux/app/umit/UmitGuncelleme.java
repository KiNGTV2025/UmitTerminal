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
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicLong;
import java.io.RandomAccessFile;
import java.io.IOException;
import java.io.FileInputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

/** GitHub Releases'teki yeni sürümü bulur, indirir ve Android kurucusuna verir. */
public class UmitGuncelleme extends AppCompatActivity {

    @Override
    protected void attachBaseContext(android.content.Context c) {
        super.attachBaseContext(com.termux.app.umit.UmitDil.sar(c));
    }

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
            if (elle) bildir(a, UmitDil.c("Bu APK GitHub'da derlenmediği için güncelleme denetlenemiyor."));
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
                    if (elle) bildir(a, UmitDil.c("Güncel sürüm kurulu") + " (#" + BuildConfig.VERSION_CODE + ")");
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
                            .setTitle(UmitDil.c("Yeni sürüm var") + " (#" + yeni + ")")
                            .setMessage(UmitDil.c("Boyut:") + " " + mb(boyut) + " MB\n\n" + UmitDil.c("Şimdi güncellensin mi? Kurulum sırasında açık oturumlar kapanır."))
                            .setPositiveButton(UmitDil.c("Güncelle"), (x, w) ->
                                a.startActivity(new Intent(a, UmitGuncelleme.class)
                                    .putExtra("adres", adres).putExtra("boyut", boyut).putExtra("surum", yeni)))
                            .setNegativeButton(UmitDil.c("Sonra"), (x, w) -> ertelenen = yeni)
                            .setCancelable(false) // geri tuşu veya dışarı dokunma kapatmasın
                            );
                    });
                    return;
                }
                if (elle) bildir(a, UmitDil.c("Yeni sürümde bu cihaza uygun APK yok."));
            } catch (Exception e) {
                // Kendiliğinden denetimde sessiz kalınır, sonraki açılışta yeniden denenir
                sonDenetim = 0;
                if (elle) bildir(a, UmitDil.c("Denetlenemedi:") + " " + e.getMessage());
            }
        }).start();
    }

    private static void bildir(Activity a, String mesaj) {
        a.runOnUiThread(() -> com.termux.app.umit.UmitTema.tost(a, UmitDil.c(mesaj), Toast.LENGTH_LONG).show());
    }

    private static HttpURLConnection baglan(String adres) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(adres).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        if (c.getResponseCode() != 200) throw new Exception(UmitDil.c("Sunucu hatası") + " " + c.getResponseCode());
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
            if (isFinishing() || isDestroyed()) return;
            if (i.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1) != oturumNo) return;
            int kod = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
            if (kod == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                onay = i.getParcelableExtra(Intent.EXTRA_INTENT);
                durum.setText(UmitDil.c("Yeni sürüm için baştan başlatılıyor..") + "\n" + UmitDil.c("Açılan pencerede kurulumu onaylayın."));
                eylemGoster("Kur", () -> onayAc());
                if (gorunur) onayAc();
            } else if (kod == PackageInstaller.STATUS_SUCCESS) {
                finish();
            } else {
                hata(UmitDil.c("Kurulamadı:") + " " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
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
        // Onay penceresinden dönüldü: vazgeçildiyse bu kısa sürede hata sonucu gelir
        if (onayAcildi) beklemeSaati.postDelayed(bekleGoster, 600);
        if (izinBekliyor && izinVar()) basla(); // ayarlardan izinle dönüldü
    }

    @Override
    protected void onPause() {
        super.onPause();
        gorunur = false;
        beklemeSaati.removeCallbacks(bekleGoster);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (adres == null) return;
        iptal = true;
        beklemeSaati.removeCallbacks(bekleGoster);
        beklemeSaati.removeCallbacks(bekleKaldir);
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

        // Düğmeler alt alta ve tam genişlikte: dar ekranda sıkışıp yazı bölünmez
        LinearLayout dugmeler = new LinearLayout(this);
        dugmeler.setOrientation(LinearLayout.VERTICAL);
        eylem = dugmeEkle(dugmeler, "", () -> { });
        tarayici = dugmeEkle(dugmeler, "Tarayıcıdan indir", this::tarayicidaAc);
        tarayici.setVisibility(View.GONE);
        dugmeEkle(dugmeler, "İptal", this::finish);
        LinearLayout.LayoutParams alt = new LinearLayout.LayoutParams(-1, -2);
        alt.setMargins(0, b / 2, 0, b / 2);
        kok.addView(dugmeler, alt);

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

    private Button dugmeEkle(LinearLayout ust, String ad, Runnable is) {
        Button d = UmitStil.dugme(this, ad, is);
        d.setBackground(UmitTema.dugme3b(this));
        d.setTextColor(UmitTema.dugmeYazi());
        d.setTypeface(Typeface.DEFAULT_BOLD);
        d.setSingleLine(true);
        d.setPadding(0, 0, 0, UmitStil.dp(this, 4));
        LinearLayout.LayoutParams yer = new LinearLayout.LayoutParams(-1, UmitStil.dp(this, 48));
        yer.setMargins(0, UmitStil.dp(this, 10), 0, 0);
        ust.addView(d, yer);
        return d;
    }

    /** Ağ adresi anlık çözülemezse birkaç kez daha dener. */
    private HttpURLConnection inatlaBaglan(String aralik) throws Exception {
        for (int deneme = 1; ; deneme++) {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(adres).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(30000);
                // Sıkıştırma istenirse bayt aralıkları ve boyut tutmaz
                c.setRequestProperty("Accept-Encoding", "identity");
                if (aralik != null) c.setRequestProperty("Range", aralik);
                int kod = c.getResponseCode();
                if (kod != 200 && kod != 206) throw new Exception(UmitDil.c("Sunucu hatası") + " " + kod);
                return c;
            } catch (java.net.UnknownHostException | java.net.ConnectException
                     | java.net.SocketTimeoutException e) {
                if (deneme >= 4 || iptal) throw e;
                int sira = deneme + 1;
                runOnUiThread(() -> durum.setText(UmitDil.c("Bağlantı kurulamadı, tekrar deneniyor") + " (" + sira + "/4)…"));
                Thread.sleep(2000L * deneme);
            }
        }
    }

    private TextView yazi(LinearLayout ust, String metin, int boy, int renk) {
        TextView t = new TextView(this);
        t.setText(UmitDil.c(metin));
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
        eylem.setText(UmitDil.c(ad));
        eylem.setOnClickListener(v -> is.run());
        eylem.setVisibility(View.VISIBLE);
    }

    private void basla() {
        if (calisiyor) return;
        // İzin indirmeden önce istenir: Android izin değişince uygulamayı kapatabilir
        if (!izinVar()) {
            izinBekliyor = true;
            tarayici.setVisibility(View.VISIBLE);
            durum.setText(UmitDil.c("Önce \"bilinmeyen uygulama yükleme\" iznini verin. Uygulama kapanırsa yeniden açın."));
            eylemGoster("İzin ver", this::izinIste);
            return;
        }
        izinBekliyor = false;
        // Android 10+ kapanan uygulamanın kendini açmasına yalnızca bu izinle olanak verir
        if (!ustteGosterSoruldu && !UmitYenidenAc.acabilir(this)) {
            ustteGosterSoruldu = true;
            UmitTema.goster(new AlertDialog.Builder(this)
                .setMessage("Güncellemeden sonra uygulamanın kendiliğinden açılması için \"Diğer uygulamaların üzerinde göster\" iznini verin.")
                .setPositiveButton("İzin ver", (d, w) -> {
                    izinBekliyor = true; // dönünce indirme başlar
                    try {
                        startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName())));
                    } catch (Exception e) {
                        basla();
                    }
                })
                .setNegativeButton("Sonra", (d, w) -> basla())
                .setOnCancelListener(d -> basla()));
            return;
        }
        calisiyor = true;
        iptal = false;
        onay = null;
        oturumBirak();
        eylem.setVisibility(View.GONE);
        tarayici.setVisibility(View.GONE);
        durum.setText(UmitDil.c("Bağlanıyor…"));
        ilerle(0, boyut, 0);
        new Thread(this::indirVeKur).start();
    }

    private boolean izinBekliyor, ustteGosterSoruldu;

    private boolean izinVar() {
        return Build.VERSION.SDK_INT < 26 || getPackageManager().canRequestPackageInstalls();
    }

    private void izinIste() {
        try {
            startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            hata(UmitDil.c("İzin ekranı açılamadı:") + " " + e.getMessage());
        }
    }

    /** Yarıda kalan eski kurulum oturumlarını ve geçici APK'ları siler. */
    private void eskileriTemizle(PackageInstaller kurucu) {
        try {
            for (PackageInstaller.SessionInfo s : kurucu.getMySessions())
                kurucu.abandonSession(s.getSessionId());
        } catch (Exception ignored) { }
        File[] eskiler = getCacheDir().listFiles((k, ad) -> ad.startsWith("guncelleme-"));
        if (eskiler != null)
            for (File f : eskiler) f.delete();
    }

    private void indirVeKur() {
        PackageInstaller kurucu = getPackageManager().getPackageInstaller();
        try {
            eskileriTemizle(kurucu);
            int no = kurucu.createSession(new PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL));
            oturumNo = no;
            File gecici = new File(getCacheDir(), "guncelleme-" + no + ".apk");
            try (PackageInstaller.Session oturum = kurucu.openSession(no)) {
                long inen = indir(gecici);
                if (iptal) return;
                try (InputStream in = new FileInputStream(gecici);
                     OutputStream out = oturum.openWrite("umit.apk", 0, inen)) {
                    byte[] t = new byte[65536];
                    int n;
                    while ((n = in.read(t)) != -1) out.write(t, 0, n);
                    oturum.fsync(out);
                }
                long su = inen;
                runOnUiThread(() -> {
                    ilerle(su, su, 0);
                    kalan.setText(UmitDil.c("Bitti"));
                    durum.setText(UmitDil.c("Yeni sürüm için baştan başlatılıyor.."));
                    // Kurulum bitince UmitYenidenAc uygulamayı açar
                    UmitYenidenAc.isaretle(this);
                });
                if (iptal) return;
                Intent i = new Intent(DURUM).setPackage(getPackageName());
                // 0x02000000 = FLAG_MUTABLE: sistem sonucu bu niyetin içine yazar
                oturum.commit(PendingIntent.getBroadcast(this, no, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | 0x02000000).getIntentSender());
            } finally {
                if (gecici.exists() && !gecici.delete()) gecici.deleteOnExit();
            }
        } catch (Throwable e) { // bellek hatası gibi durumlarda da çökmesin
            String neden = e instanceof java.net.UnknownHostException
                ? UmitDil.c("GitHub adresine ulaşılamadı. İnterneti, VPN'i ve veri tasarrufunu kontrol edin.")
                : UmitDil.c("Güncelleme başarısız:") + " " + e.getMessage();
            if (!iptal) runOnUiThread(() -> hata(neden));
        }
    }

    private static final int PARCA = 6;

    /** APK'yı parçalara bölüp aynı anda indirir; sunucu desteklemezse tek bağlantı kullanır. */
    private long indir(File hedef) throws Exception {
        HttpURLConnection ilk = inatlaBaglan("bytes=0-0");
        long toplam = -1;
        if (ilk.getResponseCode() == 206) {
            String aralik = ilk.getHeaderField("Content-Range"); // bytes 0-0/12345
            if (aralik != null) toplam = Long.parseLong(aralik.substring(aralik.lastIndexOf('/') + 1));
        }
        ilk.disconnect();
        boolean parcali = toplam > PARCA;
        if (!parcali) toplam = boyut;

        int adet = parcali ? PARCA : 1;
        AtomicLong inen = new AtomicLong();
        AtomicReference<Exception> sorun = new AtomicReference<>();
        Thread[] isler = new Thread[adet];
        for (int i = 0; i < adet; i++) {
            long bas = parcali ? toplam * i / adet : 0;
            long son = parcali ? toplam * (i + 1) / adet - 1 : -1;
            isler[i] = new Thread(() -> {
                try {
                    parcaIndir(hedef, bas, son, inen, sorun);
                } catch (Exception e) {
                    sorun.compareAndSet(null, e);
                }
            });
            isler[i].start();
        }

        long zaman = System.currentTimeMillis(), onceki = 0;
        double ortalama = 0;
        for (Thread is : isler) {
            while (is.isAlive()) {
                is.join(500);
                long simdi = System.currentTimeMillis();
                if (simdi - zaman < 500) continue;
                long su = inen.get();
                double anlik = Math.max(0, su - onceki) * 1000.0 / (simdi - zaman);
                ortalama = ortalama == 0 ? anlik : ortalama * 0.7 + anlik * 0.3;
                zaman = simdi;
                onceki = su;
                long t = toplam;
                double h = ortalama;
                if (!iptal) runOnUiThread(() -> {
                    durum.setText("");
                    ilerle(su, t, h);
                });
            }
        }
        if (sorun.get() != null) throw sorun.get();
        if (!iptal && toplam > 0 && inen.get() != toplam) throw new Exception(UmitDil.c("İndirme yarım kaldı"));
        return inen.get();
    }

    /** Bir parçayı indirir; bağlantı koparsa kaldığı bayttan sürdürür. son = -1: dosyanın tamamı. */
    private void parcaIndir(File hedef, long bas, long son, AtomicLong inen,
                            AtomicReference<Exception> sorun) throws Exception {
        long konum = bas;
        int hata = 0;
        while (!iptal && sorun.get() == null) {
            try {
                HttpURLConnection bag = inatlaBaglan(son < 0 ? null : "bytes=" + konum + "-" + son);
                if (son >= 0 && bag.getResponseCode() != 206) throw new Exception(UmitDil.c("Sunucu parçalı indirmeyi reddetti"));
                try (InputStream in = bag.getInputStream();
                     RandomAccessFile out = new RandomAccessFile(hedef, "rw")) {
                    out.seek(konum);
                    byte[] t = new byte[65536];
                    int n;
                    while ((n = in.read(t)) != -1) {
                        if (iptal || sorun.get() != null) return;
                        out.write(t, 0, n);
                        konum += n;
                        inen.addAndGet(n);
                    }
                } finally {
                    bag.disconnect();
                }
                if (son < 0 || konum > son) return;
                throw new IOException(UmitDil.c("Bağlantı erken kapandı"));
            } catch (IOException e) {
                if (++hata >= 5) throw e;
                if (son < 0) { // aralık desteği yok: baştan
                    inen.addAndGet(-konum);
                    konum = 0;
                }
                Thread.sleep(1000L * hata);
            }
        }
    }

    private void ilerle(long inen, long toplam, double bayt) {
        float oran = toplam > 0 ? Math.min(1f, inen / (float) toplam) : 0;
        yuzde.setText("%" + (int) (oran * 100));
        logo.oran(oran);
        cubuk.oran(oran);
        indirilen.setText(mb(inen) + " / " + mb(toplam) + " MB");
        hiz.setText(bayt > 0 ? mb((long) bayt) + " MB/" + UmitDil.c("sn") : "…");
        if (bayt > 0 && toplam > inen) {
            long sn = (long) Math.ceil((toplam - inen) / bayt);
            kalan.setText(sn < 60 ? sn + " " + UmitDil.c("sn") : sn / 60 + " " + UmitDil.c("dk") + " " + sn % 60 + " " + UmitDil.c("sn"));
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
            onayAcildi = true;
        } catch (Exception e) {
            hata(UmitDil.c("Kurulum ekranı açılamadı:") + " " + e.getMessage());
        }
    }

    private boolean onayAcildi;
    private final Handler beklemeSaati = new Handler(Looper.getMainLooper());
    private View bekleme;
    private final Runnable bekleGoster = this::beklemeEkrani;
    private final Runnable bekleKaldir = () -> {
        if (bekleme == null) return;
        android.view.ViewGroup icerik = findViewById(android.R.id.content);
        bekleme.findViewWithTag("yazi").clearAnimation();
        icerik.removeView(bekleme);
        bekleme = null;
        icerik.getChildAt(0).setVisibility(View.VISIBLE);
        getWindow().setLayout(Math.min(UmitStil.dp(this, 360),
            getResources().getDisplayMetrics().widthPixels * 92 / 100), -2);
    };

    /** "Yükle"den sonra düğmeler gizlenir, 3 boyutlu kartta bekleme yazısı gösterilir. */
    private void beklemeEkrani() {
        if (bekleme != null || isFinishing()) return;
        android.view.ViewGroup icerik = findViewById(android.R.id.content);
        icerik.getChildAt(0).setVisibility(View.GONE);

        GradientDrawable yan = new GradientDrawable();
        yan.setColor(UmitTema.karistir(UmitTema.vurgu(), 0xFF000000, 0.55f));
        yan.setCornerRadius(UmitStil.dp(this, 26));
        GradientDrawable yuz = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{
            UmitTema.karistir(UmitTema.zemin(), UmitTema.vurgu(), 0.30f), UmitTema.zemin()});
        yuz.setCornerRadius(UmitStil.dp(this, 26));
        yuz.setStroke(UmitStil.dp(this, 2), UmitTema.saydam(UmitTema.vurgu(), 0xB0));
        android.graphics.drawable.LayerDrawable kabarik = new android.graphics.drawable.LayerDrawable(
            new android.graphics.drawable.Drawable[]{yan, yuz});
        kabarik.setLayerInset(1, 0, 0, 0, UmitStil.dp(this, 8));

        LinearLayout kart = new LinearLayout(this);
        kart.setOrientation(LinearLayout.VERTICAL);
        kart.setGravity(Gravity.CENTER_HORIZONTAL);
        kart.setBackground(kabarik);
        int ic = UmitStil.dp(this, 22);
        kart.setPadding(ic, ic, ic, ic + UmitStil.dp(this, 8));

        android.widget.ImageView simge = new android.widget.ImageView(this);
        simge.setTag("yazi"); // nabız gibi atan logo; yazı sabit kalır ve kesilmez
        try { // seçili uygulama logosu
            simge.setImageDrawable(getPackageManager().getActivityIcon(
                getPackageManager().getLaunchIntentForPackage(getPackageName()).getComponent()));
        } catch (Exception e) {
            simge.setImageResource(com.termux.R.mipmap.ic_launcher);
        }
        kart.addView(simge, new LinearLayout.LayoutParams(UmitStil.dp(this, 104), UmitStil.dp(this, 104)));

        TextView baslik = yazi(kart, "Uygulama yeniden başlatılıyor", 20, UmitTema.yazi());
        baslik.setPadding(0, UmitStil.dp(this, 22), 0, 0);
        baslik.setShadowLayer(4, 0, 4, 0xB0000000);
        TextView alt = yazi(kart, "Bekleyin…", 17, UmitTema.vurgu());
        alt.setPadding(0, UmitStil.dp(this, 8), 0, UmitStil.dp(this, 18));
        android.widget.ProgressBar cizgi = new android.widget.ProgressBar(this, null,
            android.R.attr.progressBarStyleHorizontal);
        cizgi.setIndeterminate(true);
        cizgi.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(UmitTema.vurgu()));
        kart.addView(cizgi, new LinearLayout.LayoutParams(-1, -2));

        // Kısa ekranda (yatay, TV) kaydırılabilir; hiçbir şey kesilmez
        ScrollView alan = new ScrollView(this);
        int dis = UmitStil.dp(this, 14);
        alan.setPadding(dis, dis, dis, dis);
        alan.addView(kart);
        icerik.addView(alan, new android.view.ViewGroup.LayoutParams(-1, -2));
        bekleme = alan;

        android.view.animation.ScaleAnimation nabiz = new android.view.animation.ScaleAnimation(
            0.85f, 1.1f, 0.85f, 1.1f, android.view.animation.Animation.RELATIVE_TO_SELF, 0.5f,
            android.view.animation.Animation.RELATIVE_TO_SELF, 0.5f);
        nabiz.setDuration(800);
        nabiz.setRepeatCount(android.view.animation.Animation.INFINITE);
        nabiz.setRepeatMode(android.view.animation.Animation.REVERSE);
        simge.startAnimation(nabiz);
        // Sistem hiç sonuç bildirmezse ekran burada kilitli kalmasın
        beklemeSaati.postDelayed(bekleKaldir, 60000);
    }

    private void hata(String mesaj) {
        calisiyor = false;
        onayAcildi = false;
        beklemeSaati.removeCallbacks(bekleGoster);
        beklemeSaati.removeCallbacks(bekleKaldir);
        bekleKaldir.run();
        durum.setText(mesaj + "\n" + UmitDil.c("Olmazsa tarayıcıdan indirip elle kurun."));
        eylemGoster("Tekrar dene", this::basla);
        tarayici.setVisibility(View.VISIBLE);
    }

    private void tarayicidaAc() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(adres)));
            finish();
        } catch (Exception e) {
            com.termux.app.umit.UmitTema.tost(this, UmitDil.c("Tarayıcı açılamadı"), Toast.LENGTH_LONG).show();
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
