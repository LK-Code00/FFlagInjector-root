#!/data/data/com.termux/files/usr/bin/bash
set -e

cd "$(dirname "$0")"
ANDROID_JAR=/data/data/com.termux/files/home/android-build/android-35/android.jar
SHIZUKU_LIBS=(
  libs/shizuku-api.jar
  libs/shizuku-provider.jar
  libs/shizuku-aidl-13.1.5.jar
  libs/shizuku-shared-13.1.5.jar
)

rm -rf build
mkdir -p build/gen build/classes build/dex

echo "[1/7] aapt2 compile"
aapt2 compile --dir res -o build/res.zip

echo "[2/7] aapt2 link"
aapt2 link -o build/app-unsigned.apk \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --java build/gen \
  --min-sdk-version 26 \
  --target-sdk-version 34 \
  --version-code 8 \
  --version-name 3.1 \
  build/res.zip

echo "[3/7] javac"
javac -source 8 -target 8 \
  -classpath "$ANDROID_JAR:$(IFS=:; echo "${SHIZUKU_LIBS[*]}")" \
  -d build/classes \
  $(find build/gen src -name '*.java')

echo "[4/7] d8"
find build/classes -name '*.class' > build/classes.list
d8 --lib "$ANDROID_JAR" --min-api 26 --output build/dex \
  $(cat build/classes.list) "${SHIZUKU_LIBS[@]}"

echo "[5/7] add classes.dex"
(cd build/dex && zip -u ../app-unsigned.apk classes.dex)

echo "[6/7] keystore"
if [ ! -f keystore.jks ]; then
  keytool -genkeypair -keystore keystore.jks -alias fflag -keyalg RSA \
    -keysize 2048 -validity 10000 \
    -storepass fflag123 -keypass fflag123 \
    -dname "CN=FFlag Injector, OU=Local, O=Local, L=Local, ST=Local, C=BR"
fi

echo "[7/7] apksigner"
apksigner sign --ks keystore.jks --ks-pass pass:fflag123 --key-pass pass:fflag123 \
  --out build/FFlagInjector.apk build/app-unsigned.apk

apksigner verify --verbose build/FFlagInjector.apk
ls -lh build/FFlagInjector.apk
