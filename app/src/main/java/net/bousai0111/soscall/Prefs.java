package net.bousai0111.soscall;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 設定（端末の中だけに保存） */
final class Prefs {
    static final String SERVER = "https://ntfy.bousai0111.net/";
    private static final Pattern TOPIC = Pattern.compile("(dwasos[a-z0-9]{6,60})");

    static SharedPreferences sp(Context c) { return c.getSharedPreferences("soscall", Context.MODE_PRIVATE); }

    static String topic(Context c) { return sp(c).getString("topic", ""); }
    static void setTopic(Context c, String t) { sp(c).edit().putString("topic", t).apply(); }
    static boolean on(Context c) { return sp(c).getBoolean("on", true); }
    static void setOn(Context c, boolean v) { sp(c).edit().putBoolean("on", v).apply(); }
    static long lastAt(Context c) { return sp(c).getLong("last_at", 0); }
    static String lastRes(Context c) { return sp(c).getString("last_res", ""); }
    static void setLast(Context c, String res) { sp(c).edit().putLong("last_at", System.currentTimeMillis()).putString("last_res", res).apply(); }

    /** 貼り付けた送り先・リンク・QRの中身から、合図の名前（dwasos…）を取り出す。見つからなければ空 */
    static String parseTopic(String s) {
        if (s == null) return "";
        s = s.trim();
        try {
            Uri u = Uri.parse(s);
            String t = u.getQueryParameter("t");
            if (t != null && TOPIC.matcher(t).matches()) return t;
            String f = u.getFragment();
            if (f != null && f.startsWith("t=") && TOPIC.matcher(f.substring(2)).matches()) return f.substring(2);
        } catch (Exception ignored) {}
        Matcher m = TOPIC.matcher(s);
        return m.find() ? m.group(1) : "";
    }

    private Prefs() {}
}
