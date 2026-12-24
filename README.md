# ProjectT6Recomp V0.4, Phase 0 (diagnostic only)

This does NOT run Windows programs or the game. There is no PLAY button.

Build: push to GitHub, open Actions > android-build, download "phase0".
Local: JDK 17, Android SDK 34, Gradle 8.7, then `gradle :app:assembleDebug`.
No Gradle wrapper is included. No third-party code is bundled.

| Component | Status |
|---|---|
| Device/GL/Vulkan report, folder scan, PE check | Source written, never compiled or run |
| APK | Not built (no Android SDK or network in the authoring sandbox) |
| Box86, Box64, Wine, graphics layer | Not built, not integrated |
| Windows test app, BO2 startup, gameplay | Untested |

Not included: runtime, renderer profiles, touch controls, gamepad, audio, settings.
Next: run a harmless Windows program in upstream Winlator on the phone.
