#!/bin/bash
# Signs up a test user, creates a group and guest, adds AED 100.00, prints balances.
set -e
API=${API_URL:-http://localhost:8081}
json() { node -pe "JSON.parse(require('fs').readFileSync(0)).$1"; }
TOKEN=$(curl -sf "http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signUp?key=fake" -H 'Content-Type: application/json' \
  -d "{\"email\":\"t$RANDOM$RANDOM@example.com\",\"password\":\"secret123\",\"returnSecureToken\":true}" | json idToken)
call() { curl -sf "$API/api/v1/groups$1" -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' "${@:2}"; }
G=$(call "" -d '{"groupName":"Flat","currency":"AED","displayName":"Me"}')
GID=$(echo "$G" | json groupId); ME=$(echo "$G" | json memberId)
GUEST=$(call "/$GID/members/guests" -d '{"displayName":"Sam"}' | json memberId)
BODY="{\"title\":\"Groceries\",\"expenseDate\":\"2026-12-25\",\"totalAmountMinor\":10000,\"paidByMemberId\":\"$ME\",\"memberIds\":[\"$ME\",\"$GUEST\"]}"
for i in 1 2; do call "/$GID/expenses" -H "Idempotency-Key: smoke-$GID" -d "$BODY"; echo; done
call "/$GID/balances"; echo
echo "--- my groups";  call ""; echo
echo "--- members";    call "/$GID/members"; echo
echo "--- expenses";   call "/$GID/expenses"; echo
