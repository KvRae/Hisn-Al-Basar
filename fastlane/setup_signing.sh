#!/usr/bin/env bash
# Makes the signing key of Hisn Al-Basar once, and gives it to GitHub. Run it in a terminal of your own:
#   bash fastlane/setup_signing.sh
# The password is typed by you. It is never shown, saved or put on a command line.
set -euo pipefail

key="${HISN_KEY_FILE:-$HOME/hisn-release.jks}"
repo="KvRae/Hisn-Al-Basar"

command -v keytool >/dev/null || { echo "keytool is missing. It comes with Java."; exit 1; }
gh auth status >/dev/null 2>&1 || { echo "Sign in to GitHub first: gh auth login"; exit 1; }

if [ -e "$key" ]; then
  echo "$key is there already, so no new key is made. Its password is needed to give it to GitHub."
  read -rsp "Password of the key: " HISN_PW; echo
else
  echo "Choose a long password and save it in your password manager BEFORE you type it here."
  read -rsp "New password (12 characters or more): " HISN_PW; echo
  [ "${#HISN_PW}" -ge 12 ] || { echo "Too short. Nothing was made."; exit 1; }
  read -rsp "The same again: " again; echo
  [ "$HISN_PW" = "$again" ] || { echo "They differ. Nothing was made."; exit 1; }
fi
export HISN_PW

if [ ! -e "$key" ]; then
  (umask 077; keytool -genkeypair -keystore "$key" -storetype PKCS12 -alias hisn -keyalg RSA -keysize 4096 \
    -validity 10000 -dname "CN=Hisn Al-Basar" -storepass:env HISN_PW)
fi
keytool -list -keystore "$key" -alias hisn -storepass:env HISN_PW >/dev/null 2>&1 ||
  { echo "The key can't be opened with this password. GitHub got nothing."; exit 1; }

base64 -w0 "$key" | gh secret set HISN_KEYSTORE_BASE64 --repo "$repo"
printf %s "$HISN_PW" | gh secret set HISN_KEYSTORE_PASSWORD --repo "$repo"
printf %s hisn | gh secret set HISN_KEY_ALIAS --repo "$repo"
printf %s "$HISN_PW" | gh secret set HISN_KEY_PASSWORD --repo "$repo"

echo
echo "Done. The key is $key"
echo "Now copy that file to two places outside this computer. If it or its password is lost,"
echo "nobody who has the app can ever get an update. GitHub's copy can't be read back."
