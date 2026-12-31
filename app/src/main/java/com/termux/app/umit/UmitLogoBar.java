package com.termux.app.umit;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;

import com.termux.R;

/** Güncelleme göstergesi: ya aşağıdan yukarı dolan büyük logo, ya da logonun ilerlediği çubuk. */
final class UmitLogoBar extends View {

    private final boolean cubuk;
    private final Bitmap logo;
    /** Simgedeki saydam kenarlar atılır. */
    private final Rect kaynak;
    private final Paint boya = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint soluk = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private float oran;

    UmitLogoBar(Context c, boolean cubuk) {
        super(c);
        this.cubuk = cubuk;
        logo = BitmapFactory.decodeResource(getResources(), R.drawable.ic_umit_on);
        int g = logo.getWidth(), y = logo.getHeight();
        kaynak = new Rect(g * 80 / 432, y * 91 / 432, g * 352 / 432, y * 341 / 432);
        ColorMatrix gri = new ColorMatrix();
        gri.setSaturation(0);
        soluk.setColorFilter(new ColorMatrixColorFilter(gri));
        soluk.setAlpha(60);
    }

    void oran(float yeni) {
        oran = Math.max(0, Math.min(1, yeni));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float g = getWidth(), y = getHeight();
        if (!cubuk) {
            float boy = Math.min(g, y * kaynak.width() / kaynak.height());
            float yuk = boy * kaynak.height() / kaynak.width();
            RectF hedef = new RectF((g - boy) / 2, (y - yuk) / 2, (g + boy) / 2, (y + yuk) / 2);
            c.drawBitmap(logo, kaynak, hedef, soluk);
            c.save();
            c.clipRect(hedef.left, hedef.bottom - yuk * oran, hedef.right, hedef.bottom);
            c.drawBitmap(logo, kaynak, hedef, boya);
            c.restore();
            return;
        }
        float boy = y, yuk = boy * kaynak.height() / kaynak.width();
        float bas = boy / 2, son = g - boy / 2, x = bas + (son - bas) * oran;
        float orta = y / 2, kalin = UmitStil.dp(getContext(), 5);
        boya.setColor(UmitTema.saydam(UmitTema.vurgu(), 0x30));
        c.drawRoundRect(bas, orta - kalin, son, orta + kalin, kalin, kalin, boya);
        boya.setColor(UmitTema.vurgu());
        c.drawRoundRect(bas, orta - kalin, x, orta + kalin, kalin, kalin, boya);
        boya.setColor(0xFF000000); // logo tam opak çizilsin
        c.drawBitmap(logo, kaynak, new RectF(x - boy / 2, orta - yuk / 2, x + boy / 2, orta + yuk / 2), boya);
    }
}
