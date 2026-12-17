package net.bousai0111.soscall;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.telecom.Call;
import android.telecom.CallScreeningService;

/**
 * 着信の確認。Androidは「電話帳にない番号」からの着信のときに、ここを呼びます。
 * 電話はそのまま鳴らし（ブロックしない）、監視パネルへ番号だけを送ります。
 */
public class CallWatch extends CallScreeningService {
    @Override
    public void onScreenCall(Call.Details d) {
        // 電話はそのまま通す（何も止めない）
        try { respondToCall(d, new CallResponse.Builder().build()); } catch (Exception ignored) {}
        try {
            if (d.getCallDirection() != Call.Details.DIRECTION_INCOMING) return;
            if (!Prefs.on(this) || Prefs.topic(this).isEmpty()) return;
            String num = "";
            Uri h = d.getHandle();
            if (h != null && h.getSchemeSpecificPart() != null) num = h.getSchemeSpecificPart().trim();
            if (!num.isEmpty() && inContacts(num)) return;   // 念のため：電話帳の人なら送らない
            Net.send(this, num.isEmpty() ? "非通知" : num, null);
        } catch (Exception ignored) {}
    }

    private boolean inContacts(String num) {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return false;
        Cursor c = null;
        try {
            Uri u = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(num));
            c = getContentResolver().query(u, new String[]{ContactsContract.PhoneLookup._ID}, null, null, null);
            return c != null && c.getCount() > 0;
        } catch (Exception e) {
            return false;
        } finally { if (c != null) c.close(); }
    }
}
