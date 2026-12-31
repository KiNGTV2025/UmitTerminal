package com.termux.app.umit;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputType;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.termux.app.TermuxActivity;
import com.termux.terminal.TerminalSession;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Kullanıcının kendi komutları: tek dokunuşla çalıştırma, basılı tutunca düzenleme. */
final class UmitFavoriler {

    private UmitFavoriler() {}

    private static SharedPreferences depo(Context c) {
        return c.getSharedPreferences("umit_favoriler", Context.MODE_PRIVATE);
    }

    private static JSONArray oku(Context c) {
        try {
            String ham = depo(c).getString("liste", null);
            if (ham != null) return new JSONArray(ham);
        } catch (JSONException ignored) {}
        JSONArray a = new JSONArray();
        ekleDiziye(a, "Güncelle", "pkg update && pkg upgrade -y", true);
        ekleDiziye(a, "İndirilenler", "cd /sdcard/Download && ls", true);
        ekleDiziye(a, "Web sunucusu", "python -m http.server 8080", true);
        return a;
    }

    private static void ekleDiziye(JSONArray a, String ad, String komut, boolean enter) {
        try {
            a.put(new JSONObject().put("ad", ad).put("komut", komut).put("enter", enter));
        } catch (JSONException ignored) {}
    }

    private static void yaz(Context c, JSONArray a) {
        depo(c).edit().putString("liste", a.toString()).apply();
    }

    static void ekle(Context c, String ad, String komut) {
        JSONArray a = oku(c);
        ekleDiziye(a, ad, komut, false);
        yaz(c, a);
        com.termux.app.umit.UmitTema.tost(c, UmitDil.c("Favorilere eklendi"), Toast.LENGTH_SHORT).show();
    }

    static void goster(TermuxActivity activity) {
        JSONArray a = oku(activity);
        String[] adlar = new String[a.length()];
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            adlar[i] = UmitDil.c(o.optString("ad")) + "\n" + o.optString("komut");
        }
        AlertDialog pencere = new AlertDialog.Builder(activity)
            .setTitle("Favoriler (düzenlemek için basılı tutun)")
            .setItems(adlar, (d, i) -> {
                JSONObject o = a.optJSONObject(i);
                TerminalSession s = activity.getCurrentSession();
                if (s != null) s.write(o.optString("komut") + (o.optBoolean("enter") ? "\r" : ""));
            })
            .setPositiveButton("Yeni", (d, w) -> duzenle(activity, -1))
            .setNegativeButton("Kapat", null)
            .create();
        pencere.show();
        UmitTema.boya(pencere);
        pencere.getListView().setOnItemLongClickListener((p, v, i, id) -> {
            pencere.dismiss();
            duzenle(activity, i);
            return true;
        });
    }

    private static void duzenle(TermuxActivity activity, int sira) {
        JSONArray a = oku(activity);
        JSONObject o = sira < 0 ? new JSONObject() : a.optJSONObject(sira);
        EditText ad = new EditText(activity);
        ad.setHint("Ad");
        ad.setSingleLine();
        ad.setText(o.optString("ad"));
        EditText komut = new EditText(activity);
        komut.setHint("Komut");
        komut.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        komut.setText(o.optString("komut"));
        CheckBox enter = new CheckBox(activity);
        enter.setText("Dokununca hemen çalıştır");
        enter.setChecked(o.optBoolean("enter", true));
        LinearLayout kutu = new LinearLayout(activity);
        kutu.setOrientation(LinearLayout.VERTICAL);
        kutu.addView(ad);
        kutu.addView(komut);
        kutu.addView(enter);
        AlertDialog.Builder b = new AlertDialog.Builder(activity)
            .setTitle(sira < 0 ? "Yeni favori" : "Favoriyi düzenle")
            .setView(kutu)
            .setPositiveButton("Kaydet", (d, w) -> {
                String k = komut.getText().toString().trim();
                if (k.isEmpty()) return;
                try {
                    JSONObject yeni = new JSONObject()
                        .put("ad", ad.getText().toString().trim())
                        .put("komut", k)
                        .put("enter", enter.isChecked());
                    if (sira < 0) a.put(yeni); else a.put(sira, yeni);
                    yaz(activity, a);
                } catch (JSONException ignored) {}
                goster(activity);
            })
            .setNegativeButton("Geri", (d, w) -> goster(activity));
        if (sira >= 0) b.setNeutralButton("Sil", (d, w) -> {
            a.remove(sira);
            yaz(activity, a);
            goster(activity);
        });
        UmitTema.goster(b);
    }
}
