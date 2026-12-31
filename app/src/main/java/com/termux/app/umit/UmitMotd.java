package com.termux.app.umit;

import android.content.Context;

import com.termux.shared.termux.TermuxConstants;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Güncellemede de yeni açılış yazısı görünsün diye $PREFIX/etc/motd dosyasını yazar. */
public final class UmitMotd {
    public static void yaz(Context context) {
        UmitDil.yukle(context);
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

    /** Dosyalardaki Türkçe cümleler; seçili dile çevrilerek yazılır. */
    private static final String[] METINLER = {
        "Paketler kuruluyor. İnternet gerekir, uzun sürebilir...", "Depoya ulaşılamadı, sonra tekrar deneyin.",
        "Kurulum tamamlandı.", "Kurulamayanlar:", "Tekrar denemek için: umit_kur", "Eksik modül:",
        "Kurmak için Enter'a basın (vazgeçmek için Ctrl+C)...", "Kurulamadı:", "tüm komutlar",
        "kütüphane kur", "paket kur", "depolama izni", "çalıştır"
    };

    private static void kopyala(Context context, String kaynak, File hedef) {
        try (InputStream in = context.getAssets().open(kaynak);
             OutputStream out = new FileOutputStream(hedef)) {
            java.io.ByteArrayOutputStream ham = new java.io.ByteArrayOutputStream();
            byte[] tampon = new byte[4096];
            int n;
            while ((n = in.read(tampon)) != -1) ham.write(tampon, 0, n);
            out.write(cevir(new String(ham.toByteArray(), StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8));
        } catch (Exception ignored) {
        }
    }

    private static String cevir(String metin) {
        if (UmitDil.turkce()) return metin;
        metin = metin.replace("T E R M İ N A L", "T E R M I N A L").replace("dosya.py ", "file.py  ");
        // Komut listesindeki sütun kaymasın (Çince karakterler iki sütun kaplar)
        String baslik = UmitDil.c("Komutlar");
        int en = 0;
        for (char k : baslik.toCharArray()) en += k >= 0x2E80 ? 2 : 1;
        StringBuilder dolgu = new StringBuilder(baslik);
        do dolgu.append(' '); while (++en < 20);
        metin = metin.replace("Komutlar            ", dolgu.toString());
        for (String tr : METINLER) metin = metin.replace(tr, UmitDil.c(tr));
        return metin;
    }
}
