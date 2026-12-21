#!/usr/bin/env bash
set -euo pipefail

CUSTOMER_BASE_URL="${CUSTOMER_BASE_URL:-http://localhost:8081}"
ACCOUNT_BASE_URL="${ACCOUNT_BASE_URL:-http://localhost:8082}"

for command_name in curl jq; do
  if ! command -v "$command_name" >/dev/null 2>&1; then
    printf 'Required command not found: %s\n' "$command_name" >&2
    exit 1
  fi
done

temporary_directory="$(mktemp -d)"
trap 'rm -rf "$temporary_directory"' EXIT

request() {
  local method="$1"
  local url="$2"
  local body="${3:-}"
  local idempotency_key="${4:-}"
  local curl_args=(-sS -X "$method" "$url" -o "$temporary_directory/body" -D "$temporary_directory/headers" -w '%{http_code}')

  if [[ -n "$body" ]]; then
    curl_args+=(-H 'Content-Type: application/json' --data "$body")
  fi
  if [[ -n "$idempotency_key" ]]; then
    curl_args+=(-H "Idempotency-Key: $idempotency_key")
  fi

  HTTP_STATUS="$(curl "${curl_args[@]}")"
  HTTP_BODY="$(cat "$temporary_directory/body")"
  HTTP_HEADERS="$(cat "$temporary_directory/headers")"
}

expect_status() {
  local expected="$1"
  if [[ "$HTTP_STATUS" != "$expected" ]]; then
    printf 'Expected HTTP %s, received %s\n%s\n' "$expected" "$HTTP_STATUS" "$HTTP_BODY" >&2
    exit 1
  fi
}

expect_location() {
  if ! grep -qi '^Location:' <<<"$HTTP_HEADERS"; then
    printf 'Expected a Location response header\n%s\n' "$HTTP_HEADERS" >&2
    exit 1
  fi
}

printf 'Checking service health...\n'
request GET "$CUSTOMER_BASE_URL/actuator/health"
expect_status 200
[[ "$(jq -r '.status' <<<"$HTTP_BODY")" == "UP" ]]
request GET "$ACCOUNT_BASE_URL/actuator/health"
expect_status 200
[[ "$(jq -r '.status' <<<"$HTTP_BODY")" == "UP" ]]

suffix="$(date +%s)-$RANDOM"
identification="SMOKE-${suffix}"
customer_body="$(jq -cn \
  --arg identification "$identification" \
  '{name:"Smoke Test Customer",gender:"OTHER",age:35,identification:$identification,address:"1 Smoke Street",phone:"555-0100",password:"smoke-secret"}')"
request POST "$CUSTOMER_BASE_URL/clientes" "$customer_body"
expect_status 201
expect_location
customer_id="$(jq -er '.id' <<<"$HTTP_BODY")"
account_number="SM-${suffix}"
account_body="$(jq -cn \
  --arg accountNumber "$account_number" \
  --argjson customerId "$customer_id" \
  '{accountNumber:$accountNumber,accountType:"AHORROS",initialBalance:100.00,customerId:$customerId}')"

printf 'Waiting for customer event projection and creating an account...\n'
account_created=false
for attempt in $(seq 1 60); do
  request POST "$ACCOUNT_BASE_URL/cuentas" "$account_body"
  if [[ "$HTTP_STATUS" == "201" ]]; then
    account_created=true
    break
  fi
  if [[ "$HTTP_STATUS" != "404" ]]; then
    printf 'Account creation returned unexpected HTTP %s\n%s\n' "$HTTP_STATUS" "$HTTP_BODY" >&2
    exit 1
  fi
  sleep 1
done
if [[ "$account_created" != true ]]; then
  printf 'Customer reference was not projected to account-service within 60 seconds\n' >&2
  exit 1
fi
expect_location
account_id="$(jq -er '.id' <<<"$HTTP_BODY")"

printf 'Registering deposit, withdrawal, and idempotent retry...\n'
request POST "$ACCOUNT_BASE_URL/movimientos" \
  "$(jq -cn --arg accountNumber "$account_number" '{accountNumber:$accountNumber,amount:100.00}')"
expect_status 201

request POST "$ACCOUNT_BASE_URL/movimientos" \
  "$(jq -cn --arg accountNumber "$account_number" '{accountNumber:$accountNumber,amount:-25.00}')"
expect_status 201

idempotency_key="smoke-${suffix}"
idempotent_body="$(jq -cn --arg accountNumber "$account_number" '{accountNumber:$accountNumber,amount:-10.00}')"
request POST "$ACCOUNT_BASE_URL/movimientos" "$idempotent_body" "$idempotency_key"
expect_status 201
first_replay_body="$HTTP_BODY"
first_replay_location="$(grep -i '^Location:' <<<"$HTTP_HEADERS" | tr -d '\r' | awk '{print $2}')"
request POST "$ACCOUNT_BASE_URL/movimientos" "$idempotent_body" "$idempotency_key"
expect_status 201
[[ "$HTTP_BODY" == "$first_replay_body" ]]
replay_location="$(grep -i '^Location:' <<<"$HTTP_HEADERS" | tr -d '\r' | awk '{print $2}')"
[[ "$replay_location" == "$first_replay_location" ]]

request POST "$ACCOUNT_BASE_URL/movimientos" \
  "$(jq -cn --arg accountNumber "$account_number" '{accountNumber:$accountNumber,amount:-999999.00}')"
expect_status 422
[[ "$(jq -r '.detail' <<<"$HTTP_BODY")" == "Saldo no disponible" ]]

printf 'Checking unsupported account deletion and report endpoint...\n'
request DELETE "$ACCOUNT_BASE_URL/cuentas/1"
expect_status 405

today="$(date +%F)"
request GET "$ACCOUNT_BASE_URL/reportes?fecha=${today},${today}&cliente=${customer_id}"
expect_status 200
[[ "$(jq -r '.customerId' <<<"$HTTP_BODY")" == "$customer_id" ]]
if ! jq -e --arg accountNumber "$account_number" \
  'any(.items[]; .accountNumber == $accountNumber)' <<<"$HTTP_BODY" >/dev/null; then
  printf 'Report did not include smoke-test account %s\n%s\n' "$account_number" "$HTTP_BODY" >&2
  exit 1
fi

printf 'End-to-end smoke test passed (customer=%s, account=%s).\n' "$customer_id" "$account_id"
