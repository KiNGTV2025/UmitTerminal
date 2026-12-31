package com.termux.app.umit;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.termux.shared.termux.TermuxConstants;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Properties;

/** Seçili terminal temasından arayüz renklerini üretir. Tema seçilmemişse Ümit yeşili. */
public final class UmitTema {

    private UmitTema() {}

    private static Properties oku() {
        Properties p = new Properties();
        File f = TermuxConstants.TERMUX_COLOR_PROPERTIES_FILE;
        if (f.isFile()) {
            try (InputStream in = new FileInputStream(f)) {
                p.load(in);
            } catch (Exception ignored) { }
        }
        return p;
    }

    private static int renk(String ad, int yoksa) {
        try {
            String d = oku().getProperty(ad);
            return d == null ? yoksa : Color.parseColor(d.trim());
        } catch (IllegalArgumentException e) {
            return yoksa;
        }
    }

    public static boolean secili() {
        return oku().containsKey("background") || oku().containsKey("foreground") || oku().containsKey("cursor");
    }

    public static int zemin() { return renk("background", 0xFF030805); }

    public static int yazi() { return renk("foreground", 0xFFEDE6D3); }

    public static int vurgu() { return renk("cursor", 0xFF8CFFA6); }

    public static int soluk() { return karistir(zemin(), yazi(), 0.6f); }

