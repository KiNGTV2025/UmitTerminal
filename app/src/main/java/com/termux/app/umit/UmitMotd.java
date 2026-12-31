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
        // Bootstrap kurulmadan $PREFIX içine dosya yazılmamalı: kurucu klasörü dolu görüp
        // kurulumu atlar ve terminal Android'in sh kabuğunda kalır.
        if (!new File(TermuxConstants.TERMUX_BIN_PREFIX_DIR_PATH, "bash").exists()) {
            // Önceki sürümün bıraktığı dosyaları temizle ki kurulum başlayabilsin
            File profil = new File(etc, "profile.d");
            new File(etc, "motd").delete();
            new File(profil, "99-umit-kur.sh").delete();
            profil.delete(); // yalnızca boşsa silinir
            return;
        }
        File motd = new File(etc, "motd");
        kopyala(context, "umit_motd", motd);
        File arac = new File(TermuxConstants.TERMUX_PREFIX_DIR_PATH, "libexec/umit");
        if (arac.isDirectory() || arac.mkdirs())
            kopyala(context, "umit_calistir.py", new File(arac, "calistir.py"));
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
