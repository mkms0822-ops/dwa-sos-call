package net.bousai0111.soscall;

import android.Manifest;
import android.app.role.RoleManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.ContactsContract;

/** 着信を監視パネルへ送る共通の処理 */
final class Watch {
    private static String lastNum = null;
    private static long lastAt = 0;

    static boolean roleHeld(Context c) {
        if (Build.VERSION.SDK_INT < 29) return false;
        try { RoleManager rm = c.getSystemService(RoleManager.class); return rm != null && rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING); }
        catch (Exception e) { return false; }
    }

    static boolean granted(Context c, String p) { return c.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }

    /** num：かけてきた番号（分からなければ空） */
    static synchronized void report(Context c, String num) {
        if (!Prefs.on(c) || Prefs.topic(c).isEmpty()) return;
        long now = System.currentTimeMillis();
        if (now - lastAt < 30000 && (num.equals(lastNum) || num.isEmpty() || lastNum == null || lastNum.isEmpty())) return;   // 同じ着信を2回送らない
        if (!num.isEmpty() && inContacts(c, num)) return;   // 電話帳の人なら送らない
        lastNum = num; lastAt = now;
        Net.send(c, num.isEmpty() ? "非通知" : num, null);
    }

    static boolean inContacts(Context c, String num) {
        if (!granted(c, Manifest.permission.READ_CONTACTS)) return false;
        Cursor cur = null;
        try {
            Uri u = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(num));
            cur = c.getContentResolver().query(u, new String[]{ContactsContract.PhoneLookup._ID}, null, null, null);
            return cur != null && cur.getCount() > 0;
        } catch (Exception e) {
            return false;
        } finally { if (cur != null) cur.close(); }
    }

    private Watch() {}
}
