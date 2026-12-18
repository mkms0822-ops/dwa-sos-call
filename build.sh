#!/usr/bin/env bash
# Gradle を使わずに、Android SDK の道具だけでアプリを組み立てる。
#   ふつう          : ./build.sh              → build/dwa-sos-call.apk（直接配る版：Android 7 以降）
#   Google Play 版  : VARIANT=play ./build.sh → build/dwa-sos-call-play.aab（Android 10 以降・権限はインターネットのみ）
#   必要：ANDROID_HOME（platforms;android-34, android-36 と build-tools;35.0.0）、JDK 17 以上
#         Play 版はさらに BUNDLETOOL（bundletool-all-*.jar のパス）
#   署名：KEYSTORE / KS_PASS / KEY_ALIAS を環境変数で渡す（無ければ署名なし）
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:?ANDROID_HOME を設定してください}"
BT="$SDK/build-tools/35.0.0"
VARIANT="${VARIANT:-direct}"
M=app/src/main
if [ "$VARIANT" = play ]; then
  JAR="$SDK/platforms/android-36/android.jar"; MAN="$M/AndroidManifest.play.xml"; MINAPI=29; O=build/play
else
  JAR="$SDK/platforms/android-34/android.jar"; MAN="$M/AndroidManifest.xml"; MINAPI=24; O=build/direct
fi
rm -rf "$O"; mkdir -p "$O/gen" "$O/classes"
"$BT/aapt2" compile --dir "$M/res" -o "$O/res.zip"
if [ "$VARIANT" = play ]; then
  "$BT/aapt2" link --proto-format -I "$JAR" --manifest "$MAN" -o "$O/base_proto.zip" --java "$O/gen" "$O/res.zip" --auto-add-overlay
else
  "$BT/aapt2" link -I "$JAR" --manifest "$MAN" -o "$O/base.apk" --java "$O/gen" "$O/res.zip" --auto-add-overlay
fi
javac --release 8 -encoding UTF-8 -nowarn -classpath "$JAR" -d "$O/classes" $(find "$M/java" "$O/gen" -name '*.java')
(cd "$O/classes" && jar cf ../classes.jar .)
"$BT/d8" --release --min-api "$MINAPI" --lib "$JAR" --output "$O" "$O/classes.jar"

if [ "$VARIANT" = play ]; then
  # bundletool 用のモジュール：manifest/ res/ resources.pb dex/
  mkdir -p "$O/mod" && (cd "$O/mod" && unzip -q ../base_proto.zip && mkdir -p manifest dex && mv AndroidManifest.xml manifest/ && cp ../classes.dex dex/ && zip -q -r ../base.zip .)
  java -jar "${BUNDLETOOL:?BUNDLETOOL を設定してください}" build-bundle --modules="$O/base.zip" --output="$O/dwa-sos-call-play.aab" --overwrite
  if [ -n "${KEYSTORE:-}" ]; then
    jarsigner -sigalg SHA256withRSA -digestalg SHA-256 -keystore "$KEYSTORE" -storepass:env KS_PASS "$O/dwa-sos-call-play.aab" "${KEY_ALIAS:-soscall}" >/dev/null
    jarsigner -verify "$O/dwa-sos-call-play.aab" | tail -1
  fi
  cp "$O/dwa-sos-call-play.aab" build/ && echo "OK: build/dwa-sos-call-play.aab"
else
  cp "$O/base.apk" "$O/unaligned.apk"; (cd "$O" && zip -q -j unaligned.apk classes.dex)
  "$BT/zipalign" -f -p 4 "$O/unaligned.apk" "$O/aligned.apk"
  if [ -n "${KEYSTORE:-}" ]; then
    "$BT/apksigner" sign --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --min-sdk-version 24 --ks "$KEYSTORE" --ks-pass "env:KS_PASS" --ks-key-alias "${KEY_ALIAS:-soscall}" --out build/dwa-sos-call.apk "$O/aligned.apk"
    "$BT/apksigner" verify build/dwa-sos-call.apk && echo "OK: build/dwa-sos-call.apk"
  else
    cp "$O/aligned.apk" build/dwa-sos-call-unsigned.apk; echo "署名なし: build/dwa-sos-call-unsigned.apk"
  fi
fi
