#!/usr/bin/env bash
# Resmi Termux eklentilerini indirir, ÜmitTerminal'e uyarlar ve aynı anahtarla imzalar.
# GitHub Actions içinde çalışır. Kullanım: eklentiler.sh CIKIS_KLASORU
set -euo pipefail
: "${UMIT_KEYSTORE:?}" "${UMIT_STORE_PASSWORD:?}" "${ANDROID_HOME:?}" "${GH_TOKEN:?}"
ARACLAR="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$1"
CIKIS="$(cd "$1" && pwd)"
BT="$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)"
IS="$(mktemp -d)"
cd "$IS"
gh release download v2.11.1 -R iBotPeaches/Apktool -p 'apktool_2.11.1.jar'

for satir in "api termux/termux-api v0.50.1 Api" \
             "boot termux/termux-boot v0.8.1 Boot" \
             "widget termux/termux-widget v0.13.0 Widget"; do
  read -r ad depo surum isim <<< "$satir"
  gh release download "$surum" -R "$depo" -p '*.apk' -D "indir-$ad"
  apkler=("indir-$ad"/*.apk)
  [ "${#apkler[@]}" = 1 ] || { echo "$depo: tek APK bekleniyordu: ${apkler[*]}"; exit 1; }
  java -jar apktool_2.11.1.jar d -q -o "$ad" "${apkler[0]}"
  python3 "$ARACLAR/umit_eklenti.py" "$ad" "$ad"
  java -jar apktool_2.11.1.jar b -q -o "$ad.apk" "$ad"
  "$BT/zipalign" -p -f 4 "$ad.apk" "$ad-hizali.apk"
  "$BT/apksigner" sign --ks "$UMIT_KEYSTORE" --ks-key-alias umitlauncher \
    --ks-pass env:UMIT_STORE_PASSWORD --key-pass env:UMIT_STORE_PASSWORD \
    --out "$CIKIS/UmitTerminal_$isim.apk" "$ad-hizali.apk"
done
rm -f "$CIKIS"/*.idsig
