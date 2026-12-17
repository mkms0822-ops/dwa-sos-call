package net.bousai0111.soscall;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.telephony.TelephonyManager;

/**
 * Android 9 以前（または「迷惑電話アプリ」に選ばれていないとき）の着信の受け取り。
 * 着信のとき、Androidはこの知らせを2回送ります（番号なし・番号あり）。番号つきを待ってから1回だけ送ります。
 */
public class PhoneState extends BroadcastReceiver {
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static Runnable pending;

    @Override
    public void onReceive(Context ctx, Intent i) {
        final Context c = ctx.getApplicationContext();
        if (Watch.roleHeld(c)) return;   // Android 10 以降で迷惑電話アプリに選ばれていれば、そちら（CallWatch）が送る
        if (!TelephonyManager.EXTRA_STATE_RINGING.equals(i.getStringExtra(TelephonyManager.EXTRA_STATE))) {
            if (pending != null) { H.removeCallbacks(pending); pending = null; }
            return;
        }
        String num = i.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
        if (num != null && !num.trim().isEmpty()) {
            if (pending != null) { H.removeCallbacks(pending); pending = null; }
            Watch.report(c, num.trim());
            return;
        }
        // 番号なしの知らせ：少し待って、番号つきが来なければ「番号なし」で送る
        if (pending == null) {
            pending = new Runnable() { public void run() { pending = null; Watch.report(c, ""); } };
            H.postDelayed(pending, 2000);
        }
    }
}
