#!/usr/bin/env bash
# Runs a real transfer through the gateway. Needs curl, jq and a running "docker compose up".
set -euo pipefail

API=${API:-http://localhost:8080/api/v1}
RUN=$(date +%s)

call() { # method path [body] [extra curl arguments]
  local method=$1 path=$2 body=${3:-}
  shift; shift; shift || true
  curl -sS --fail-with-body -X "$method" "$API$path" -H "Authorization: Bearer ${TOKEN:-}" \
    -H 'Content-Type: application/json' ${body:+-d "$body"} "$@"
}

USER_JSON="{\"username\": \"user$RUN\", \"email\": \"user$RUN@example.com\", \"password\": \"smoke-test-password\"}"
for attempt in $(seq 60); do
  if curl -sf -o /dev/null -X POST "$API/auth/register" -H 'Content-Type: application/json' -d "$USER_JSON"; then break; fi
  [ "$attempt" = 60 ] && { echo "The gateway did not become ready" >&2; exit 1; }
  sleep 3
done
TOKEN=$(call POST /auth/login "$USER_JSON" | jq -r .token)

customer() { # last digit of the phone number
  call POST /customers "{\"firstName\": \"Test\", \"lastName\": \"User\", \"email\": \"c$1$RUN@example.com\", \"phone\": \"${RUN:1:9}$1\", \"address\": \"Kochi\"}" \
    --retry 20 --retry-delay 3 --retry-all-errors | jq -r .customerId
}
account() { # customer balance
  call POST /accounts "{\"customerId\": $1, \"accountType\": \"SAVINGS\", \"balance\": $2}" \
    --retry 20 --retry-delay 3 --retry-all-errors | jq -r .accountId
}
FROM=$(account "$(customer 1)" 100)
TO=$(account "$(customer 2)" 0)

BODY="{\"fromAccountId\": $FROM, \"toAccountId\": $TO, \"amount\": 40, \"transactionType\": \"TRANSFER\"}"
for _ in 1 2; do # sent twice with one key: the money must move once
  call POST /transactions "$BODY" -H "Idempotency-Key: smoke-$RUN" --retry 20 --retry-delay 3 --retry-all-errors > /dev/null
done

balance() { call GET "/accounts/$1" | jq -r '.balance | tonumber'; }
[ "$(balance "$FROM")" = 60 ] && [ "$(balance "$TO")" = 40 ] || { echo "Unexpected balances" >&2; exit 1; }
[ "$(curl -s -o /dev/null -w '%{http_code}' "$API/customers" -H "Authorization: Bearer $TOKEN")" = 403 ]
echo "Smoke test passed"