    /** a'dan b'ye oran kadar yaklaşan opak renk. */
    static int karistir(int a, int b, float oran) {
        return Color.rgb(
            Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * oran),
            Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * oran),
            Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * oran));
    }

    static int saydam(int renk, int alfa) {
        return (renk & 0x00FFFFFF) | (alfa << 24);
    }

    private static GradientDrawable sekil(Context c, int dolgu, int cizgi, int kose) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(dolgu);
        g.setCornerRadius(UmitStil.dp(c, kose));
        g.setStroke(UmitStil.dp(c, 1), cizgi);
        return g;
    }

    private static Drawable dalga(Context c, Drawable ic) {
        return new RippleDrawable(ColorStateList.valueOf(saydam(vurgu(), 0x66)), ic, null);
    }

    public static Drawable dugme(Context c) {
        return dalga(c, sekil(c, saydam(vurgu(), 0x22), saydam(vurgu(), 0x99), 18));
    }

    static Drawable kart(Context c) {
        return dalga(c, sekil(c, karistir(zemin(), vurgu(), 0.09f), saydam(vurgu(), 0x40), 16));
    }

    /** Kabarık kart: altta yan yüz, üstte parlak kenar; basılınca içeri iner. */
    static Drawable kart3b(Context c) {
        android.graphics.drawable.StateListDrawable d = new android.graphics.drawable.StateListDrawable();
        d.addState(new int[]{android.R.attr.state_pressed}, kabartma(c, true));
        d.addState(new int[]{android.R.attr.state_focused}, kabartma(c, true)); // TV kumandası
        d.addState(new int[]{}, kabartma(c, false));
        return d;
    }

    private static Drawable kabartma(Context c, boolean basili) {
        GradientDrawable yan = sekil(c, karistir(zemin(), 0xFF000000, 0.55f), saydam(0xFF000000, 0x66), 20);
        GradientDrawable kenar = sekil(c, karistir(zemin(), vurgu(), 0.45f), 0, 19);
        GradientDrawable yuz = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{karistir(zemin(), vurgu(), basili ? 0.30f : 0.20f), karistir(zemin(), vurgu(), 0.06f)});
        yuz.setCornerRadius(UmitStil.dp(c, 18));
        LayerDrawable l = new LayerDrawable(new Drawable[]{yan, kenar, yuz});
        int in = UmitStil.dp(c, basili ? 4 : 0), alt = UmitStil.dp(c, 6) - in, p = UmitStil.dp(c, 1);
        l.setLayerInset(1, p, p + in, p, alt);
        l.setLayerInset(2, p, p * 3 + in, p, alt);
        return l;
    }

    /** Krom panel: koyu taban, parlak üst kenar, geçişli yüz. */
    public static Drawable ustCubuk(Context c) {
        GradientDrawable taban = sekil(c, karistir(zemin(), 0xFF000000, 0.65f), saydam(0xFF000000, 0x80), 31);
        GradientDrawable kenar = sekil(c, karistir(vurgu(), 0xFFFFFFFF, 0.45f), 0, 30);
        GradientDrawable yuz = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{karistir(zemin(), vurgu(), 0.34f), karistir(zemin(), vurgu(), 0.07f)});
        yuz.setCornerRadius(UmitStil.dp(c, 29));
        LayerDrawable l = new LayerDrawable(new Drawable[]{taban, kenar, yuz});
        int y = UmitStil.dp(c, 4), ust = UmitStil.dp(c, 3), alt = UmitStil.dp(c, 9), ic = UmitStil.dp(c, 1);
        l.setLayerInset(0, y, ust + ic * 4, y, UmitStil.dp(c, 3));
        l.setLayerInset(1, y, ust, y, alt);
        l.setLayerInset(2, y + ic, ust + ic * 2, y + ic, alt);
        return l;
    }

    /** Üst çubuk düğmesi: açık renkli kabarık yüz; basılınca ya da kumandayla seçilince iner. */
    public static Drawable dugme3b(Context c) {
        android.graphics.drawable.StateListDrawable d = new android.graphics.drawable.StateListDrawable();
        d.addState(new int[]{android.R.attr.state_pressed}, dugmeKatman(c, true));
        d.addState(new int[]{android.R.attr.state_focused}, dugmeKatman(c, true));
        d.addState(new int[]{}, dugmeKatman(c, false));
        return d;
    }

    private static Drawable dugmeKatman(Context c, boolean basili) {
        GradientDrawable yan = sekil(c, karistir(vurgu(), 0xFF000000, 0.55f), saydam(0xFF000000, 0x66), 19);
        GradientDrawable yuz = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{karistir(vurgu(), 0xFFFFFFFF, 0.80f), karistir(vurgu(), 0xFFFFFFFF, basili ? 0.05f : 0.25f)});
        yuz.setCornerRadius(UmitStil.dp(c, 19));
        LayerDrawable l = new LayerDrawable(new Drawable[]{yan, yuz});
        int in = UmitStil.dp(c, basili ? 3 : 0);
        l.setLayerInset(0, 0, in, 0, 0);
        l.setLayerInset(1, 0, in, 0, UmitStil.dp(c, 4) - in);
        return l;
    }

    /** Açık düğme yüzü üzerinde okunan koyu yazı rengi. */
    public static int dugmeYazi() { return karistir(vurgu(), 0xFF000000, 0.80f); }

    public static Drawable altCubuk(Context c) {
        // Koyu panel, üstte parlak çizgi
        GradientDrawable cizgi = new GradientDrawable();
        cizgi.setColor(vurgu());
        GradientDrawable panel = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{karistir(zemin(), vurgu(), 0.22f), karistir(zemin(), vurgu(), 0.05f)});
        LayerDrawable l = new LayerDrawable(new Drawable[]{cizgi, panel});
        l.setLayerInset(1, 0, UmitStil.dp(c, 2), 0, 0);
        return l;
    }

    static Drawable sayfa(Context c) {
        GradientDrawable g = sekil(c, karistir(zemin(), vurgu(), 0.04f), saydam(vurgu(), 0x40), 0);
        float r = UmitStil.dp(c, 24);
        g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        return g;
    }

    /** Açılış yazısının kullandığı palet numaraları ve varsayılan yeşil tonları. */
    private static final int[][] BANNER = {
        {22, 0xFF0C3813}, {28, 0xFF12541D}, {29, 0xFF197027}, {34, 0xFF1F8C31},
        {40, 0xFF3AD85B}, {41, 0xFF49F372}, {35, 0xFF969182}
    };

    /**
     * Açılış yazısı sabit renk yerine palet numarası kullanır; tema değişince
     * ekrandaki yazı da hemen yeni renge döner.
     */
    public static void bannerRenkleri(int[] palet) {
        boolean tema = secili();
        int zemin = zemin(), vurgu = vurgu(), soluk = soluk();
        for (int[] b : BANNER) {
            int renk = b[1];
            if (tema) renk = b[0] == 35 ? soluk
                : karistir(zemin, vurgu, Math.min(1f, Math.max(0.2f, Color.green(b[1]) / 243f)));
            palet[b[0]] = renk;
        }
    }

    /** Tema arka planı ve üstünde vurgu rengine boyanmış Ümit logosu. */
    public static Drawable logoluZemin(Context c, int zeminRengi) {
        Drawable logo = c.getDrawable(com.termux.R.drawable.umit_arkaplan).mutate();
        int v = vurgu();
        // Logonun parlaklığı korunur, rengi vurgu olur; saydamlığı değişmez
        float r = Color.red(v) / 255f * 1.4f, g = Color.green(v) / 255f * 1.4f, b = Color.blue(v) / 255f * 1.4f;
        logo.setColorFilter(new android.graphics.ColorMatrixColorFilter(new float[]{
            0.299f * r, 0.587f * r, 0.114f * r, 0, 0,
            0.299f * g, 0.587f * g, 0.114f * g, 0, 0,
            0.299f * b, 0.587f * b, 0.114f * b, 0, 0,
            0, 0, 0, 0.4f, 0}));
        return new LayerDrawable(new Drawable[]{new ColorDrawable(zeminRengi), logo});
    }

    /** Ana ekranda terminalin çevresinde görünen zemin. */
    public static void cerceve(View kok) {
        if (!secili()) {
            kok.setBackgroundResource(com.termux.R.drawable.umit_zemin_cam);
            return;
        }
        kok.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{karistir(zemin(), vurgu(), 0.12f), zemin(), karistir(zemin(), vurgu(), 0.06f)}));
    }

    /** Ayarlar ekranını ve alt sayfalarını seçili temaya boyar. */
    public static void ayarlar(androidx.appcompat.app.AppCompatActivity a) {
        ekran(a);
        androidx.appcompat.widget.Toolbar cubuk = a.findViewById(com.termux.shared.R.id.toolbar);
        if (cubuk != null) {
            int renk = karistir(zemin(), vurgu(), 0.10f);
            cubuk.setBackgroundColor(renk);
            if (cubuk.getParent() instanceof View) ((View) cubuk.getParent()).setBackgroundColor(renk);
            cubuk.setTitleTextColor(vurgu());
            Drawable geri = cubuk.getNavigationIcon();
            if (geri != null) {
                geri = geri.mutate();
                geri.setTint(vurgu());
                cubuk.setNavigationIcon(geri);
            }
        }
        a.getSupportFragmentManager().registerFragmentLifecycleCallbacks(
            new androidx.fragment.app.FragmentManager.FragmentLifecycleCallbacks() {
                @Override
                public void onFragmentStarted(androidx.fragment.app.FragmentManager m, androidx.fragment.app.Fragment f) {
                    if (f instanceof androidx.fragment.app.DialogFragment) {
                        android.app.Dialog d = ((androidx.fragment.app.DialogFragment) f).getDialog();
                        if (d != null) boya(d);
                    }
                }

                @Override
                public void onFragmentViewCreated(androidx.fragment.app.FragmentManager m,
                        androidx.fragment.app.Fragment f, View v, android.os.Bundle b) {
                    if (!(f instanceof androidx.preference.PreferenceFragmentCompat)) return;
                    v.setBackgroundColor(zemin());
                    ((androidx.preference.PreferenceFragmentCompat) f).getListView().addOnChildAttachStateChangeListener(
                        new androidx.recyclerview.widget.RecyclerView.OnChildAttachStateChangeListener() {
                            @Override public void onChildViewAttachedToWindow(View satir) {
                                ayarSatiri(satir, satir.isClickable());
                            }
                            @Override public void onChildViewDetachedFromWindow(View satir) { }
                        });
                }
            }, true);
    }

    /** baslikDegil: tıklanamayan satır bölüm başlığıdır, vurgu rengi alır. */
    private static void ayarSatiri(View v, boolean baslikDegil) {
        if (v instanceof CompoundButton) {
            ((CompoundButton) v).setButtonTintList(ColorStateList.valueOf(vurgu()));
            if (v instanceof androidx.appcompat.widget.SwitchCompat) {
                androidx.appcompat.widget.SwitchCompat s = (androidx.appcompat.widget.SwitchCompat) v;
                int[][] durum = {{android.R.attr.state_checked}, {}};
                s.setThumbTintList(new ColorStateList(durum, new int[]{vurgu(), soluk()}));
                s.setTrackTintList(new ColorStateList(durum, new int[]{saydam(vurgu(), 0x80), saydam(soluk(), 0x80)}));
            }
        } else if (v instanceof TextView) {
            ((TextView) v).setTextColor(v.getId() == android.R.id.summary ? soluk() : baslikDegil ? yazi() : vurgu());
        } else if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) ayarSatiri(g.getChildAt(i), baslikDegil);
        }
    }

    /** Durum ve gezinme çubuğu. */
    public static void cubuklar(Window w) {
        int z = zemin();
        w.setStatusBarColor(z);
        w.setNavigationBarColor(z);
        boolean acik = Color.red(z) * 299 + Color.green(z) * 587 + Color.blue(z) * 114 > 140000;
        int bayrak = w.getDecorView().getSystemUiVisibility();
        int ikon = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        w.getDecorView().setSystemUiVisibility(acik ? bayrak | ikon : bayrak & ~ikon);
    }

    static void ekran(Activity a) {
        cubuklar(a.getWindow());
        a.getWindow().setBackgroundDrawable(new ColorDrawable(zemin()));
    }

    /** İçindeki bütün yazı, düğme ve girişleri temaya boyar. Renkli span'ler korunur. */
    public static void boya(View v) {
        if (v instanceof TextView) ayrinti((TextView) v);
        if (v instanceof android.widget.ProgressBar) {
            ((android.widget.ProgressBar) v).setIndeterminateTintList(ColorStateList.valueOf(vurgu()));
            ((android.widget.ProgressBar) v).setProgressTintList(ColorStateList.valueOf(vurgu()));
        }
        if (v instanceof CompoundButton) {
            ((CompoundButton) v).setTextColor(yazi());
            ((CompoundButton) v).setButtonTintList(ColorStateList.valueOf(vurgu()));
            cevir((TextView) v);
        } else if (v instanceof EditText) {
            EditText e = (EditText) v;
            e.setTextColor(yazi());
            e.setHintTextColor(soluk());
            if (e.getHint() != null) e.setHint(UmitDil.c(e.getHint().toString()));
            e.setBackgroundTintList(ColorStateList.valueOf(vurgu()));
        } else if (v instanceof Button) {
            ((Button) v).setTextColor(vurgu());
            cevir((TextView) v);
        } else if (v instanceof TextView) {
            ((TextView) v).setTextColor(yazi());
            cevir((TextView) v);
        } else if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) boya(g.getChildAt(i));
        }
    }

    private static void cevir(TextView t) {
        String eski = t.getText().toString(), yeni = UmitDil.c(eski);
        if (!yeni.equals(eski)) t.setText(yeni);
    }

    /** Pencereyi açar ve temaya boyar. */
    public static AlertDialog goster(AlertDialog.Builder kurucu) {
        AlertDialog d = kurucu.show();
        boya(d);
        return d;
    }

    /** Android'in gri bildirimi yerine tema renginde bildirim. Gösterilmeden döner. */
    @SuppressWarnings("deprecation") // özel görünümlü bildirim targetSdk 28'de desteklenir
    public static android.widget.Toast tost(Context c, CharSequence metin, int sure) {
        TextView t = new TextView(c);
        t.setText(metin);
        t.setTextSize(14);
        t.setTextColor(yazi());
        t.setGravity(android.view.Gravity.CENTER);
        t.setBackground(sekil(c, karistir(zemin(), vurgu(), 0.14f), saydam(vurgu(), 0x99), 24));
        int yatay = UmitStil.dp(c, 20), dikey = UmitStil.dp(c, 12);
        t.setPadding(yatay, dikey, yatay, dikey);
        android.widget.Toast tost = new android.widget.Toast(c.getApplicationContext());
        tost.setDuration(sure);
        tost.setView(t);
        return tost;
    }

    public static android.app.AlertDialog goster(android.app.AlertDialog.Builder kurucu) {
        android.app.AlertDialog d = kurucu.show();
        boya((android.app.Dialog) d);
        return d;
    }

    /** Her tür pencere: zemin, başlık, yazılar, düğmeler, simge ve liste. */
    public static void boya(android.app.Dialog d) {
        Window w = d.getWindow();
        if (w == null) return;
        Context c = d.getContext();
        w.setBackgroundDrawable(new InsetDrawable(
            sekil(c, karistir(zemin(), vurgu(), 0.07f), saydam(vurgu(), 0x55), 28), UmitStil.dp(c, 16)));
        boya(w.getDecorView());
        TextView baslik = d.findViewById(androidx.appcompat.R.id.alertTitle);
        if (baslik == null) // Android'in kendi AlertDialog'u
            baslik = d.findViewById(c.getResources().getIdentifier("alertTitle", "id", "android"));
        if (baslik != null) baslik.setTextColor(vurgu());
        View simge = d.findViewById(android.R.id.icon);
        if (simge instanceof android.widget.ImageView) ((android.widget.ImageView) simge).setColorFilter(vurgu());
        ListView liste = null;
        if (d instanceof AlertDialog) liste = ((AlertDialog) d).getListView();
        else if (d instanceof android.app.AlertDialog) liste = ((android.app.AlertDialog) d).getListView();
        if (liste != null) {
            liste.setSelector(new ColorDrawable(saydam(vurgu(), 0x22)));
            // Liste satırları sonradan oluşturulur ve geri dönüştürülür
            liste.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
                @Override public void onChildViewAdded(View ust, View alt) { boya(alt); }
                @Override public void onChildViewRemoved(View ust, View alt) { }
            });
        }
    }

    /** Düğme dalgası, imleç ve seçim rengi de Android temasındaki sabit renkte kalmasın. */
    private static void ayrinti(TextView t) {
        if (t instanceof Button && t.getBackground() instanceof RippleDrawable)
            ((RippleDrawable) t.getBackground().mutate()).setColor(ColorStateList.valueOf(saydam(vurgu(), 0x44)));
        if (t instanceof android.widget.CheckedTextView)
            ((android.widget.CheckedTextView) t).setCheckMarkTintList(ColorStateList.valueOf(vurgu()));
        if (t instanceof EditText) {
            t.setHighlightColor(saydam(vurgu(), 0x55));
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                Drawable[] parcalar = {t.getTextCursorDrawable(), t.getTextSelectHandle(),
                    t.getTextSelectHandleLeft(), t.getTextSelectHandleRight()};
                for (Drawable p : parcalar)
                    if (p != null) p.mutate().setTint(vurgu());
            }
        }
    }

    /** Hakkında ekranı: tema renkleri ve altta 3 boyutlu Telegram düğmesi. */
    public static void hakkinda(androidx.appcompat.app.AppCompatActivity a) {
        if (a.getSupportActionBar() == null
            || !UmitDil.c("Hakkında").contentEquals(String.valueOf(a.getSupportActionBar().getTitle()))) return;
        ViewGroup icerik = a.findViewById(android.R.id.content);
        ViewGroup kok = (ViewGroup) icerik.getChildAt(0);
        if (kok == null || kok.findViewWithTag("umitmod") != null) return;
        ekran(a);
        kok.setBackgroundColor(zemin());
        androidx.appcompat.widget.Toolbar cubuk = a.findViewById(com.termux.shared.R.id.toolbar);
        if (cubuk != null) {
            int renk = karistir(zemin(), vurgu(), 0.10f);
            cubuk.setBackgroundColor(renk);
            if (cubuk.getParent() instanceof View) ((View) cubuk.getParent()).setBackgroundColor(renk);
            cubuk.setTitleTextColor(vurgu());
            if (cubuk.getOverflowIcon() != null) cubuk.getOverflowIcon().mutate().setTint(vurgu());
        }
        androidx.recyclerview.widget.RecyclerView liste = a.findViewById(com.termux.shared.R.id.recycler_view);
        if (liste == null) return;
        liste.addOnChildAttachStateChangeListener(
            new androidx.recyclerview.widget.RecyclerView.OnChildAttachStateChangeListener() {
                @Override public void onChildViewAttachedToWindow(View v) { raporBoya(v); }
                @Override public void onChildViewDetachedFromWindow(View v) { }
            });
        for (int i = 0; i < liste.getChildCount(); i++) raporBoya(liste.getChildAt(i));
        liste.setLayoutParams(new android.widget.LinearLayout.LayoutParams(-1, 0, 1));

        int mavi = 0xFF229ED9;
        GradientDrawable yan = sekil(a, 0xFF0E5A82, 0, 22);
        GradientDrawable yuz = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xFF4FC3F7, mavi, 0xFF1C85BA});
        yuz.setCornerRadius(UmitStil.dp(a, 22));
        yuz.setStroke(UmitStil.dp(a, 1), 0x80FFFFFF);
        LayerDrawable kabarik = new LayerDrawable(new Drawable[]{yan, yuz});
        kabarik.setLayerInset(1, 0, 0, 0, UmitStil.dp(a, 6));

        android.widget.LinearLayout dugme = new android.widget.LinearLayout(a);
        dugme.setTag("umitmod");
        dugme.setGravity(android.view.Gravity.CENTER);
        dugme.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), kabarik, null));
        dugme.setPadding(0, 0, 0, UmitStil.dp(a, 6));
        dugme.setElevation(UmitStil.dp(a, 8));
        android.widget.ImageView simge = new android.widget.ImageView(a);
        simge.setImageResource(com.termux.shared.R.drawable.ic_telegram_umit);
        dugme.addView(simge, UmitStil.dp(a, 34), UmitStil.dp(a, 34));
        TextView ad = new TextView(a);
        ad.setText("Ümitmod");
        ad.setTextSize(20);
        ad.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        ad.setTextColor(Color.WHITE);
        ad.setShadowLayer(3, 0, 3, 0x80000000);
        ad.setPadding(UmitStil.dp(a, 12), 0, 0, 0);
        dugme.addView(ad);
        dugme.setOnClickListener(v -> {
            try {
                a.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://t.me/umitmod")));
            } catch (android.content.ActivityNotFoundException e) {
                tost(a, "https://t.me/umitmod", android.widget.Toast.LENGTH_LONG).show();
            }
        });
        android.widget.LinearLayout.LayoutParams lp =
            new android.widget.LinearLayout.LayoutParams(-1, UmitStil.dp(a, 62));
        lp.setMargins(UmitStil.dp(a, 24), UmitStil.dp(a, 8), UmitStil.dp(a, 24), UmitStil.dp(a, 16));
        kok.addView(dugme, lp);
    }

    private static void raporBoya(View v) {
        if (v instanceof TextView) {
            ((TextView) v).setTextColor(yazi());
            ((TextView) v).setLinkTextColor(vurgu());
        } else if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) raporBoya(g.getChildAt(i));
        }
    }

    /** Hata, başarı ve uyarı renklerini temadan bağımsız, canlı tutar. */
    public static void belirginRenkler(int[] palet) {
        int z = palet[com.termux.terminal.TextStyle.COLOR_INDEX_BACKGROUND];
        boolean acik = Color.red(z) * 299 + Color.green(z) * 587 + Color.blue(z) * 114 > 140000;
        int kirmizi = acik ? 0xFFC40000 : 0xFFFF5252;
        int yesil = acik ? 0xFF00701A : 0xFF4DFF7C;
        int sari = acik ? 0xFF8A5A00 : 0xFFFFD740;
        palet[1] = palet[9] = kirmizi;
        palet[2] = palet[10] = yesil;
        palet[3] = palet[11] = sari;
    }
}
