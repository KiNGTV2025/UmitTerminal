package com.termux.app.umit;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.provider.Settings;

import com.termux.app.TermuxActivity;

/** Uygulama içi güncellemeden sonra yeni sürümü açar. */
public class UmitYenidenAc extends BroadcastReceiver {

    private static final String KANAL = "umit_guncelleme";

    private static SharedPreferences depo(Context c) {
        return c.getSharedPreferences("umit_guncelleme", Context.MODE_PRIVATE);
    }

    static void isaretle(Context c) {
        // Süreç kurulumda öldürülür; hemen diske yazılmalı
        depo(c).edit().putLong("kurulum", System.currentTimeMillis()).commit();
    }

    static boolean acabilir(Context c) {
        return Build.VERSION.SDK_INT < 29 || Settings.canDrawOverlays(c);
    }

    @Override
    public void onReceive(Context c, Intent i) {
        if (i == null || !Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())) return;
        UmitGorunum.logoOnar(c);
        long zaman = depo(c).getLong("kurulum", 0);
        depo(c).edit().remove("kurulum").apply();
        // Elle kurulumda ya da eski bir işarette uygulama kendiliğinden açılmaz
        if (System.currentTimeMillis() - zaman > 10 * 60 * 1000) return;

        Intent ac = new Intent(c, TermuxActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (acabilir(c)) {
            c.startActivity(ac);
            return;
        }
        // İzin yoksa bildirime dokununca açılır
        UmitDil.yukle(c);
        NotificationManager yonetici = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (yonetici == null) return;
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            yonetici.createNotificationChannel(new NotificationChannel(KANAL, UmitDil.c("Güncelle"),
                NotificationManager.IMPORTANCE_HIGH));
            b = new Notification.Builder(c, KANAL);
        } else {
            b = new Notification.Builder(c);
        }
        yonetici.notify(4242, b.setSmallIcon(com.termux.R.drawable.ic_service_notification)
            .setContentTitle("ÜmitTerminal")
            .setContentText(UmitDil.c("Güncelleme tamamlandı. Açmak için dokunun."))
            .setContentIntent(PendingIntent.getActivity(c, 0, ac, 0))
            .setAutoCancel(true)
            .build());
    }
}
