#!/usr/bin/env bash
# Asks for everything a release needs and gives it to GitHub. docs/RELEASING.md says where each value comes from.
#
#   tools/release_setup.sh            asks for what is missing; Enter skips
#   tools/release_setup.sh --status   only shows what is set
#   tools/release_setup.sh NAME       asks for one again, for example HISN_WEBSITE_TOKEN
#
# Run it in your own terminal. What you type isn't shown, printed or saved on this computer.
set -euo pipefail

REPO=KvRae/Hisn-Al-Basar
WEBSITE=KvRae/hisn-al-basar-website
KEYSTORE=${HISN_KEYSTORE:-$HOME/hisn-release.jks}
KEY=(HISN_KEYSTORE_BASE64 HISN_KEYSTORE_PASSWORD HISN_KEY_ALIAS HISN_KEY_PASSWORD)

say() { printf '%s\n' "$@"; }
fail() { say "PROBLEM: $*" >&2; exit 1; }

# Where a secret belongs: only the upload to a store may read that store's secret, after an approval.
place() {
  case $1 in
    HUAWEI_*) echo huawei-appgallery ;;
    GOOGLE_*) echo google-play ;;
  esac
}

load() {
  repository=$(gh secret list --repo "$REPO" --json name --jq '.[].name')
  huawei=$(gh secret list --repo "$REPO" --env huawei-appgallery --json name --jq '.[].name')
  google=$(gh secret list --repo "$REPO" --env google-play --json name --jq '.[].name')
}

has() {
  local names=$repository
  case $(place "$1") in huawei-appgallery) names=$huawei ;; google-play) names=$google ;; esac
  grep -qx "$1" <<< "$names"
}

# The value comes from standard input, so it never shows up in the list of running programs.
give() {
  local where=(--repo "$REPO") environment
  environment=$(place "$1")
  [ -z "$environment" ] || where+=(--env "$environment")
  gh secret set "$1" "${where[@]}" > /dev/null
  say "  $1 is set."
}

ask() { # ask VARIABLE "question"
  local value
  read -rsp "$2: " value < /dev/tty || true
  echo > /dev/tty
  printf -v "$1" '%s' "$value"
}

status() {
  local name mark
  for name in "${KEY[@]}" HISN_WEBSITE_TOKEN HUAWEI_CLIENT_ID HUAWEI_CLIENT_SECRET GOOGLE_PLAY_KEY_JSON; do
    if has "$name"; then mark="set    "; else mark="MISSING"; fi
    say "  $mark  $name  ($(place "$name" | grep . || echo repository))"
  done
}

