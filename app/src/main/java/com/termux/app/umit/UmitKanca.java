package com.termux.app.umit;

import android.app.Activity;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.termux.shared.interact.PencereKancasi;

import java.util.Collections;
import java.util.List;

/** Paylaşılan modülün tema kancası. */
public final class UmitKanca implements PencereKancasi.Boyayici {

    @Override
    public void boya(Dialog pencere) {
        UmitTema.boya(pencere);
    }

    @Override
    public Toast tost(Context c, CharSequence metin, int sure) {
        return UmitTema.tost(c, metin, sure);
    }

    /** "Paylaş" ve "birlikte aç" listesi. */
    @Override
    public boolean secici(Context c, Intent niyet, String baslik) {
        if (!(c instanceof Activity) || ((Activity) c).isFinishing()) return false;
        PackageManager pm = c.getPackageManager();
        List<ResolveInfo> liste = pm.queryIntentActivities(niyet, PackageManager.MATCH_DEFAULT_ONLY);
        if (liste.isEmpty()) return false;
        Collections.sort(liste, new ResolveInfo.DisplayNameComparator(pm));
        int boy = UmitStil.dp(c, 36);
        ArrayAdapter<ResolveInfo> satirlar = new ArrayAdapter<ResolveInfo>(c, android.R.layout.simple_list_item_1, liste) {
            @Override
            public View getView(int i, View eski, ViewGroup ust) {
                TextView v = (TextView) super.getView(i, eski, ust);
                ResolveInfo r = getItem(i);
                v.setText(r.loadLabel(pm));
                Drawable simge = r.loadIcon(pm);
                simge.setBounds(0, 0, boy, boy);
                v.setCompoundDrawables(simge, null, null, null);
                v.setCompoundDrawablePadding(UmitStil.dp(c, 14));
                v.setTextColor(UmitTema.yazi());
                return v;
            }
        };
        UmitTema.goster(new AlertDialog.Builder(c)
            .setTitle(baslik)
            .setAdapter(satirlar, (d, i) -> {
                ResolveInfo r = liste.get(i);
                try {
                    c.startActivity(new Intent(niyet)
                        .setComponent(new ComponentName(r.activityInfo.packageName, r.activityInfo.name)));
                } catch (Exception e) {
                    UmitTema.tost(c, UmitDil.c("Yapılamadı:") + " " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            })
            .setNegativeButton(android.R.string.cancel, null));
        return true;
    }
}
