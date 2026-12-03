#!/usr/bin/env bash
# Sanity-check the sapphiren device profile against the HAL values captured
# in OneeCam.txt. Fails the build if the profile drifts from the device.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROFILE="$ROOT/app/src/main/java/com/onecam/sapphiren/DeviceProfile.kt"
DUMP="$ROOT/OneeCam.txt"

fail() { echo "FAIL: $*" >&2; exit 1; }
ok()   { echo "ok: $*"; }

[[ -f "$PROFILE" ]] || fail "DeviceProfile.kt not found"

# Back main full-res still must match HAL active array 4000x3000 (legacy/0)
grep -q 'Size(4000, 3000)' "$PROFILE" || fail "back main 4000x3000 missing"
ok "back main 4000x3000"

# Front 2304x1728 (legacy/1)
grep -q 'Size(2304, 1728)' "$PROFILE" || fail "front 2304x1728 missing"
ok "front 2304x1728"

# Ultra-wide 3264x2448 (legacy/2)
grep -q 'Size(3264, 2448)' "$PROFILE" || fail "ultrawide 3264x2448 missing"
ok "ultrawide 3264x2448"

# High-speed 720p @120
grep -q 'Size(1280, 720)' "$PROFILE" || fail "720p high-speed entry missing"
ok "720p high-speed"

# Camera ids
grep -q 'ID_BACK_MAIN = "0"' "$PROFILE" || fail "back main id 0 missing"
grep -q 'ID_FRONT = "1"' "$PROFILE"    || fail "front id 1 missing"
grep -q 'ID_BACK_ULTRA = "2"' "$PROFILE" || fail "ultrawide id 2 missing"
ok "camera ids 0/1/2"

if [[ -f "$DUMP" ]]; then
  grep -q '0 0 4000 3000' "$DUMP" || fail "dump missing main activeArraySize"
  grep -q '0 0 2304 1728' "$DUMP" || fail "dump missing front activeArraySize"
  ok "dump activeArraySize matches profile"
fi

# --- static source guards (compile-adjacent, run offline) ---
python3 "$ROOT/scripts/check_sources.py" || exit 1
ok "kotlin sources balanced, no unused imports"

grep -q 'id("com.android.application")' "$ROOT/app/build.gradle.kts" || fail "missing android plugin"
grep -q 'namespace = "com.onecam.sapphiren"' "$ROOT/app/build.gradle.kts" || fail "bad namespace"
ok "gradle module wired"

echo "All sapphiren profile checks passed."
