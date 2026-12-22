#!/usr/bin/env bash
# Builds the Android app (build/ali-kerem-oyun.apk) from ../index.html.
# Needs: javac, aapt2, dalvik-exchange (dx), zipalign, apksigner and an android.jar of API 23 or later.
# On Ubuntu: apt install aapt zipalign apksigner android-sdk-platform-23 dalvik-exchange default-jdk
# WITH_PHOTO=1 also packs ../face.jpg (the driver's photo) into the app.
# The signing key is kept outside the repository (KEYSTORE, default ~/.android/ali-kerem-oyun.jks);
# a new key is made when none exists, and phones then need the old app removed before an update.
set -euo pipefail
cd "$(dirname "$0")"
ANDROID_JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
KEYSTORE=${KEYSTORE:-$HOME/.android/ali-kerem-oyun.jks}
VERSION_CODE=${VERSION_CODE:-$(git rev-list --count HEAD 2>/dev/null || echo 1)}
B=build
rm -rf "$B"; mkdir -p "$B/assets" "$B/classes"

python3 tools/prep.py ../index.html "$B/assets/index.html"
cp -r fonts "$B/assets/fonts"
if [ "${WITH_PHOTO:-0}" = 1 ]; then cp ../face.jpg "$B/assets/face.jpg"; fi

aapt2 compile --dir res -o "$B/res.zip"
aapt2 link -I "$ANDROID_JAR" --manifest AndroidManifest.xml \
  --min-sdk-version 21 --target-sdk-version 34 \
  --version-code "$VERSION_CODE" --version-name "1.$VERSION_CODE" \
  -A "$B/assets" -o "$B/unsigned.apk" "$B/res.zip"

javac -nowarn -Xlint:-options -source 8 -target 8 -bootclasspath "$ANDROID_JAR" -d "$B/classes" \
  $(find src -name '*.java')
dalvik-exchange --dex --min-sdk-version=21 --output="$B/classes.dex" "$B/classes"
(cd "$B" && zip -q -X unsigned.apk classes.dex)
zipalign -f -p 4 "$B/unsigned.apk" "$B/aligned.apk"

if [ ! -f "$KEYSTORE" ]; then
  mkdir -p "$(dirname "$KEYSTORE")"
  head -c 18 /dev/urandom | base64 | tr -d '/+=' > "$KEYSTORE.pass"
  chmod 600 "$KEYSTORE.pass"
  keytool -genkeypair -keystore "$KEYSTORE" -storepass:file "$KEYSTORE.pass" -alias oyun \
    -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Ali Kerem Oyun" >/dev/null 2>&1
fi
apksigner sign --ks "$KEYSTORE" --ks-pass "file:$KEYSTORE.pass" --ks-key-alias oyun \
  --out "$B/ali-kerem-oyun.apk" "$B/aligned.apk"
apksigner verify "$B/ali-kerem-oyun.apk"
echo "Built $B/ali-kerem-oyun.apk (version 1.$VERSION_CODE)"
