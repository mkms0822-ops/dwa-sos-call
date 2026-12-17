package net.bousai0111.soscall;

import android.net.Uri;
import android.telecom.Call;
import android.telecom.CallScreeningService;

/**
 * Android 10 以降：着信の確認（迷惑電話アプリのしくみ）。Androidは「電話帳にない番号」からの着信のときに、ここを呼びます。
 * 電話はそのまま鳴らし（ブロックしない）、監視パネルへ番号だけを送ります。
 */
public class CallWatch extends CallScreeningService {
    @Override
    public void onScreenCall(Call.Details d) {
        try { respondToCall(d, new CallResponse.Builder().build()); } catch (Exception ignored) {}   // 電話はそのまま通す
        try {
            if (d.getCallDirection() != Call.Details.DIRECTION_INCOMING) return;
            String num = "";
            Uri h = d.getHandle();
            if (h != null && h.getSchemeSpecificPart() != null) num = h.getSchemeSpecificPart().trim();
            Watch.report(this, num);
        } catch (Exception ignored) {}
    }
}
