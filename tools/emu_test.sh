#!/usr/bin/env bash
# Emulator proof for the updater fallback fix (Fathy 53238647 / 53245151).
# Three legs:
#   leg0: 1.385 code + downloads provider DISABLED -> expect "could not start" toast (reproduction)
#   leg1: fixed code  + downloads provider DISABLED -> legacy in-app download completes -> installer
#   leg2: fixed code  + downloads provider ENABLED  -> DownloadManager path completes -> installer
# Screenshots + logcat land in results/ for the workflow to publish.
set -u
PKG=com.fathyoman.awrad
RES=results
mkdir -p "$RES"
FIXED_APK="${FIXED_APK:-build/fixed.apk}"
BROKEN_APK="${BROKEN_APK:-/tmp/broken/build/broken.apk}"

# root lets us start non-exported activities and inspect the app cache
adb root >/dev/null 2>&1 || true
adb wait-for-device
sleep 3

shot() {  # shot <name>
  adb exec-out screencap -p > "$RES/$1.png" 2>/dev/null || true
  echo "shot $1 $(stat -c%s "$RES/$1.png" 2>/dev/null)"
}

dump() {  # refresh /tmp/ui.xml
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb exec-out cat /sdcard/ui.xml > /tmp/ui.xml 2>/dev/null
}

tap_text() {  # tap_text <substring> -> 0 if tapped
  dump
  local xy
  xy=$(python3 tools/emu_tap.py "$1")
  if [ -n "$xy" ]; then
    adb shell input tap $xy
    return 0
  fi
  echo "NOT-FOUND: $1"
  return 1
}

provider_off() {
  adb shell pm disable-user --user 0 com.android.providers.downloads 2>&1 | tail -1
  adb shell pm disable-user --user 0 com.android.providers.downloads.ui 2>&1 | tail -1
}

provider_on() {
  adb shell pm enable com.android.providers.downloads 2>&1 | tail -1
  adb shell pm enable com.android.providers.downloads.ui 2>&1 | tail -1
}

launch_menu() {
  adb shell am start -n "$PKG/.MenuActivity" >/dev/null 2>&1
}

wait_installer() {  # wait_installer <timeout_sec> -> 0 when package installer visible
  local n=$(( $1 / 5 ))
  for i in $(seq 1 "$n"); do
    dump
    if grep -q 'packageinstaller' /tmp/ui.xml 2>/dev/null; then
      return 0
    fi
    sleep 5
  done
  return 1
}

install_apk() {  # install_apk <path> -> aborts script when install fails
  adb install -r "$1" 2>&1 | tee "$RES/install-$(basename "$1").txt" | tail -1
  if ! adb shell pm list packages 2>/dev/null | grep -q "$PKG"; then
    echo "INSTALL FAILED: $1"
    shot "install-failed-$(basename "$1" .apk)"
    exit 1
  fi
}

echo "=== leg0: broken 1.385 + provider disabled (reproduction) ==="
install_apk "$BROKEN_APK"
provider_off
adb shell pm clear "$PKG" >/dev/null 2>&1
adb logcat -c
launch_menu
sleep 30
shot 00-broken-update-dialog
if tap_text 'تحديث'; then
  sleep 2; shot 01-broken-toast-a
  sleep 2; shot 01-broken-toast-b
  sleep 2; shot 01-broken-toast-c
else
  shot 01-broken-no-update-button
fi
adb logcat -d > "$RES/logcat-leg0.txt" 2>/dev/null

echo "=== leg1: fixed + provider disabled (legacy fallback) ==="
install_apk "$FIXED_APK"
adb shell pm clear "$PKG" >/dev/null 2>&1
adb logcat -c
launch_menu
sleep 30
shot 10-fixed-update-dialog
tap_text 'تحديث'
sleep 15
shot 11-fixed-progress
for i in $(seq 1 60); do
  adb logcat -d -s AwradUpd:I > "$RES/logcat-leg1.txt" 2>/dev/null
  if grep -q 'legacy done' "$RES/logcat-leg1.txt" 2>/dev/null; then
    break
  fi
  if [ $((i % 6)) -eq 0 ]; then shot "11-fixed-progress-$i"; fi
  sleep 5
done
if wait_installer 60; then
  echo "leg1 installer visible"
else
  echo "leg1 installer NOT visible"
fi
shot 12-fixed-legacy-installer
adb shell ls -l /data/data/$PKG/cache/ > "$RES/leg1-cache.txt" 2>/dev/null
adb pull /data/data/$PKG/cache/awrad-update.apk "$RES/leg1-update.apk" >/dev/null 2>&1 && sha256sum "$RES/leg1-update.apk" > "$RES/leg1-sha.txt" || echo "no pulled apk" > "$RES/leg1-sha.txt"
adb logcat -d -s AwradUpd:I > "$RES/logcat-leg1.txt" 2>/dev/null
adb shell input keyevent KEYCODE_BACK >/dev/null 2>&1

echo "=== leg2: fixed + provider enabled (DownloadManager path) ==="
provider_on
sleep 3
adb shell pm clear "$PKG" >/dev/null 2>&1
adb logcat -c
launch_menu
sleep 30
shot 20-fixed-update-dialog-dm
tap_text 'تحديث'
sleep 15
shot 21-fixed-dm-progress
adb shell ls -l /sdcard/Android/data/$PKG/files/Download/ 2>/dev/null > "$RES/dm-dir.txt" || true
for i in $(seq 1 60); do
  if wait_installer 5; then
    echo "leg2 installer visible"
    break
  fi
  adb shell ls -l /sdcard/Android/data/$PKG/files/Download/ 2>/dev/null >> "$RES/dm-dir.txt" || true
done
shot 22-fixed-dm-installer
adb pull /data/data/$PKG/cache/awrad-update.apk "$RES/leg2-update.apk" >/dev/null 2>&1 && sha256sum "$RES/leg2-update.apk" > "$RES/leg2-sha.txt" || echo "no pulled apk" > "$RES/leg2-sha.txt"
adb logcat -d -s AwradUpd:I > "$RES/logcat-leg2.txt" 2>/dev/null

echo "=== leg3: menu attachments entry without DownloadManager ==="
provider_off
sleep 2
adb shell pm clear "$PKG" >/dev/null 2>&1
adb logcat -c
launch_menu
sleep 30
# an update prompt may sit on top: dismiss it if present
tap_text 'لاحقًا'
sleep 2
shot 30-attachments-menu
if tap_text 'تنزيل الملحقات'; then
  sleep 20
  shot 31-attachments-ask
  dump
  cp /tmp/ui.xml "$RES/ui-leg3.xml"
  adb shell input keyevent KEYCODE_BACK >/dev/null 2>&1
else
  shot 31-attachments-button-missing
fi

echo "=== leg4: library book download without DownloadManager ==="
adb shell am start -n "$PKG/.LibraryActivity" >/dev/null 2>&1
sleep 20
shot 40-library-shelf
dump
cp /tmp/ui.xml "$RES/ui-leg4-shelf.xml"
if tap_text 'إغاثة اللهفان'; then
  sleep 12
  shot 41-library-progress
  for i in $(seq 1 24); do
    F=$(adb shell dumpsys window 2>/dev/null | grep -i 'mCurrentFocus' | tail -1)
    echo "$F" >> "$RES/library-focus.txt"
    case "$F" in *BookReaderActivity*) break;; esac
    sleep 5
  done
  shot 42-library-open
else
  shot 42-library-book-not-found
fi
adb logcat -d -s AwradUpd:I > "$RES/logcat-leg34.txt" 2>/dev/null

provider_on
echo "=== done ==="
ls -l "$RES"
