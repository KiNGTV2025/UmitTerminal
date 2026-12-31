package com.termux.app.umit;

import android.app.Activity;
import android.content.Context;

import android.content.res.Configuration;

import androidx.appcompat.app.AlertDialog;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Arayüz dili. Anahtar Türkçe metindir; çevirisi olmayan metin Türkçe kalır. */
public final class UmitDil {

    private UmitDil() {}

    private static final String[] KODLAR = {"tr", "en", "zh", "hi", "es", "ar", "fr", "bn", "pt", "ru", "de"};
    private static final String[] ADLAR = {"Türkçe", "English", "中文", "हिन्दी", "Español", "العربية",
        "Français", "বাংলা", "Português", "Русский", "Deutsch"};
    private static int secili;

    /** Türkçe metin -> diğer diller; assets/umit_diller.txt (tr|en|zh|hi|es|ar|fr|bn|pt|ru|de). */
    private static final Map<String, String[]> TABLO = new HashMap<>();

    public static void yukle(Context c) {
        String kod = c.getSharedPreferences("umit_dil", Context.MODE_PRIVATE).getString("kod", "tr");
        for (int i = 0; i < KODLAR.length; i++)
            if (KODLAR[i].equals(kod)) secili = i;
        if (!TABLO.isEmpty()) return;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                c.getAssets().open("umit_diller.txt"), StandardCharsets.UTF_8))) {
            String satir;
            while ((satir = r.readLine()) != null) {
                String[] p = satir.replace("\\n", "\n").split("\\|");
                if (p.length == KODLAR.length) TABLO.put(p[0], p);
            }
        } catch (IOException ignored) { }
    }

    /** Android kaynaklarının (menü, ayarlar, bildirim) de seçili dilde gelmesi için. */
    public static Context sar(Context c) {
        yukle(c);
        Configuration ayar = new Configuration(c.getResources().getConfiguration());
        ayar.setLocale(new Locale(KODLAR[secili]));
        ayar.setLayoutDirection(Locale.ENGLISH); // terminal ve çekmece Arapçada da soldan sağa kalır
        return c.createConfigurationContext(ayar);
    }

    public static String c(String tr) {
        String[] p = secili > 0 ? TABLO.get(tr) : null;
        return p != null ? p[secili] : tr;
    }

    static String kod() { return KODLAR[secili]; }

    public static boolean turkce() { return secili == 0; }

    static void sec(Activity a) {
        UmitTema.goster(new AlertDialog.Builder(a)
            .setTitle("Dil / Language")
            .setSingleChoiceItems(ADLAR, secili, (d, i) -> {
                a.getSharedPreferences("umit_dil", Context.MODE_PRIVATE).edit().putString("kod", KODLAR[i]).apply();
                secili = i;
                d.dismiss();
                UmitMotd.yaz(a); // açılış yazısı ve betikler de yeni dilde
                // Ekrandaki açılış yazısı eski dilde kalır; kullanıcı bilgilendirilir
                com.termux.app.umit.UmitTema.tost(a.getApplicationContext(),
                    c("Açılış yazısını yeni dilde görmek için yeni bir oturum açın. Ekrandaki eski yazı kendiliğinden değişmez."),
                    android.widget.Toast.LENGTH_LONG).show();
                a.recreate();
            }));
    }
}
