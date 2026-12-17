package net.bousai0111.soscall;

import android.content.Context;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** 監視パネルへ合図を送る（SOSビーコンと同じ通知サーバー。cache=no でサーバーには残さない） */
final class Net {
    interface Done { void done(boolean ok, String msg); }

    static void send(final Context ctx, final String body, final Done cb) {
        final Context c = ctx.getApplicationContext();
        final String topic = Prefs.topic(c);
        if (topic.isEmpty()) { if (cb != null) cb.done(false, "送り先が未設定"); return; }
        new Thread(new Runnable() {
            @Override public void run() {
                String msg = ""; boolean ok = false;
                for (int i = 0; i < 3 && !ok; i++) {   // 電波が弱いときのために、3回まで送り直す
                    HttpURLConnection h = null;
                    try {
                        if (i > 0) Thread.sleep(1500L * i);
                        h = (HttpURLConnection) new URL(Prefs.SERVER + topic + "?cache=no").openConnection();
                        h.setConnectTimeout(8000); h.setReadTimeout(8000);
                        h.setRequestMethod("POST"); h.setDoOutput(true);
                        h.setRequestProperty("Content-Type", "text/plain; charset=utf-8");
                        byte[] b = body.getBytes(StandardCharsets.UTF_8);
                        OutputStream o = h.getOutputStream(); o.write(b); o.close();
                        int code = h.getResponseCode();
                        ok = code >= 200 && code < 300; msg = "HTTP " + code;
                    } catch (Exception e) {
                        msg = e.getClass().getSimpleName();
                    } finally { if (h != null) h.disconnect(); }
                }
                Prefs.setLast(c, ok ? "ok" : msg);
                if (cb != null) cb.done(ok, msg);
            }
        }).start();
    }

    private Net() {}
}
