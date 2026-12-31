package com.termux.shared.interact;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/** Paylaşılan modülde açılan pencere, bildirim ve seçicileri uygulamanın temasına boyatmak için. */
public final class PencereKancasi {

    public interface Boyayici {
        void boya(Dialog pencere);
        Toast tost(Context c, CharSequence metin, int sure);
        /** Temalı seçici açılabildiyse true; yoksa Android'inki kullanılır. */
        boolean secici(Context c, Intent niyet, String baslik);
    }

    private static Boyayici boyayici;

    private PencereKancasi() {}

    public static void ayarla(Boyayici yeni) {
        boyayici = yeni;
    }

    public static void uygula(Dialog pencere) {
        if (boyayici != null) boyayici.boya(pencere);
    }

    public static Toast tost(Context c, CharSequence metin, int sure) {
        return boyayici != null ? boyayici.tost(c, metin, sure) : Toast.makeText(c, metin, sure);
    }

    public static boolean secici(Context c, Intent niyet, String baslik) {
        return boyayici != null && boyayici.secici(c, niyet, baslik);
    }
}
