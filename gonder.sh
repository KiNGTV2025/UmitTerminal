#!/usr/bin/env bash
# Projeyi GitHub'a gönderir; APK'yı GitHub Actions derler. Termux içinde çalıştırın.
set -e
cd "$(dirname "$(readlink -f "$0")")"
command -v git >/dev/null || pkg install -y git
command -v gh >/dev/null || pkg install -y gh
gh auth status >/dev/null 2>&1 || gh auth login -h github.com -p https -w -s workflow
# .github/workflows dosyasını göndermek için "workflow" izni gerekir
gh auth status 2>&1 | grep -q "workflow" || gh auth refresh -h github.com -s workflow
gh auth setup-git
KULLANICI="$(gh api user -q .login)"

[ -d .git ] || git init -q
git rm -q --cached --ignore-unmatch app/testkey_untrusted.jks
git add -A
git diff --cached --quiet || git -c user.name="$KULLANICI" \
  -c user.email="$KULLANICI@users.noreply.github.com" commit -qm "ÜmitTerminal"
git branch -M main

git remote get-url origin >/dev/null 2>&1 || {
  echo "Herkese açık 'UmitTerminal' deposu oluşturuluyor..."
  gh repo create UmitTerminal --public --source=. --remote=origin
}

# İmza anahtarı depoya girmez, GitHub Secrets'a yüklenir
INDIRILEN="$HOME/storage/downloads"
JKS="$(ls -t "$INDIRILEN"/umitlauncher*.jks 2>/dev/null | head -1 || true)"
BILGI="$(ls -t "$INDIRILEN"/umitlauncher_anahtar_bilgisi*.txt 2>/dev/null | head -1 || true)"
if [ -n "$JKS" ] && [ -n "$BILGI" ]; then
  base64 "$JKS" | gh secret set UMIT_KEYSTORE_B64 -R "$KULLANICI/UmitTerminal"
  sed -n 's/^Sifre[^:]*: *//p' "$BILGI" | tr -d '\r\n' | gh secret set UMIT_STORE_PASSWORD -R "$KULLANICI/UmitTerminal"
elif ! gh secret list -R "$KULLANICI/UmitTerminal" | grep -q UMIT_KEYSTORE_B64; then
  echo "Anahtar bulunamadı: .jks ve bilgi .txt dosyasını İndirilenler klasörüne koyun."
  exit 1
fi

git push -u origin main

echo
echo "Derleme başladı: https://github.com/$KULLANICI/UmitTerminal/actions"
echo "Bitince APK:     https://github.com/$KULLANICI/UmitTerminal/releases"
