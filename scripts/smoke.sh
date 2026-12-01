#!/bin/bash
# Smoke test for the PoC Identity Service (API keys). Run after: mvn spring-boot:run
set -uo pipefail
BASE="${IDENTITY_URL:-http://localhost:9000}/api/v1/i"
KEY="${IDENTITY_INTERNAL_KEY:-poc-internal-key-change-me}"
pass=0; fail=0
check() { if [ "$2" = "$3" ]; then echo "PASS  $1"; pass=$((pass+1)); else echo "FAIL  $1 (expected $3, got $2)"; fail=$((fail+1)); fi; }
field() { node -e "let s='';process.stdin.on('data',d=>s+=d).on('end',()=>{const j=JSON.parse(s);console.log(j$1)})"; }
call() { curl -s -H "X-Internal-Key: $KEY" -H 'Content-Type: application/json' "$@"; }

check "no internal key -> 401" "$(curl -s -o /dev/null -w '%{http_code}' -X POST "$BASE/credentials/validate")" 401

app=$(call -X POST -d '{"workspaceId":"pleased-tech-team","name":"zapier-smoke"}' "$BASE/client-applications")
app_id=$(echo "$app" | field .id)
check "register client application" "$(echo "$app" | field .workspaceId)" pleased-tech-team

issued=$(call -X POST -d '{"scopes":["ticket.read","ticket.create"]}' "$BASE/client-applications/$app_id/credentials")
cred=$(echo "$issued" | field .credential); cred_id=$(echo "$issued" | field .credentialId)
check "issue API key (type defaults to API_KEY)" "$(echo "$issued" | field .type)" API_KEY

valid=$(call -X POST -d "{\"credential\":\"$cred\"}" "$BASE/credentials/validate")
check "valid key -> active" "$(echo "$valid" | field .active)" true
check "valid key -> workspace" "$(echo "$valid" | field .workspaceId)" pleased-tech-team
check "valid key -> scopes" "$(echo "$valid" | field ".scopes.sort().join(' ')")" "ticket.create ticket.read"

check "tampered secret -> inactive" "$(call -X POST -d "{\"credential\":\"${cred}x\"}" "$BASE/credentials/validate" | field .active)" false
check "unknown format -> inactive" "$(call -X POST -d '{"credential":"not-a-key"}' "$BASE/credentials/validate" | field .active)" false
check "unknown application -> 404" "$(call -o /dev/null -w '%{http_code}' -X POST -d '{"scopes":[]}' "$BASE/client-applications/nope/credentials")" 404

check "revoke -> 204" "$(call -o /dev/null -w '%{http_code}' -X DELETE "$BASE/credentials/$cred_id")" 204
check "revoked key -> inactive" "$(call -X POST -d "{\"credential\":\"$cred\"}" "$BASE/credentials/validate" | field .active)" false

echo; echo "Identity smoke: $pass passed, $fail failed"; [ "$fail" -eq 0 ]
