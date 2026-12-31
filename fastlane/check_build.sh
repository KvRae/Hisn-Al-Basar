#!/usr/bin/env bash
# Checks a built APK or AAB before it goes out.
#   fastlane/check_build.sh store|direct FILE [--unsigned-ok]
set -euo pipefail

channel=${1:?store or direct}
file=${2:?path of an APK or AAB}
unsigned_ok=${3:-}
root=$(cd "$(dirname "$0")/.." && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

fail() { echo "FAILED ($channel, $(basename "$file")): $1" >&2; exit 1; }
property() { sed -n "s/^$1=//p" "$root/version.properties" | tr -d '[:space:]'; }

[[ $channel == store || $channel == direct ]] || fail "the channel must be store or direct"
[[ -f $file ]] || fail "there is no such file"

sdk=${ANDROID_HOME:-$(sed -n 's/^sdk\.dir=//p' "$root/local.properties" 2>/dev/null || true)}
tools=$(find "$sdk/build-tools" -mindepth 1 -maxdepth 1 -type d 2>/dev/null | sort -V | tail -1)
[[ -n $tools ]] || fail "the Android build tools weren't found; set ANDROID_HOME"

# Everything the checks look at, as text.
case $file in
  *.apk)
    "$tools/aapt2" dump badging "$file" > "$work/badging"
    "$tools/aapt2" dump xmltree --file AndroidManifest.xml "$file" > "$work/manifest"
    unzip -qo "$file" 'classes*.dex' -d "$work/dex"
    grep -q "^package: name='com.kvrae.hisn' versionCode='$(property VERSION_CODE)' versionName='$(property VERSION_NAME)'" \
      "$work/badging" || fail "the package or version isn't the one in version.properties: $(head -1 "$work/badging")"
    if grep -qE '^(application-debuggable|testOnly)' "$work/badging"; then fail "it is a test build"; fi
    ;;
  *.aab)
    unzip -qo "$file" 'base/dex/*' base/manifest/AndroidManifest.xml -d "$work"
    mv "$work/base/dex" "$work/dex"
    mv "$work/base/manifest/AndroidManifest.xml" "$work/manifest"
    ;;
  *) fail "it is neither an APK nor an AAB" ;;
esac

# Names of Android's own and of Google's classes stay readable after R8.
found() { grep -aqE "$1" "$work/manifest" || cat "$work"/dex/classes*.dex | grep -aE "$2" > /dev/null; }

if found 'com\.google\.(android\.(gms|play)|firebase)\.' 'com[/.]google[/.](android[/.](gms|play)|firebase)[/.]'; then
  fail "it holds Google libraries"
fi
unzip -Z1 "$file" > "$work/names"
if grep -iE '(^|/)lib/.*(gms|firebase)[^/]*\.so$' "$work/names"; then fail "it holds native Google libraries"; fi

# Hisn sees the screen, so it must not be able to send anything. Users are told so.
for permission in INTERNET ACCESS_NETWORK_STATE REQUEST_INSTALL_PACKAGES; do
  if grep -aqE "android\.permission\.$permission([^A-Z_]|\$)" "$work/manifest"; then fail "it has the permission $permission"; fi
done
# Proves that this check can read the permissions.
grep -aqE 'android\.permission\.POST_NOTIFICATIONS([^A-Z_]|$)' "$work/manifest" || fail "its permissions can't be read"

if [[ $channel == store ]]; then
  if found 'DEVICE_ADMIN|device_admin|com\.kvrae\.hisn\.lock\.' 'android/app/admin/|com/kvrae/hisn/lock/'; then
    fail "it holds the strong lock"
  fi
  if grep -aq 'WRITE_SECURE_SETTINGS' "$work/manifest"; then fail "it asks to change protected settings"; fi
else
  # Also proves that the check for the store build can find what it looks for.
  grep -aq 'BIND_DEVICE_ADMIN' "$work/manifest" || fail "the strong lock is missing from the manifest"
  grep -aq 'WRITE_SECURE_SETTINGS' "$work/manifest" || fail "it can't come back by itself after a banking break"
  cat "$work"/dex/classes*.dex | grep -a 'android/app/admin/' > /dev/null || fail "the strong lock is missing from the code"
fi

signer=
case $file in
  *.apk)
    if "$tools/apksigner" verify --print-certs "$file" > "$work/signer" 2>&1; then signer=$work/signer; fi ;;
  *.aab)
    # jarsigner also succeeds for a file without a signature.
    jarsigner -J-Duser.language=en -verify "$file" > "$work/jar" 2>&1 || fail "the signature is broken"
    if grep -q '^jar verified' "$work/jar"; then
      keytool -J-Duser.language=en -printcert -jarfile "$file" > "$work/signer"
      signer=$work/signer
    fi ;;
esac

if [[ -n $signer ]]; then
  if grep -q 'CN=Android Debug' "$signer"; then fail "it is signed with the debug key"; fi
  grep -iE 'SHA-?256( digest)?:' "$signer" | head -1
elif [[ $unsigned_ok == --unsigned-ok ]]; then
  echo "Not signed, which was allowed"
else
  fail "it isn't signed"
fi

echo "OK ($channel): $(basename "$file")"
