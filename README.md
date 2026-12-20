# Nexvary Tool Box

Android utility and security toolbox.

## Current development gate
- Android 15 / targetSdk 35
- Arabic RTL + English
- Back navigation must work on subpages
- Back/Exit from the real home must close the app task and lock the session
- No overlapping controls
- About page with verified official contact destinations
- Quran module removed from the current product scope

## CI
GitHub Actions performs Android Gradle build, lint, unit tests when present, and uploads APK artifacts.

## Version 13 engineering build

Use the source tree directly. Do not unzip the historical snapshot over it. The early README, test report and source import files refer to 12.4.0. This branch retains the production application ID in the original flavor. Only use the internal flavor on a disposable test device.

Install JDK 17 and Android SDK Platform 35 with Build Tools 34.0.0 and 35.0.0. Set ANDROID_HOME. From this folder run

```sh
python3 tools/validate.py
python3 tools/check_ui_actions.py
./gradlew clean :app:assembleInternalDebug :app:testInternalDebugUnitTest :app:lintInternalDebug
```

Use gradlew.bat on Windows. The output is app/build/outputs/apk/internal/debug/app-internal-debug.apk. Debug keys are local to the build environment. A different certificate cannot update the supplied build. Do not delete existing application data to work around a signature conflict.

Only on a blank disposable emulator with no personal accounts, no existing PIN and no personal files, run

```sh
./gradlew :app:connectedInternalDebugAndroidTest
```

ScreenTest constructs a synthetic signed-in session in the test process. It captures real Android views, intercepts explicit navigation intents for the directory and opens one destination end to end. MatrixTest measures the home search control across configurations. These tests do not establish that all workflows, translations, devices or storage providers are safe. No test code ships in the application APK.

The vault and settings depend on per-installation Android Keystore keys. Uninstalling or clearing data can make exported archives unreadable. Copy-only export requires a writable document tree with rename and read-back support. Audio tools remux AAC. PDF operations support unencrypted inputs. Do not rely on this build as the only copy of any document. See the private acceptance ledger for tested scope.
