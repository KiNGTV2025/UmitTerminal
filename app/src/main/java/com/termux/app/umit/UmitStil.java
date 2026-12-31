package com.termux.app.umit;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.Button;
import android.widget.TextView;

import com.termux.R;

/** Ortak görünüm parçaları. */
final class UmitStil {

    static final int ALTIN = 0xFFF6DC8C;
    static final int KREM = 0xFFEDE6D3;

    private UmitStil() {}

    static int dp(Context c, int deger) {
        return Math.round(deger * c.getResources().getDisplayMetrics().density);
    }

    static TextView baslik(Context c, String metin) {
        TextView t = new TextView(c);
        t.setText(metin);
        t.setTextSize(22);
        t.setTextColor(ALTIN);
        t.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        t.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
        return t;
    }

    static TextView kart(Context c, String metin) {
        TextView t = new TextView(c);
        t.setText(metin);
        t.setTextSize(14);
        t.setTextColor(KREM);
        t.setGravity(Gravity.CENTER);
        t.setBackgroundResource(R.drawable.umit_kart);
        t.setClickable(true);
        t.setFocusable(true); // TV kumandası
        return t;
    }

    static Button dugme(Context c, String ad, Runnable is) {
        Button b = new Button(c);
        b.setText(ad);
        b.setAllCaps(false);
        b.setTextColor(ALTIN);
        b.setBackgroundResource(R.drawable.umit_dugme);
        b.setStateListAnimator(null);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setOnClickListener(v -> is.run());
        return b;
    }
}
