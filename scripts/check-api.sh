#!/usr/bin/env bash
# Calisan API'yi gercek HTTP istekleriyle kontrol eder.
# Kullanim: [API_LOG=gunluk-dosyasi] scripts/check-api.sh [adres]
# API_LOG verilirse reddedilen parolanin gunluge yazilip yazilmadigi da kontrol edilir.
set -uo pipefail

BASE="${1:-http://localhost:8080}"
SUFFIX="$(date +%s)"
AYSE="ayse_$SUFFIX"
MEHMET="mehmet_$SUFFIX"
PASSWORD="$(openssl rand -hex 12)"
APPOINTMENT='{"startsAt":"2030-01-15T09:00:00Z","reason":"Kontrol"}'
total=0
failures=0

check() {
    local name="$1" expected="$2" actual="$3" result="GECTI"
    total=$((total + 1))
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

search_total() {
    curl -s -G -H "Authorization: Bearer $1" --data-urlencode "q=$2" "$BASE/api/appointments" \
        | sed -nE 's/.*"totalItems":([0-9]+).*/\1/p'
}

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
check "liste: sahibi kendi kayitlarini gorur" 2 "$(search_total "$ayse_token" "")"
check "liste: baskasinin kayitlari gorunmez" 0 "$(search_total "$mehmet_token" "")"
check "liste: token olmadan" 401 "$(status "$BASE/api/appointments")"
check "liste: sayfa boyutu siniri" 400 "$(read_as "$ayse_token" "/api/appointments?size=1000")"
check "arama: SQL injection denemesi 1" 0 "$(search_total "$mehmet_token" "' or 1=1 --")"
check "arama: SQL injection denemesi 2" 0 "$(search_total "$mehmet_token" "') or 1=1 --")"

ROLE_USER_NAME="rol_$SUFFIX"
check "yonetici: kayitta rol gonderme" 201 "$(post /api/users \
    "{\"username\":\"$ROLE_USER_NAME\",\"password\":\"$PASSWORD\",\"role\":\"ADMIN\"}")"
check "yonetici: gonderilen rol gecersiz" 403 "$(read_as "$(token "$ROLE_USER_NAME")" /api/admin/users)"
check "yonetici: normal kullanici giremez" 403 "$(read_as "$ayse_token" /api/admin/users)"
check "yonetici: token olmadan" 401 "$(status "$BASE/api/admin/users")"

for _ in 1 2 3 4 5; do
    post /api/auth/login "$(credentials "$MEHMET" "yanlis-parola-1")" > /dev/null
done
check "sinir: 5 hatadan sonra giris kapali" 429 \
    "$(post /api/auth/login "$(credentials "$MEHMET" "$PASSWORD")")"
check "sinir: baska kullanici etkilenmez" 200 \
    "$(post /api/auth/login "$(credentials "$AYSE" "$PASSWORD")")"

internal_details="$(curl -s -H "Authorization: Bearer $ayse_token" "$BASE/api/appointments/gecersiz" \
    | grep -ciE 'exception|org\.springframework|stacktrace')"
check "ayar: hata yaniti ic ayrinti icermez" 0 "$internal_details"
cors_headers="$(curl -s -D - -o /dev/null -H "Origin: https://ornek.invalid" \
    -H "Authorization: Bearer $ayse_token" "$BASE/api/appointments" \
    | grep -ci '^access-control-allow-origin')"
check "ayar: yabanci kaynaga CORS izni yok" 0 "$cors_headers"
check "envanter: eski surum kapali" 401 "$(status "$BASE/api/v0/appointments")"

if [ -n "${API_LOG:-}" ]; then
    rejected_password="s$(openssl rand -hex 4)"
    post /api/users "$(credentials "gunluk_$SUFFIX" "$rejected_password")" > /dev/null
    sleep 1
    check "gunluk: reddedilen parola yazilmaz" 0 "$(grep -cF "$rejected_password" "$API_LOG")"
fi

echo
if [ "$failures" -eq 0 ]; then
    echo "SONUC: $total kontrolun hepsi gecti"
else
    echo "SONUC: $total kontrolden $failures tanesi kaldi"
    exit 1
fi
