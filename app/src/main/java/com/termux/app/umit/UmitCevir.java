package com.termux.app.umit;

import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.termux.app.TermuxActivity;
import com.termux.terminal.TerminalSession;

import org.json.JSONArray;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/** Ekranda görünen yazıyı, kullanıcı onaylarsa, Google Çeviri ile uygulama diline çevirir. */
final class UmitCevir {

    private UmitCevir() {}

    private static final int SINIR = 3000;

    static void sor(TermuxActivity a) {
        TerminalSession oturum = a.getCurrentSession();
        if (oturum == null || oturum.getEmulator() == null) return;
        int ust = a.getTerminalView().getTopRow();
        int son = ust + oturum.getEmulator().mRows - 1;
        String metin = oturum.getEmulator().getScreen()
            .getSelectedText(0, ust, oturum.getEmulator().mColumns, son).trim();
        if (metin.isEmpty()) {
            UmitTema.tost(a, UmitDil.c("Çevrilecek yazı yok"), Toast.LENGTH_SHORT).show();
            return;
        }
        // Uzunsa en alttaki (en yeni) kısım gönderilir
        String parca = metin.length() > SINIR ? metin.substring(metin.length() - SINIR) : metin;
        UmitTema.goster(new AlertDialog.Builder(a)
            .setTitle("Çevir")
            .setMessage("Ekrandaki yazı çeviri için Google'a gönderilecek. Ekranda şifre veya token varsa vazgeçin.")
            .setPositiveButton("Çevir", (d, w) -> gonder(a, parca))
            .setNegativeButton("Vazgeç", null));
    }

    private static void gonder(TermuxActivity a, String metin) {
        UmitTema.tost(a, UmitDil.c("Çevriliyor…"), Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String sonuc;
            try {
                sonuc = cevir(metin);
            } catch (Exception e) {
                sonuc = UmitDil.c("Çevrilemedi:") + " " + e.getMessage();
            }
            String yazi = sonuc;
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                TextView t = new TextView(a);
                t.setTextSize(15);
                t.setTextIsSelectable(true);
                int b = UmitStil.dp(a, 20);
                t.setPadding(b, b / 2, b, b / 2);
                ScrollView k = new ScrollView(a);
                k.addView(t);
                UmitTema.goster(new AlertDialog.Builder(a)
                    .setTitle(UmitDil.c("Çeviri")).setView(k).setNegativeButton("Kapat", null));
                t.setTextColor(UmitTema.yazi());
                t.setText(yazi); // pencere boyandıktan sonra: metin arayüz sözlüğünden geçmesin
            });
        }).start();
    }

    private static String cevir(String metin) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(
            "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=" + (UmitDil.kod().equals("zh") ? "zh-CN" : UmitDil.kod()) + "&dt=t").openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(20000);
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        c.getOutputStream().write(("q=" + URLEncoder.encode(metin, "UTF-8")).getBytes("UTF-8"));
        if (c.getResponseCode() != 200) throw new Exception("Sunucu hatası " + c.getResponseCode());
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] t = new byte[8192];
            int n;
            while ((n = in.read(t)) != -1) out.write(t, 0, n);
            JSONArray parcalar = new JSONArray(out.toString("UTF-8")).getJSONArray(0);
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < parcalar.length(); i++) s.append(parcalar.getJSONArray(i).getString(0));
            return s.toString();
        }
    }
}
