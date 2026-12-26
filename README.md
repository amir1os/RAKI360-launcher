# RAKI 360 launcher

Android launcher with PSP, Wii, Wii U and PS Vita support.

## Wii (in-launcher, Dolphin libretro core)
- Runs Wii games inside the launcher (no external Dolphin app).
- Touch controller uses a Wii Remote layout (A, B, 1, 2, +, -, Home, D-pad, stick, Nunchuk C/Z).
- PS4 controller supported via Bluetooth/USB.
- Wii game formats: iso, gcm, ciso, wbfs, gcz.

## PS Vita touch pad style
- Touch pad style cycles PSP -> Wii U -> Wii -> PS Vita.

## Full source
The full source tree (including index.html and all assets) is available as a zip:
https://gofile.io/d/wEHjUVsJ

## Build
```
cd newlauncher/src
env JAVA_HOME=/tmp/jdk ANDROID_HOME=/tmp/android-sdk ANDROID_SDK_ROOT=/tmp/android-sdk PATH=/tmp/jdk/bin:/tmp/gradle-8.9/bin:$PATH gradle :app:assembleDebug --no-daemon -Dorg.gradle.jvmargs="-Xmx2000m -XX:MaxMetaspaceSize=768m" -Pkotlin.compiler.execution.strategy=in-process
```
