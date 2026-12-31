# Sleek Reborn Glow v0.4.0

Fresh package `com.sleekreborn.glow` so it installs alongside the old app. Pick **Sleek Reborn Glow** as default home app; uninstalling old is not needed.

## Setup / build

Credit: Cali.

Requirements: JDK 17+, `zip`, and the Android SDK with platform
`android-34` and build-tools `34.0.0`. Point the scripts at your SDK with
`ANDROID_HOME` (or `ANDROID_SDK_ROOT`); `JAVA_HOME` is optional if `javac`
is on your `PATH`.

```sh
export ANDROID_HOME="$HOME/Android/Sdk"   # adjust to your SDK location
./setup.sh --check   # verify JDK + Android SDK only
./setup.sh           # verify, then build via build.sh / Gradle if present
```

If the executable bit was not preserved when this repo was pushed/uploaded,
run `chmod +x setup.sh build.sh` first, or invoke them as `bash setup.sh`.

The build is debug-signed with a locally generated debug keystore
(`debug.keystore`, git-ignored — never commit a real signing key). The
resulting APK is written under `build/` (or
`app/build/outputs/apk/debug/` for the manual/Gradle layout).
