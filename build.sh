#!/usr/bin/env bash
# Gradle を使わずに、Android SDK の道具だけで APK を組み立てる。
#   必要：ANDROID_HOME（platforms;android-34 と build-tools;35.0.0）、JDK 17 以上
#   署名：KEYSTORE / KS_PASS / KEY_ALIAS を環境変数で渡す（無ければ署名なしの APK を作る）
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:?ANDROID_HOME を設定してください}"
BT="$SDK/build-tools/35.0.0"; JAR="$SDK/platforms/android-34/android.jar"
M=app/src/main; O=build; rm -rf "$O"; mkdir -p "$O/gen" "$O/classes"
"$BT/aapt2" compile --dir "$M/res" -o "$O/res.zip"
"$BT/aapt2" link -I "$JAR" --manifest "$M/AndroidManifest.xml" -o "$O/base.apk" --java "$O/gen" "$O/res.zip" --auto-add-overlay
javac --release 8 -encoding UTF-8 -nowarn -classpath "$JAR" -d "$O/classes" $(find "$M/java" "$O/gen" -name '*.java')
(cd "$O/classes" && jar cf ../classes.jar .)
"$BT/d8" --release --min-api 24 --lib "$JAR" --output "$O" "$O/classes.jar"
cp "$O/base.apk" "$O/unaligned.apk"; (cd "$O" && zip -q -j unaligned.apk classes.dex)
"$BT/zipalign" -f -p 4 "$O/unaligned.apk" "$O/aligned.apk"
if [ -n "${KEYSTORE:-}" ]; then
  "$BT/apksigner" sign --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --min-sdk-version 24 --ks "$KEYSTORE" --ks-pass "env:KS_PASS" --ks-key-alias "${KEY_ALIAS:-soscall}" --out "$O/dwa-sos-call.apk" "$O/aligned.apk"
  "$BT/apksigner" verify "$O/dwa-sos-call.apk" && echo "OK: $O/dwa-sos-call.apk"
else
  cp "$O/aligned.apk" "$O/dwa-sos-call-unsigned.apk"; echo "署名なし: $O/dwa-sos-call-unsigned.apk"
fi