signing_key() {
  local again
  say "" "Signing key: $KEYSTORE"
  if [ -e "$KEYSTORE" ]; then
    ask PASSWORD "Its password (Enter skips)"
    [ -n "$PASSWORD" ] || return 0
  else
    say "It doesn't exist yet, so it is made now. Take a long password from a password manager:" \
      "at least 12 characters, only English letters, digits and signs such as - _ . ! #"
    ask PASSWORD "New password (Enter skips)"
    [ -n "$PASSWORD" ] || return 0
    [ ${#PASSWORD} -ge 12 ] || fail "Take at least 12 characters."
    # Java's keytool refuses anything else, such as é, € or Arabic letters.
    if LC_ALL=C grep -q '[^ -~]' <<< "$PASSWORD"; then
      fail "The password has a character that keytool can't use, such as é, € or an Arabic letter. Nothing was made."
    fi
    ask again "The same password again"
    [ "$PASSWORD" = "$again" ] || fail "The two passwords differ. Nothing was made."
    (umask 077 && PASSWORD=$PASSWORD keytool -genkeypair -keystore "$KEYSTORE" -storetype PKCS12 -alias hisn \
      -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Hisn Al-Basar" -storepass:env PASSWORD 2> /dev/null) ||
      fail "The key couldn't be made."
    say "  Made. BACK UP this file and its password in two places that aren't this computer." \
      "  Without them, nobody who has the app can ever get an update."
  fi
  PASSWORD=$PASSWORD keytool -list -keystore "$KEYSTORE" -alias hisn -storepass:env PASSWORD > /dev/null 2>&1 ||
    fail "The password is wrong, or the file holds no key named hisn. Nothing was sent."
  base64 -w0 "$KEYSTORE" | give HISN_KEYSTORE_BASE64
  printf %s "$PASSWORD" | give HISN_KEYSTORE_PASSWORD
  printf %s hisn | give HISN_KEY_ALIAS
  printf %s "$PASSWORD" | give HISN_KEY_PASSWORD
}

website_token() {
  local token answer
  say "" "Token for $WEBSITE: https://github.com/settings/personal-access-tokens/new" \
    "Resource owner KvRae > Only select repositories > hisn-al-basar-website >" \
    "Repository permissions > Contents > Read and write. Copy it at once: GitHub shows it only one time."
  ask token "Token (Enter skips)"
  [ -n "$token" ] || return 0
  token=${token//[[:space:]]/}
  # Writes the text for a release and publishes nothing, but GitHub asks for the same right.
  if ! answer=$(GH_TOKEN=$token gh api -X POST "repos/$WEBSITE/releases/generate-notes" -f tag_name=v0.0.0 \
    -f target_commitish=main 2>&1); then
    case $answer in
      *"HTTP 401"*) fail "GitHub doesn't know this token. It was cut off, mistyped, deleted, or has expired." \
        "It has ${#token} characters and should begin with github_pat_. Copy it again, or make a new one." ;;
      *"HTTP 403"* | *"HTTP 404"*) fail "The token is real, but may not write to $WEBSITE. Open it at" \
        "https://github.com/settings/personal-access-tokens and check: owner KvRae, Only select repositories >" \
        "hisn-al-basar-website, Repository permissions > Contents > Read and write." ;;
      *) fail "GitHub answered: $(tail -n 1 <<< "$answer")" ;;
    esac
  fi
  printf %s "$token" | give HISN_WEBSITE_TOKEN
}

huawei_client() {
  local id secret answer
  say "" "Huawei: AppGallery Connect > Users and permissions > API key > Connect API > API client"
  ask id "Client ID (Enter skips)"
  [ -n "$id" ] || return 0
  ask secret "Key"
  id=${id//[[:space:]]/} secret=${secret//[[:space:]]/}
  answer=$(ID=$id SECRET=$secret python3 -c 'import json, os
print(json.dumps({"grant_type": "client_credentials", "client_id": os.environ["ID"], "client_secret": os.environ["SECRET"]}))' |
    curl -sS -m 30 -H "Content-Type: application/json" --data-binary @- \
      https://connect-api.cloud.huawei.com/api/oauth2/v1/token 2>&1) || true
  case $answer in
    *'"access_token"'*) ;;
    *"invalid client id"*) fail "Huawei doesn't know this client ID (${#id} characters). It must come from the table on the tab" \
      "API client, not from Project settings, OAuth 2.0 or agconnect-services.json. Nothing was kept." ;;
    *"client id or secret error"*) fail "The client ID looks right, but it and the key don't belong together, or this isn't an API client." \
      "Copy both from the same row of the tab API client (the key has ${#secret} characters here). Nothing was kept." ;;
    *) fail "Huawei answered: ${answer:-nothing}. Nothing was kept." ;;
  esac
  printf %s "$id" | give HUAWEI_CLIENT_ID
  printf %s "$secret" | give HUAWEI_CLIENT_SECRET
}

google_key() {
  local file
  say "" "Google Play, once you have a developer account: the JSON file of the service account"
  read -rp "Path of the file (Enter skips): " file < /dev/tty || true
  [ -n "$file" ] || return 0
  file=${file/#\~/$HOME}
  python3 -c 'import json, sys
assert json.load(open(sys.argv[1]))["type"] == "service_account"' "$file" 2> /dev/null ||
    fail "This isn't the key of a service account. Nothing was sent."
  give GOOGLE_PLAY_KEY_JSON < "$file"
  say "  Now delete $file from this computer."
}

for tool in gh keytool python3 curl base64; do command -v "$tool" > /dev/null || fail "$tool is missing."; done
gh auth status > /dev/null 2>&1 || fail "Sign in first: gh auth login"
load

wanted=${1:-}
if [ "$wanted" != --status ]; then
  case $wanted in
    "" | HISN_KEY* | HISN_WEBSITE_TOKEN | HUAWEI_CLIENT* | GOOGLE_PLAY_KEY_JSON) ;;
    *) fail "Unknown: $wanted" ;;
  esac
  # True if this one was asked for, or if nothing was and one of the names is missing.
  due() {
    local name
    for name in "$@"; do
      if [ -n "$wanted" ]; then
        [ "$name" != "$wanted" ] || return 0
      elif ! has "$name"; then
        return 0
      fi
    done
    return 1
  }
  if due "${KEY[@]}"; then signing_key; fi
  if due HISN_WEBSITE_TOKEN; then website_token; fi
  if due HUAWEI_CLIENT_ID HUAWEI_CLIENT_SECRET; then huawei_client; fi
  if due GOOGLE_PLAY_KEY_JSON; then google_key; fi
  load
fi

say "" "Secrets of $REPO:"
status
