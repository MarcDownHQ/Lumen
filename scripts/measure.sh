#!/usr/bin/env bash
# Reboot, let the TV settle, check that Lumen is still Home and that nothing disabled came back on,
# and print used RAM plus the PSS of the Home app and its helpers. Exits 1 when a check fails.
# Usage: ANDROID_SERIAL=<tv ip>:5555 scripts/measure.sh <label>
set -euo pipefail
LABEL="${1:?usage: measure.sh <label>}"
disabled() { adb shell pm list packages -d | sed 's/^package://' | tr -d '\r' | sort; }
before=$(disabled)
adb reboot
sleep 10
until [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; do
  case "${ANDROID_SERIAL:-}" in *:*) adb connect "$ANDROID_SERIAL" >/dev/null 2>&1 || true ;; esac
  sleep 3
done
sleep 90
adb shell input keyevent HOME
sleep 10
m=$(adb shell dumpsys meminfo | tr -d '\r')
echo "== $LABEL"
grep -E '^ *(Used RAM|Free RAM|Total RAM):' <<<"$m"
pss=$(sed -n '/^Total PSS by process:/,/^$/p' <<<"$m")
grep -E 'K: (com\.google\.android\.(tvlauncher|apps\.tv\.(launcherx|dreamx)|tungsten\.setupwraith|tvrecommendations|backdrop|play\.games|syncadapters\.calendar|federatedcompute|adservices\.api|tv\.bugreportsender)|com\.arzaroth\.lumen|tv\.anoki\.acr\.anokiacroptin|com\.android\.printspooler)(:[a-z]+)? ' <<<"$pss" || true
echo "processes: $(adb shell ps -A | wc -l)"
fail=0
home=$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tr -d '\r' | tail -1)
case "$home" in
  com.arzaroth.lumen/*) echo "home: $home" ;;
  *) echo "FAIL home is $home, not Lumen" >&2; fail=1 ;;
esac
back=$(comm -23 <(printf '%s\n' "$before") <(disabled))
if [ -n "$back" ]; then
  echo "FAIL enabled again by the reboot:" >&2
  printf '%s\n' "$back" | sed 's/^/  /' >&2
  fail=1
else
  echo "disabled: $(printf '%s\n' "$before" | grep -c .) packages, all still disabled"
fi
exit "$fail"
