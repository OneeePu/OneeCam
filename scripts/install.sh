#!/usr/bin/env bash
# Install the built APK on a connected sapphiren device.
#   scripts/install.sh [debug|release]
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VARIANT="${1:-release}"
case "$VARIANT" in
  debug)   APK="$ROOT/dist/OneCam-sapphiren-debug.apk" ;;
  release) APK="$ROOT/dist/OneCam-sapphiren-release.apk" ;;
  *) echo "usage: scripts/install.sh [debug|release]" >&2; exit 2 ;;
esac
[[ -f "$APK" ]] || { echo "missing $APK (run scripts/tools build $VARIANT)" >&2; exit 1; }

ADB="${ADB:-adb}"
DEVICE="$("$ADB" shell getprop ro.product.device 2>/dev/null | tr -d '\r')"
echo "device: ${DEVICE:-unknown}"
if [[ -n "$DEVICE" && "$DEVICE" != "sapphiren" ]]; then
  echo "warning: this APK is tuned for sapphiren (got $DEVICE)" >&2
fi

"$ADB" install -r -d "$APK"
"$ADB" shell am start -n com.onecam.sapphiren/.MainActivity
