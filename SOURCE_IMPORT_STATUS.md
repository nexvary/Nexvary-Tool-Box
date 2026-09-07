# Source import status

The Android Release Gate workflow is installed. The complete local v12.4.0 source contains 283 files and is being imported from the verified flat project snapshot.

Required gates:
- `python3 tools/validate.py`
- `python3 tools/check_ui_actions.py`
- `gradle clean assembleDebug`
- `gradle lintDebug`
- `gradle testDebugUnitTest`

No release is considered runtime-verified until the Android GitHub Actions build succeeds and the APK artifact is produced.
