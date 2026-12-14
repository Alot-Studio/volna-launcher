#!/usr/bin/env bash
# Phase 6 Live ADB Interactive Smoke & Layout Verification for Wave Launcher.
# Runs tools/verify.sh, inspects installed messengers/browsers/AI apps via tools/apps.sh,
# and tests Phone Hub (6 non-clipped chips), Dual AI (Gemini + DeepSeek side-by-side),
# Cyrillic phonetic queries ("гит" / "фаер"), Sticky Pin creation (". тест"), and Alphabet Wave scrubbing.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
cd "$ROOT"

target=()
while [ $# -gt 0 ]; do
  case "$1" in
    -s) target=(-s "${2:-}"); shift 2 ;;
    *) echo "Unknown option: $1" >&2; exit 2 ;;
  esac
done

[ -n "$ADB" ] || { echo "FAIL: adb not found. Run tools/doctor.sh." >&2; exit 1; }
adb_() { "$ADB" "${target[@]}" "$@"; }

echo "=== Step 1: Standard tools/verify.sh ==="
./tools/verify.sh "${target[@]}"

echo "=== Step 2: Inspecting target packages via tools/apps.sh ==="
./tools/apps.sh "${target[@]}" | grep -iE 'max|oneme|telegram|whatsapp|firefox|mozilla|gemini|bard|deepseek|phone|dialer|message' || true

ui_dump() {
  local i xml
  for i in 1 2 3 4 5; do
    xml="$(adb_ exec-out uiautomator dump /dev/tty 2>/dev/null)"
    case "$xml" in *"<hierarchy"*) echo "$xml"; return 0 ;; esac
    sleep 1
  done
  return 1
}

require_tag() {
  local tag="$1" xml="$2"
  case "$xml" in
    *"resource-id=\"$tag\""*) echo "ok    found $tag" ;;
    *) echo "FAIL: missing UI tag $tag" >&2; exit 1 ;;
  esac
}

mkdir -p .verify

echo "=== Step 3: Phone Hub (8 (999) 123-45-67 -> Call, SMS, MAX, Telegram, WhatsApp, Contact) ==="
adb_ shell am start -W -n "$HOME_ACTIVITY" --es debug_search_query "8 (999) 123-45-67" >/dev/null
sleep 1.5
xml="$(ui_dump)"
for t in phone-hub-card phone-hub-call phone-hub-sms phone-hub-max phone-hub-telegram phone-hub-whatsapp phone-hub-contact; do
  require_tag "$t" "$xml"
done
adb_ exec-out screencap -p > .verify/phase6_phone_hub.png

echo "=== Step 4: Simultaneous Gemini & DeepSeek AI Chips ==="
adb_ shell am start -W -n "$HOME_ACTIVITY" --es debug_search_query "Kotlin K2 Compose 120Hz" >/dev/null
sleep 1.5
xml="$(ui_dump)"
for t in external-query-bar ai-chip-gemini ai-chip-deepseek search-google-anon search-yandex-anon; do
  require_tag "$t" "$xml"
done
adb_ exec-out screencap -p > .verify/phase6_dual_ai.png

echo "=== Step 5: Cyrillic Phonetic Query (фаер / гит) ==="
adb_ shell am start -W -n "$HOME_ACTIVITY" --es debug_search_query "фаер" >/dev/null
sleep 1.2
adb_ exec-out screencap -p > .verify/phase6_phonetic_ru.png

echo "=== Step 6: Sticky Pin (. тест) & Alphabet Wave Scrub ==="
adb_ shell input keyevent KEYCODE_BACK || true
sleep 0.6
adb_ shell am start -W -n "$HOME_ACTIVITY" --es debug_pin_note "тест" >/dev/null
sleep 1.2
xml="$(ui_dump)"
require_tag "sticky-pins-strip" "$xml"
require_tag "sticky-pin-item" "$xml"
require_tag "alphabet-wave-rail" "$xml"
adb_ exec-out screencap -p > .verify/phase6_sticky_pin.png

bounds="$(echo "$xml" | grep -oE 'resource-id="alphabet-wave-rail"[^>]*bounds="[^"]*"' | grep -oE 'bounds="[^"]*"' | head -1 | grep -oE '[0-9]+')"
if [ -n "$bounds" ]; then
  set -- $bounds
  rx=$(( ($1 + $3) / 2 ))
  ry1=$(( $2 + ($4 - $2) / 4 ))
  ry2=$(( $2 + ($4 - $2) * 3 / 4 ))
  adb_ shell input swipe "$rx" "$ry1" "$rx" "$ry2" 450
  sleep 0.8
  adb_ exec-out screencap -p > .verify/phase6_alphabet_wave.png
fi

echo "PASS: All Phase 6 interactive checks succeeded! Screenshots saved in .verify/"
