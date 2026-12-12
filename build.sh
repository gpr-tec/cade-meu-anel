#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/build-tools/36.0.0:$PATH"
jar="$ANDROID_HOME/platforms/android-36/android.jar"
out=$(mktemp -d)
mkdir -p "$out"/{assets,classes,dex,gen}
cp prototype.html "$out/assets/index.html"
aapt2 compile --dir android/res -o "$out/res.zip"
aapt2 link -o "$out/base.apk" -I "$jar" --manifest android/AndroidManifest.xml --java "$out/gen" -A "$out/assets" "$out/res.zip"
sources=android/src
apk=CadeMeuAnel.apk
if [[ "${MADU_QA:-0}" == 1 ]]; then
  sources="$out/qa"
  apk="$out/CadeMeuAnel-qa.apk"
  mkdir "$sources"
  cp android/src/Alerts.java android/src/CycleWidget.java "$sources"
  sed 's/web = new WebView(this);/WebView.setWebContentsDebuggingEnabled(true); web = new WebView(this);/' android/src/Main.java > "$sources/Main.java"
fi
javac --release 8 -encoding UTF-8 -classpath "$jar" -d "$out/classes" "$sources"/*.java "$out/gen/br/app/madu/ciclo/R.java"
d8 --min-api 26 --lib "$jar" --output "$out/dex" "$out/classes/br/app/madu/ciclo/"*.class
(cd "$out/dex" && zip -q "$out/base.apk" classes.dex)
zipalign -f 4 "$out/base.apk" "$out/aligned.apk"
# Keep the personal signing key outside the source and APK. Reuse it for updates.
keys="${MADU_KEYS:-$PWD/../.madu-signing}"
umask 077
mkdir -p "$keys"
if [ ! -f "$keys/madu.p12" ]; then
  if [ ! -f "$keys/pass" ]; then openssl rand -hex 32 > "$keys/pass"; fi
  keytool -genkeypair -keystore "$keys/madu.p12" -storepass:file "$keys/pass" -alias madu -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Madu Local"
fi
apksigner sign --ks "$keys/madu.p12" --ks-pass "file:$keys/pass" --v4-signing-enabled false --out "$apk" "$out/aligned.apk"
apksigner verify --verbose "$apk"
echo "$apk"
