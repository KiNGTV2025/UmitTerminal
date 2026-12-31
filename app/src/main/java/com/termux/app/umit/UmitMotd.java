package com.termux.app.umit;

import android.content.Context;

import com.termux.shared.termux.TermuxConstants;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** Güncellemede de yeni açılış yazısı görünsün diye $PREFIX/etc/motd dosyasını yazar. */
public final class UmitMotd {
    public static void yaz(Context context) {
        File etc = new File(TermuxConstants.TERMUX_PREFIX_DIR_PATH, "etc");
        if (!etc.isDirectory()) return; // ilk kurulumda bootstrap zaten getirir
        kopyala(context, "umit_motd", new File(etc, "motd"));
        File profil = new File(etc, "profile.d");
        if (profil.isDirectory() || profil.mkdirs())
            kopyala(context, "umit_kur.sh", new File(profil, "99-umit-kur.sh"));
    }

    private static void kopyala(Context context, String kaynak, File hedef) {
        try (InputStream in = context.getAssets().open(kaynak);
             OutputStream out = new FileOutputStream(hedef)) {
            byte[] tampon = new byte[4096];
            int n;
            while ((n = in.read(tampon)) != -1) out.write(tampon, 0, n);
        } catch (Exception ignored) {
        }
    }
}
