# 電話の見守り（緊急SOSビーコン 連携アプリ）

Android のスマホに **電話帳にない番号** から電話がかかってきたとき、[緊急SOSビーコン](https://bousai0111.net/sos-beacon.html) の監視パネル（24時間パネル・固定電話の見守り）に **かけてきた番号** を送り、パネルで詐欺に注意する声を流すための小さなアプリです。

- 対応：Android 7 以降（Android 10 以降は「迷惑電話アプリ」のしくみ、9 以前は電話の状態の知らせを使います）
- 入れ方・つなぎ方：監視パネルの「📱 スマホの着信も知らせる」に出るQRコードから開くページ（<https://bousai0111.net/call/>）

## しくみ
- Android の正式なしくみ **CallScreeningService**（迷惑電話対策アプリ用）を使います。アプリは「発信者番号/迷惑電話アプリ」として選ばれ、電話帳にない番号からの着信のときだけ呼ばれます。
- 電話は **そのまま鳴らします**（ブロック・切断はしません）。
- 送るのは **かけてきた番号だけ** です。SOSビーコンと同じ通知サーバー（`ntfy.bousai0111.net`）へ、保存しない設定（`?cache=no`）で送ります。
- 送り先（`dwasos…` で始まる合図の名前）と設定は、スマホの中（アプリの設定）だけに保存します。
- 権限：インターネット、連絡先（電話帳の人を外すため）。Android 9 以前のみ、電話・通話履歴（着信と番号を知るため）

## ファイル
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/net/bousai0111/soscall/`
  - `CallWatch.java` … Android 10 以降：着信の確認（迷惑電話アプリのしくみ）
  - `PhoneState.java` … Android 9 以前：電話の状態（着信）の知らせを受け取る
  - `Watch.java` … 電話帳の確認・同じ着信を2回送らない・送信
  - `MainActivity.java` … 設定画面（① 許可 → ② 監視パネルとつなぐ → ③ テスト）
  - `Net.java` … 合図の送信（3回まで送り直し）
  - `Prefs.java` … 設定の保存、送り先の読み取り
- `build.sh` … Gradle を使わず Android SDK の道具（aapt2 / javac / d8 / zipalign / apksigner）だけで組み立てる

## 2つの版
- **直接配る版**（`AndroidManifest.xml`）：Android 7 以降。Android 9 以前は電話・通話履歴・連絡先の許可で着信を受け取ります。
- **Google Play 版**（`AndroidManifest.play.xml`）：Android 10 以降。権限はインターネットだけで、着信は「迷惑電話アプリ」のしくみ（CallScreeningService）だけで受け取ります。targetSdk 36。

## 組み立て
```sh
export ANDROID_HOME=/path/to/android-sdk   # platforms;android-34, android-36, build-tools;35.0.0
KEYSTORE=release.jks KS_PASS=... KEY_ALIAS=soscall ./build.sh                       # 直接配る版（APK）
KEYSTORE=release.jks KS_PASS=... KEY_ALIAS=soscall BUNDLETOOL=bundletool-all.jar VARIANT=play ./build.sh   # Play 版（AAB）
```
署名の鍵はリポジトリに入れていません。
