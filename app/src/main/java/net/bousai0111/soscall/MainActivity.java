package net.bousai0111.soscall;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** 設定画面：①着信の見守りを許可 → ②監視パネルとつなぐ → ③テスト */
public class MainActivity extends Activity {
    private static final int REQ_ROLE = 1, REQ_CONTACTS = 2;
    private TextView st1, st2, st3, stLast;
    private Button b1, b3;
    private Switch swOn;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        build();
        handle(getIntent());
    }

    @Override
    protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); handle(i); }

    @Override
    protected void onResume() { super.onResume(); refresh(); }

    /** 監視パネルのQRコード（dwasoscall://pair?t=…）から開いたとき */
    private void handle(Intent i) {
        if (i == null || i.getData() == null) return;
        String t = Prefs.parseTopic(i.getData().toString());
        if (t.isEmpty()) { toast("リンクが正しくありません。監視パネルのQRコードを読み取り直してください。"); return; }
        Prefs.setTopic(this, t);
        refresh();
        toast("監視パネルとつなぎました");
        if (!roleHeld()) askRole();
    }

    // ---------- 画面 ----------
    private int dp(int v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    private TextView text(LinearLayout p, String t, int sp, boolean bold, int color) {
        TextView v = new TextView(this); v.setText(t); v.setTextSize(sp); v.setTextColor(color); v.setLineSpacing(0, 1.2f);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(6); p.addView(v, lp); return v;
    }

    private Button button(LinearLayout p, String t, int bg) {
        Button b = new Button(this); b.setText(t); b.setTextSize(20); b.setAllCaps(false); b.setTextColor(Color.WHITE); b.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable g = new GradientDrawable(); g.setColor(bg); g.setCornerRadius(dp(14)); b.setBackground(g);
        b.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(10); p.addView(b, lp); return b;
    }

    private LinearLayout card(LinearLayout root, String title) {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(16), dp(14), dp(16), dp(16));
        GradientDrawable g = new GradientDrawable(); g.setColor(Color.WHITE); g.setCornerRadius(dp(16)); g.setStroke(dp(1), 0xFFCFD8DC); c.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(14); root.addView(c, lp);
        text(c, title, 22, true, 0xFF0D47A1);
        return c;
    }

    private void build() {
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(0xFFF1F4F8);
        final LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(16), dp(20), dp(16), dp(40));
        // 画面の端（時計や戻るボタンの帯）に文字が重ならないように、帯の高さぶん余白をとる
        sv.setOnApplyWindowInsetsListener((v, ins) -> { root.setPadding(dp(16), dp(20) + ins.getSystemWindowInsetTop(), dp(16), dp(40) + ins.getSystemWindowInsetBottom()); return ins; });
        sv.addView(root);

        text(root, "📞 電話の見守り", 28, true, 0xFF0D1B2A);
        text(root, "電話帳にない番号から電話がかかってくると、SOSビーコンの監視パネルに番号が大きく出て、詐欺に注意する声が流れます。スマホはマナーモード・バイブのままで大丈夫です。", 17, false, 0xFF37474F);

        LinearLayout c1 = card(root, "① 着信の見守りを許可する");
        st1 = text(c1, "", 18, true, Color.BLACK);
        text(c1, NEW ? "「迷惑電話を見分けるアプリ」として選ぶと、電話帳にない番号からの着信に気づけます。電話をつないだり切ったりはしません。"
                     : "「電話」「通話履歴」「連絡先」を許可すると、着信とかけてきた番号に気づけます。電話帳の人からの電話では知らせません。電話をつないだり切ったりはしません。", 15, false, 0xFF546E7A);
        b1 = button(c1, "許可する", 0xFF1565C0);
        b1.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { askRole(); } });

        LinearLayout c2 = card(root, "② 監視パネルとつなぐ");
        st2 = text(c2, "", 18, true, Color.BLACK);
        text(c2, "監視パネルの「電話の見守り」→「📱 スマホの着信も知らせる」に出るQRコードを、このスマホのカメラで読み取ると、自動でつながります。", 15, false, 0xFF546E7A);
        Button paste = button(c2, "📋 コピーした送り先を貼り付ける", 0xFF00897B);
        paste.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { pasteTopic(); } });
        Button manual = button(c2, "⌨ 送り先を入力する", 0xFF607D8B);
        manual.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { inputTopic(); } });

        LinearLayout c3 = card(root, "③ ためす");
        st3 = text(c3, "", 18, true, Color.BLACK);
        swOn = new Switch(this); swOn.setText("知らせる（オン／オフ）"); swOn.setTextSize(20); swOn.setPadding(0, dp(10), 0, dp(10));
        c3.addView(swOn, new LinearLayout.LayoutParams(-1, -2));
        swOn.setOnCheckedChangeListener((b, v) -> { Prefs.setOn(this, v); refresh(); });
        b3 = button(c3, "🔔 テストで合図を送る", 0xFFE65100);
        b3.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { test(); } });
        stLast = text(c3, "", 15, false, 0xFF546E7A);

        LinearLayout c4 = card(root, "そのほか");
        Button bc = button(c4, "電話帳の人を確実に外す（連絡先の許可）", 0xFF78909C);
        if (isPlay()) bc.setVisibility(View.GONE);   // Play 版は Android が電話帳の人を外すので、連絡先の許可は使わない
        bc.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, REQ_CONTACTS); } });
        text(c4, "・Androidは、電話帳にない番号のときだけ、このアプリに知らせます。\n"
                + "・送るのは「かけてきた番号」だけです。合図は運営者の通知サーバーを、保存しない設定（cache=no）で通り、そのときつながっている監視パネルにだけ届きます。番号や設定は、このスマホの中だけに保存します。\n"
                + "・監視パネル側で「電話の見守り」がオンになっていないと、合図は届きません。\n"
                + "・電池の最適化で止められないよう、「設定」→「アプリ」→「電話の見守り」→「電池」を「制限なし」にしておくと安心です。", 14, false, 0xFF546E7A);
        Button bb = button(c4, "電池の設定を開く", 0xFF78909C);
        bb.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try { startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } catch (Exception e) { toast("設定を開けませんでした"); }
        } });
        Button bw = button(c4, "SOSビーコンを開く", 0xFF78909C);
        bw.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://bousai0111.net/sos-beacon.html"))); } catch (Exception ignored) {}
        } });

        setContentView(sv);
    }

    private void refresh() {
        if (st1 == null) return;
        boolean r = roleHeld(), t = !Prefs.topic(this).isEmpty();
        st1.setText(r ? "✅ 許可されています" : "⚠️ まだ許可されていません");
        st1.setTextColor(r ? 0xFF2E7D32 : 0xFFC62828);
        b1.setText(r ? "許可を確かめ直す" : "許可する");
        st2.setText(t ? "✅ つながっています" : "⚠️ まだつながっていません");
        st2.setTextColor(t ? 0xFF2E7D32 : 0xFFC62828);
        swOn.setOnCheckedChangeListener(null); swOn.setChecked(Prefs.on(this));
        swOn.setOnCheckedChangeListener((b, v) -> { Prefs.setOn(this, v); refresh(); });
        boolean ready = r && t && Prefs.on(this);
        st3.setText(ready ? "✅ 見守っています" : !Prefs.on(this) ? "⏸ 知らせるのを止めています" : "①と②をすませてください");
        st3.setTextColor(ready ? 0xFF2E7D32 : 0xFF6D4C41);
        b3.setEnabled(t);
        long at = Prefs.lastAt(this);
        stLast.setText(at == 0 ? "" : "最後に送った合図：" + new SimpleDateFormat("M月d日 H:mm", Locale.JAPAN).format(new Date(at)) + (Prefs.lastRes(this).equals("ok") ? "（届きました）" : "（送れませんでした：" + Prefs.lastRes(this) + "）"));
    }

    // ---------- 操作 ----------
    /** Android 10 以降は「迷惑電話アプリ」のしくみ、9 以前は電話の許可 */
    private static final boolean NEW = Build.VERSION.SDK_INT >= 29;
    private static final String[] OLD_PERMS = { Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CALL_LOG, Manifest.permission.READ_CONTACTS };

    private boolean roleHeld() {
        if (!NEW) { for (String p : OLD_PERMS) if (!Watch.granted(this, p)) return false; return true; }
        return Watch.roleHeld(this);
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        refresh();
        if (req == REQ_ROLE && !roleHeld()) new AlertDialog.Builder(this).setTitle("許可されていないものがあります")
            .setMessage("「設定」→「アプリ」→「電話の見守り」→「権限（許可）」で、「電話」「通話履歴」「連絡先」を許可してください。")
            .setPositiveButton("OK", null).show();
    }

    private void askRole() {
        if (!NEW) { requestPermissions(OLD_PERMS, REQ_ROLE); return; }
        try {
            RoleManager rm = getSystemService(RoleManager.class);
            if (rm == null || !rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) { toast("このスマホでは使えません"); return; }
            startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING), REQ_ROLE);
        } catch (Exception e) {
            toast("許可の画面を開けませんでした。「設定」→「アプリ」→「デフォルトのアプリ」→「発信者番号/迷惑電話アプリ」で「電話の見守り」を選んでください。");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_ROLE) {
            refresh();
            if (!roleHeld()) new AlertDialog.Builder(this).setTitle("許可されませんでした")
                .setMessage("別の迷惑電話アプリが選ばれていると、許可できないことがあります。\n「設定」→「アプリ」→「デフォルトのアプリ」→「発信者番号/迷惑電話アプリ」で「電話の見守り」を選んでください。")
                .setPositiveButton("OK", null).show();
        }
    }

    private void saveTopic(String raw) {
        String t = Prefs.parseTopic(raw);
        if (t.isEmpty()) { toast("送り先が見つかりませんでした。監視パネルの送り先（https://ntfy.bousai0111.net/dwasos… ）をコピーしてください。"); return; }
        Prefs.setTopic(this, t); refresh(); toast("監視パネルとつなぎました");
    }

    private void pasteTopic() {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        ClipData d = cm == null ? null : cm.getPrimaryClip();
        if (d == null || d.getItemCount() == 0) { toast("コピーされた文字がありません"); return; }
        CharSequence s = d.getItemAt(0).coerceToText(this);
        saveTopic(s == null ? "" : s.toString());
    }

    private void inputTopic() {
        final EditText e = new EditText(this); e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI); e.setHint("https://ntfy.bousai0111.net/dwasos…");
        e.setText(Prefs.topic(this).isEmpty() ? "" : Prefs.SERVER + Prefs.topic(this) + "?cache=no");
        new AlertDialog.Builder(this).setTitle("送り先を入力").setView(e)
            .setPositiveButton("保存", (d, w) -> saveTopic(e.getText().toString()))
            .setNegativeButton("やめる", null).show();
    }

    private void test() {
        b3.setEnabled(false); toast("合図を送っています…");
        Net.send(this, "dwasos-test", (ok, msg) -> runOnUiThread(() -> {
            b3.setEnabled(true); refresh();
            new AlertDialog.Builder(this).setTitle(ok ? "合図を送りました" : "送れませんでした")
                .setMessage(ok ? "監視パネルに「✅ 合図を受け取れました」と出て、テストの声が流れれば成功です。\n（監視パネルの「電話の見守り」がオンになっている必要があります）"
                              : "インターネットにつながっているか確かめてください。（" + msg + "）")
                .setPositiveButton("OK", null).show();
        }));
    }

    private boolean isPlay() {
        try { Bundle m = getPackageManager().getApplicationInfo(getPackageName(), PackageManager.GET_META_DATA).metaData; return m != null && m.getBoolean("play"); }
        catch (Exception e) { return false; }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
