#!/usr/bin/env bash
# Сквозной тест работает только со своими записями. Нужны curl и jq.
set -euo pipefail
api=${BASE_URL:-http://localhost:8080}/api
speaker=''
talk=''
cleanup() {
    if [[ -n $talk ]]; then curl -s -X DELETE "$api/talks/$talk" >/dev/null; fi
    if [[ -n $speaker ]]; then curl -s -X DELETE "$api/speakers/$speaker" >/dev/null; fi
}
trap cleanup EXIT
speaker=$(curl -fsS --json '{"fullName":"Тест API","phone":"100"}' "$api/speakers" | jq -er .id)
curl -fsS -X PUT --json '{"fullName":"Тест API","phone":"101"}' "$api/speakers/$speaker" | jq -e '.phone=="101"'
data=$(jq -nc --argjson id "$speaker" '{speakerId:$id,title:"Тест CI",section:"DevOps",minutes:20,approved:false}')
talk=$(curl -fsS --json "$data" "$api/talks" | jq -er .id)
curl -fsS "$api/notifications" | jq -e --arg msg "Доклад #$talk: Тест CI" 'any(.[]; contains($msg))'
curl -fsS -X PUT --json "$(jq '.approved=true' <<<"$data")" "$api/talks/$talk" | jq -e '.approved'
for expected in MISS HIT; do
    header=$(curl -fsS -D - -o /dev/null "$api/talks" | tr -d '\r')
    grep -i "^X-Cache: $expected$" <<<"$header"
done
sleep 1
[[ $(curl -s -o /dev/null -w '%{http_code}' -X DELETE "$api/speakers/$speaker") == 409 ]]
[[ $(curl -s -o /dev/null -w '%{http_code}' -X DELETE "$api/talks/$talk") == 204 ]]
[[ $(curl -s -o /dev/null -w '%{http_code}' "$api/talks/$talk") == 404 ]]
talk=''
curl -fsS -X DELETE "$api/speakers/$speaker"
speaker=''
[[ $(curl -s -o /dev/null -w '%{http_code}' --json "$data" "$api/talks") == 400 ]]
echo "CRUD, проверка спикера, уведомление и кэш работают"
