package com.termux.app.umit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatTextView;

/** Üst çubuktaki 3 boyutlu krom "ÜMİT" yazısı. Renkleri tema vurgusundan üretir. */
public class UmitBaslik extends AppCompatTextView {

    private int renk = 0xFF8CFFA6;

    public UmitBaslik(Context c, AttributeSet a) {
        super(c, a);
    }

    public void renk(int yeni) {
        renk = yeni;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas tuval) {
        Paint p = getPaint();
        String yazi = getText().toString();
        float dp = getResources().getDisplayMetrics().density;
        float x = getPaddingLeft(), y = getBaseline(), boy = getTextSize();

        // Yan yüz: alttan üste koyu katmanlar
        p.setShader(null);
        for (int i = 4; i >= 1; i--) {
            p.setColor(UmitTema.karistir(renk, Color.BLACK, 0.45f + i * 0.08f));
            if (i == 4) p.setShadowLayer(3 * dp, 0, 2 * dp, 0xCC000000);
            else p.clearShadowLayer();
            tuval.drawText(yazi, x, y + i * dp, p);
        }

        // Ön yüz: ortasında keskin yansıma olan krom geçişi
        p.clearShadowLayer();
        p.setColor(Color.WHITE);
        p.setShader(new LinearGradient(0, y - boy, 0, y, new int[]{
            Color.WHITE,
            UmitTema.karistir(renk, Color.WHITE, 0.35f),
            UmitTema.karistir(renk, Color.BLACK, 0.30f),
            UmitTema.karistir(renk, Color.WHITE, 0.70f)},
            new float[]{0f, 0.50f, 0.58f, 1f}, Shader.TileMode.CLAMP));
        tuval.drawText(yazi, x, y, p);
        p.setShader(null);
    }
}
