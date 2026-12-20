#!/usr/bin/env bash
set -u
cd "$(dirname "$0")/.." || exit 1
base=${BASE_URL:-http://localhost:8080}
ok=0
fail=0
for service in speakers talks notify; do
    code=$(curl -s -o /dev/null --max-time 5 -w '%{http_code}' "$base/health/$service")
    if [[ $code == 200 ]]; then
        echo "[OK] $service отвечает $code"
        ok=$((ok + 1))
    else
        echo "[FAIL] $service отвечает $code"
        fail=$((fail + 1))
    fi
done
errors=$(docker compose logs --no-color 2>/dev/null | grep -c ' ERROR ')
echo "Строк с ERROR в логах: $errors"
echo "Итого: OK=$ok, FAIL=$fail"
exit "$fail"
