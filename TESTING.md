# Android tests

Run the release build first. Start an isolated Android 15 AVD named Madu on port 5582, with adb on PATH. Use only synthetic data. Do not run on a personal phone.

## Android integration

The separate QA build enables WebView inspection on the synthetic emulator. Node 26 drives the actual packaged page, including the Android persistence and scheduling bridge. Use a fresh synthetic setup and grant notification permission before running the script. The test driver checks the emulator name, serial, process and forwarded target. The fixture and sample modes replace only disposable emulator test records.

```sh
export ANDROID_SERIAL=emulator-5582
apk=$(MADU_QA=1 ./build.sh | tail -1)
adb install -r "$apk"
adb shell am start -W -n br.app.madu.ciclo/.Main
pid=$(adb shell pidof br.app.madu.ciclo | tr -d '\r')
adb forward tcp:9228 localabstract:webview_devtools_remote_$pid
node tests/emulator.mjs fixture
node tests/emulator.mjs sample
node tests/emulator.mjs tour
node tests/emulator.mjs due
adb forward --remove tcp:9228
adb install -r CadeMeuAnel.apk
adb shell am start -W -n br.app.madu.ciclo/.Main
adb shell dumpsys alarm | grep 'origWhen.*br.app.madu.ciclo'
adb shell input keyevent KEYCODE_HOME
```

The due fixture sets a removal time roughly one to two minutes ahead. With exact alarms permitted, check the notification shade at the target minute. Tap the notification and verify that removal still needs explicit confirmation. Record removal and inspect the two replacement alarms. The optional alert mode adds a near-future appointment to the late-insertion fixture. After an update of the QA build, reconnect the forwarding to the new process and use restore mode to check this combination. Stop the disposable emulator and dedicated adb server after use.


The tests do not establish clinical safety or guarantee notification delivery on physical devices.

The tour mode of the emulator test runs the main workflow with motion enabled on the QA build. It reports requestAnimationFrame timing while animations are active. These intervals are a WebView rendering proxy, not physical display measurements. The browser suite exercises both reduced and enabled motion and checks that notifications and undo survive opening a tip. To check the launcher integration, use Settings in the running app to pin a widget. Resize horizontally, record a removal and compare the next date with the full app. Tap the widget to reopen Hoje.
