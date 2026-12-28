#!/usr/bin/env bash
# Calisan API'yi gercek HTTP istekleriyle kontrol eder.
# Kullanim: scripts/check-api.sh [adres]
set -uo pipefail

BASE="${1:-http://localhost:8080}"
SUFFIX="$(date +%s)"
AYSE="ayse_$SUFFIX"
MEHMET="mehmet_$SUFFIX"
PASSWORD="$(openssl rand -hex 12)"
APPOINTMENT='{"startsAt":"2030-01-15T09:00:00Z","reason":"Kontrol"}'
failures=0

check() {
    local name="$1" expected="$2" actual="$3" result="GECTI"
    if [ "$expected" != "$actual" ]; then
        result="KALDI"
        failures=$((failures + 1))
    fi
    printf '%-6s %-42s beklenen %s, gelen %s\n' "$result" "$name" "$expected" "$actual"
}

status() { curl -s -o /dev/null -w '%{http_code}' "$@"; }

post() {
    local path="$1" body="$2"
    shift 2
    status -X POST -H 'Content-Type: application/json' -d "$body" "$@" "$BASE$path"
}

credentials() { printf '{"username":"%s","password":"%s"}' "$1" "$2"; }

token() {
    curl -s -H 'Content-Type: application/json' -d "$(credentials "$1" "$PASSWORD")" \
        "$BASE/api/auth/login" | sed -nE 's/.*"accessToken":"([^"]+)".*/\1/p'
}

create() {
    curl -s -D - -o /dev/null -H "Authorization: Bearer $1" \
        -H 'Content-Type: application/json' -d "$2" "$BASE/api/appointments" \
        | tr -d '\r' | awk 'tolower($1) == "location:" { print $2 }'
}

read_as() { status -H "Authorization: Bearer $1" "$BASE$2"; }

check "kayit: ayse" 201 "$(post /api/users "$(credentials "$AYSE" "$PASSWORD")")"
check "kayit: mehmet" 201 "$(post /api/users "$(credentials "$MEHMET" "$PASSWORD")")"
check "kayit: alinmis kullanici adi" 409 "$(post /api/users "$(credentials "$AYSE" "$PASSWORD")")"
check "kayit: kisa parola" 400 "$(post /api/users "$(credentials "kisa_$SUFFIX" "kisa")")"
check "kayit: bozuk JSON" 400 "$(post /api/users '{bozuk')"
check "giris: yanlis parola" 401 "$(post /api/auth/login "$(credentials "$AYSE" "yanlis-parola-1")")"

ayse_token="$(token "$AYSE")"
mehmet_token="$(token "$MEHMET")"
if [ -z "$ayse_token" ] || [ -z "$mehmet_token" ]; then
    echo "KALDI  giris: token alinamadi, kalan kontroller atlandi"
    exit 1
fi

appointment="$(create "$ayse_token" "$APPOINTMENT")"
forged_owner="$(create "$ayse_token" "{\"ownerUsername\":\"$MEHMET\",${APPOINTMENT#\{}")"
if [ -z "$appointment" ] || [ -z "$forged_owner" ]; then
    echo "KALDI  randevu olusturulamadi, kalan kontroller atlandi"
    exit 1
fi

signature="${ayse_token##*.}"
first=A
[ "${signature:0:1}" = A ] && first=B
tampered="${ayse_token%.*}.$first${signature:1}"

check "randevu: sahibi okur" 200 "$(read_as "$ayse_token" "$appointment")"
check "randevu: baskasi okuyamaz" 404 "$(read_as "$mehmet_token" "$appointment")"
check "randevu: istemci sahibi secemez" 404 "$(read_as "$mehmet_token" "$forged_owner")"
check "randevu: token olmadan okuma" 401 "$(status "$BASE$appointment")"
check "randevu: imzasi degistirilmis token" 401 "$(read_as "$tampered" "$appointment")"
check "randevu: gecmis tarih" 400 "$(post /api/appointments \
    '{"startsAt":"2020-01-15T09:00:00Z","reason":"Kontrol"}' -H "Authorization: Bearer $ayse_token")"

echo
if [ "$failures" -eq 0 ]; then
    echo "SONUC: 12 kontrolun hepsi gecti"
else
    echo "SONUC: $failures kontrol kaldi"
    exit 1
fi
