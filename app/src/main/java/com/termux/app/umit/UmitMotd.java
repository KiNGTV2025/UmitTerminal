package com.termux.app.umit;

import android.content.Context;
import android.graphics.Color;

import com.termux.shared.termux.TermuxConstants;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
        if (UmitTema.secili()) boya(motd);
        File arac = new File(TermuxConstants.TERMUX_PREFIX_DIR_PATH, "libexec/umit");
        if (arac.isDirectory() || arac.mkdirs())
            kopyala(context, "umit_calistir.py", new File(arac, "calistir.py"));
        File profil = new File(etc, "profile.d");
        if (profil.isDirectory() || profil.mkdirs())
            kopyala(context, "umit_kur.sh", new File(profil, "99-umit-kur.sh"));
    }

    private static final Pattern RENK = Pattern.compile("([34]8;2;)(\\d+);(\\d+);(\\d+)");

    /** Açılış yazısındaki yeşil tonları tema vurgusuna, griyi soluk yazı rengine çevirir. */
    private static void boya(File motd) {
        try {
            String metin = new String(UmitGorunum.oku(motd), StandardCharsets.UTF_8);
            Matcher m = RENK.matcher(metin);
            StringBuffer yeni = new StringBuffer();
            int vurgu = UmitTema.vurgu(), zemin = UmitTema.zemin();
            while (m.find()) {
                int r = Integer.parseInt(m.group(2)), g = Integer.parseInt(m.group(3)), b = Integer.parseInt(m.group(4));
                int renk = g > r && g > b
                    ? UmitTema.karistir(zemin, vurgu, Math.max(0.3f, Math.min(1f, g / 237f)))
                    : UmitTema.soluk();
                m.appendReplacement(yeni, m.group(1) + Color.red(renk) + ";" + Color.green(renk) + ";" + Color.blue(renk));
            }
            m.appendTail(yeni);
            try (OutputStream out = new FileOutputStream(motd)) {
                out.write(yeni.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {
        }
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
