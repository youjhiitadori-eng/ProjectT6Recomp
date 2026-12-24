# ProjectT6Recomp

Android launcher and runtime-integration workspace for the user's legally obtained Call of Duty: Black Ops II files.

## Current state

| Component | Status |
|---|---|
| T6Recomp Android launcher | Builds as a standalone APK |
| Winlator source | Tracked as a Git submodule at `vendor/winlator-app` |
| Winlator native runtime | CI validation build is configured; not yet merged into T6Recomp |
| Single combined APK | Not yet implemented |
| BO2 startup / gameplay | Not tested; do not treat the current launcher APK as playable |

The GitHub Actions workflow checks out submodules recursively and builds both projects so native toolchain and upstream-source build problems are visible. It intentionally labels the two APK outputs as validation artifacts: the upstream Winlator APK is **not** the final T6Recomp APK.

## Why the merge is still a separate engineering step

Winlator is a complete Android application, not a Gradle library dependency. Its app module owns an application ID, launcher activity, services, provider authority, resources, root filesystem installer, and native CMake targets. Combining it into the T6Recomp application requires converting/adapting that app module and merging its manifest/resources/native build without retaining a second launcher identity. The upstream source is LGPL-2.1; preserve notices and provide corresponding source and license materials when redistributing modified binaries.

## Build

GitHub Actions: run **android-build**. It produces a validation artifact containing the T6Recomp launcher APK, the separately built upstream Winlator reference APK, and build logs.

Local launcher build: `gradle :app:assembleDebug`.

Local upstream source build after initializing submodules: `gradle -p vendor/winlator-app :app:assembleDebug`.

Game files are not included. BO2 compatibility and performance on a given device must be tested separately.
