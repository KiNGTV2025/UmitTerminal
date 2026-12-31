package com.termux.app.umit;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;

import java.security.MessageDigest;

/** Uygulama yalnızca kendi imzamızla paketlendiyse çalışır. */
public final class UmitImza {

    /** İmza sertifikasının SHA-256 özeti (gizli değildir). */
    private static final String BEKLENEN = "037CBDDC56CA5E12524AC22AD0E9C13A03F9551E8866832A6D96DBB0352C1113";

    private UmitImza() {}

    @SuppressWarnings("deprecation")
    public static boolean gecerliMi(Context context) {
        try {
            PackageManager pm = context.getPackageManager();
            Signature[] imzalar;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageInfo bilgi = pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
                imzalar = bilgi.signingInfo.getApkContentsSigners();
            } else {
                imzalar = pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNATURES).signatures;
            }
            if (imzalar == null || imzalar.length != 1) return false;

            StringBuilder ozet = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(imzalar[0].toByteArray()))
                ozet.append(String.format(java.util.Locale.ROOT, "%02X", b & 0xff));
            return BEKLENEN.contentEquals(ozet);
        } catch (Exception e) {
            return false;
        }
    }
}
