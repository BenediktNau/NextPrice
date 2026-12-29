#!/usr/bin/env bash
# Einmalig auf dem eigenen Rechner ausführen: erzeugt den Signaturschlüssel und legt ihn als
# GitHub-Secret ab. Braucht keytool (JDK), openssl und eine angemeldete gh-CLI.
# Schlüssel und Passwort sicher aufbewahren: Ohne sie nimmt die App keine Updates mehr an.
set -euo pipefail
umask 077

REPO="${REPO:-BenediktNau/NextPrice}"
OUT="${1:-$HOME/nextprice-release.jks}"
if [ -e "$OUT" ]; then
  echo "$OUT gibt es schon, breche ab." >&2
  exit 1
fi

export PASS="$(openssl rand -hex 24)"
keytool -genkeypair -keystore "$OUT" -storetype PKCS12 -alias nextprice \
  -keyalg RSA -keysize 4096 -validity 36500 -dname "CN=NextPrice" -storepass:env PASS
printf '%s' "$PASS" > "$OUT.password"
base64 < "$OUT" | tr -d '\n' | gh secret set NEXTPRICE_KEYSTORE_BASE64 --repo "$REPO"
printf '%s' "$PASS" | gh secret set NEXTPRICE_KEYSTORE_PASSWORD --repo "$REPO"
echo "Fertig. Schlüssel: $OUT, Passwort: $OUT.password"
