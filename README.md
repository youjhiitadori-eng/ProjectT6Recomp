# ProjectT6Recomp

T6Recomp is an Android application shell for running the user's legally obtained Call of Duty: Black Ops II files through an embedded Winlator compatibility runtime.

## Runtime integration status

- The upstream Winlator Android source is tracked as a recursive Git submodule at `vendor/winlator-app`.
- `winlator-runtime` adapts the upstream Android app module into an Android library module.
- The main `app` module depends on `:winlatorRuntime`, so the intended output is **one APK** with application ID `com.t6recomp` and display name `T6Recomp`.
- The upstream Winlator launcher intent is removed from the merged manifest; the T6Recomp UI remains the only launcher.
- GitHub Actions now builds the integrated application and uploads `T6Recomp-debug.apk`.

## Important test status

The integration code is in place, but the merged APK is **not yet verified**. The earlier integration build failed because AndroidX was disabled; `gradle.properties` now enables AndroidX and Jetifier. The current Actions run must complete before calling the integrated APK build-successful. Even a successful build does not prove BO2 starts or runs acceptably on a phone. Game startup, controls, graphics, audio, and performance still require on-device testing.

## Build

GitHub Actions: open **Actions → android-build** and download the `T6Recomp-debug` artifact.

Local: JDK 17, Android SDK 35, NDK 24.0.8215888, CMake 3.22.1, Gradle 8.7; run `gradle :app:assembleDebug`.

Game files are not included. Preserve the upstream Winlator LGPL-2.1 notices and corresponding-source obligations when distributing modified builds.
