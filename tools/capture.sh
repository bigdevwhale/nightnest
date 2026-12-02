#!/usr/bin/env bash
# Store screenshots: builds the demo in a language, replays its two years afresh and saves eight screens to docs/screenshots/<lang>/.
#   tools/capture.sh ru|en
set -e
lang=${1:-ru}
export ANDROID_SERIAL=${ANDROID_SERIAL:-d7a925e6} MSYS_NO_PATHCONV=1
export JAVA_HOME=${JAVA_HOME:-"/c/Program Files/Android/Android Studio/jbr"}
st=$(adb shell dumpsys telephony.registry | grep -m1 mCallState | tr -dc 0-9)
[ "$st" = "0" ] || { echo "call active, abort"; exit 1; }
./gradlew assembleDebug -Pdemo -Pshots -Pdemolang=$lang -q
bash tools/install.sh app/build/outputs/apk/debug/app-debug.apk | tail -1
adb shell pm clear app.nightnest.demo >/dev/null
adb shell monkey -p app.nightnest.demo -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 25
out=docs/screenshots/$lang; mkdir -p $out
shot() { adb shell am force-stop app.nightnest.demo; adb shell am start -n app.nightnest.demo/app.nightnest.MainActivity --es open "$1" >/dev/null 2>&1; sleep ${3:-6}; adb exec-out screencap -p > "$out/$2.png"; }
shot nest 1-nest
shot evening 3-evening
shot book:clear 4-book
shot isles 5-dreams
shot stats 6-stats
shot sky 7-sky
shot postcard 8-postcard 7
shot creature 2-creature
shot hatch 0-hatch 8
adb shell am force-stop app.nightnest.demo
echo "saved $out"
