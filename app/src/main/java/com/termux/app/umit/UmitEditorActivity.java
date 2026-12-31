package com.termux.app.umit;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/** Küçük metin ve kod dosyaları için düzenleyici. */
public class UmitEditorActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(android.content.Context c) {
        super.attachBaseContext(com.termux.app.umit.UmitDil.sar(c));
    }

    private static final int EN_BUYUK = 512 * 1024;

    private File dosya;
    private EditText metin;
    private boolean degisti;

    @Override
    protected void onCreate(Bundle durum) {
        super.onCreate(durum);
        String yol = getIntent().getStringExtra("yol");
        if (yol == null) {
            finish();
            return;
        }
        dosya = new File(yol);
        setTitle(dosya.getName());
        String icerik;
        try {
            if (dosya.length() > EN_BUYUK) throw new IOException(UmitDil.c("Dosya 512 KB'tan büyük; nano kullanın"));
            byte[] veri = UmitGorunum.oku(dosya);
            // UTF-8 olmayan dosyayı kaydetmek onu bozar, o yüzden açılmaz
            icerik = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(veri)).toString();
            if (icerik.indexOf(0) >= 0) throw new IOException(UmitDil.c("Bu bir metin dosyası değil"));
        } catch (IOException e) {
            com.termux.app.umit.UmitTema.tost(this, UmitDil.c("Açılamadı:") + " " + e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        LinearLayout kok = new LinearLayout(this);
        kok.setOrientation(LinearLayout.VERTICAL);
        LinearLayout cubuk = new LinearLayout(this);
        cubuk.addView(dugme("Kaydet", this::kaydet));
        if (UmitCalistir.calisabilir(dosya))
            cubuk.addView(dugme("Kaydet ve çalıştır", () -> {
                if (kaydet()) UmitCalistir.betik(this, dosya);
            }));

        metin = new EditText(this);
        UmitTema.ekran(this);
        metin.setTextColor(UmitTema.yazi());
        metin.setBackgroundColor(UmitTema.zemin());
        metin.setPadding(UmitStil.dp(this, 10), UmitStil.dp(this, 10), UmitStil.dp(this, 10), UmitStil.dp(this, 10));
        metin.setTypeface(Typeface.MONOSPACE);
        metin.setTextSize(13);
        metin.setGravity(Gravity.TOP | Gravity.START);
        metin.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
            | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        metin.setHorizontallyScrolling(true);
        metin.setText(icerik);
        metin.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { degisti = true; }
            @Override public void afterTextChanged(Editable s) {}
        });

        kok.addView(UmitStil.baslik(this, dosya.getName()));
        cubuk.setPadding(UmitStil.dp(this, 8), 0, UmitStil.dp(this, 8), UmitStil.dp(this, 8));
        kok.addView(cubuk);
        kok.addView(metin, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(kok);
    }

    private Button dugme(String ad, Runnable is) {
        return UmitStil.dugme(this, ad, is);
    }

    private boolean kaydet() {
        try (OutputStream o = new FileOutputStream(dosya)) {
            o.write(metin.getText().toString().getBytes(StandardCharsets.UTF_8));
            degisti = false;
            com.termux.app.umit.UmitTema.tost(this, UmitDil.c("Kaydedildi"), Toast.LENGTH_SHORT).show();
            return true;
        } catch (IOException e) {
            com.termux.app.umit.UmitTema.tost(this, UmitDil.c("Kaydedilemedi:") + " " + e.getMessage(), Toast.LENGTH_LONG).show();
            return false;
        }
    }

    @Override
    public void onBackPressed() {
        if (!degisti) {
            super.onBackPressed();
            return;
        }
        UmitTema.goster(new AlertDialog.Builder(this).setTitle("Değişiklikler kaydedilsin mi?")
            .setPositiveButton("Kaydet", (d, w) -> {
                if (kaydet()) finish();
            })
            .setNegativeButton("Kaydetme", (d, w) -> finish())
            .setNeutralButton("Vazgeç", null)
            );
    }
}
