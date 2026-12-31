package com.termux.app.umit;

import android.content.Context;
import android.content.Intent;

import com.termux.app.TermuxActivity;
import com.termux.app.TermuxService;
import com.termux.shared.net.uri.UriUtils;
import com.termux.shared.termux.TermuxConstants;
import com.termux.shared.termux.TermuxConstants.TERMUX_APP.TERMUX_SERVICE;

import java.io.File;

/** Betiği veya kabuğu yeni bir terminal oturumunda açar. */
final class UmitCalistir {

    private UmitCalistir() {}

    static boolean calisabilir(File f) {
        String a = f.getName().toLowerCase(java.util.Locale.ROOT);
        return a.endsWith(".py") || a.endsWith(".sh") || a.endsWith(".js");
    }

    static void betik(Context c, File f) {
        String a = f.getName().toLowerCase(java.util.Locale.ROOT);
        String yorumlayici = a.endsWith(".py") ? "k=\"$PREFIX/libexec/umit/calistir.py\"; [ -f \"$k\" ] || k=; python ${k:+\"$k\"}" : a.endsWith(".js") ? "node" : "bash";
        oturum(c, f.getParentFile(), new String[]{"-l", "-c",
            "trap : INT; " + yorumlayici + " \"$1\"; kod=$?; trap - INT; echo; echo \"[" + UmitDil.c("çıkış kodu") + ": $kod]\"; exec bash -l",
            "umit", f.getAbsolutePath()});
    }

    static void kabuk(Context c, File klasor) {
        oturum(c, klasor, new String[]{"-l"});
    }

    private static void oturum(Context c, File klasor, String[] argumanlar) {
        Intent i = new Intent(TERMUX_SERVICE.ACTION_SERVICE_EXECUTE,
            UriUtils.getFileUri(TermuxConstants.TERMUX_BIN_PREFIX_DIR_PATH + "/bash"));
        i.setClass(c, TermuxService.class);
        i.putExtra(TERMUX_SERVICE.EXTRA_ARGUMENTS, argumanlar);
        i.putExtra(TERMUX_SERVICE.EXTRA_WORKDIR, klasor.getAbsolutePath());
        i.putExtra(TERMUX_SERVICE.EXTRA_SESSION_ACTION, String.valueOf(
            TERMUX_SERVICE.VALUE_EXTRA_SESSION_ACTION_SWITCH_TO_NEW_SESSION_AND_DONT_OPEN_ACTIVITY));
        c.startService(i);
        c.startActivity(new Intent(c, TermuxActivity.class));
    }
}
