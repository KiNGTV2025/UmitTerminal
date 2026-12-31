package com.termux.app.umit;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.Button;
import android.widget.TextView;


/** Ortak görünüm parçaları. */
final class UmitStil {

    private UmitStil() {}

    static int dp(Context c, int deger) {
        return Math.round(deger * c.getResources().getDisplayMetrics().density);
    }

    static TextView baslik(Context c, String metin) {
        TextView t = new TextView(c);
        t.setText(UmitDil.c(metin));
        t.setTextSize(22);
        t.setTextColor(UmitTema.vurgu());
        t.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        t.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
        return t;
    }

    static TextView kart(Context c, String metin) {
        TextView t = new TextView(c);
        t.setText(UmitDil.c(metin));
        t.setTextSize(14);
        t.setTextColor(UmitTema.yazi());
        t.setGravity(Gravity.CENTER);
        t.setBackground(UmitTema.kart(c));
        t.setClickable(true);
        t.setFocusable(true); // TV kumandası
        return t;
    }

    static Button dugme(Context c, String ad, Runnable is) {
        Button b = new Button(c);
        b.setText(UmitDil.c(ad));
        b.setAllCaps(false);
        b.setTextColor(UmitTema.vurgu());
        b.setBackground(UmitTema.dugme(c));
        b.setStateListAnimator(null);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setOnClickListener(v -> is.run());
        return b;
    }
}
