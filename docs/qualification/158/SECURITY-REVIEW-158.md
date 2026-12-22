# Build 158 • security and recovery review

## Engineering review

The application remains an internal debug target. Review the certificate and merged permissions in [signed-build](results/signed-build.txt). Build 158 keeps the package name and signer from [155–157](BASELINE-158.md). A version number alone cannot establish upgrade compatibility. Do not uninstall, reset preferences or regenerate a key to recover a failed installation. The APK is debuggable. Never use it for production secrets.

The writer checks for existing ciphertext before provisioning a missing alias. Existing data or unavailable external storage stops provisioning. Reads still use Android Keystore. The change does not recover a missing key. Existing encryption and archive formats stay in place. ContinuityTest checks the Arabic preference, frequency flag, favorite, history, filenames and bytes of six synthetic entries including an empty file and a repeated name. It exercises the real Keystore, not biometric hardware. See [observed updates](results/upgrade.csv). The before/after sets of 10, 100 and 1,000 are synthetic format tests, not thousands of phone migrations.

## Second pass • trust boundaries

* Inspected ArchiveIO staging and cleanup, local and central entry checks, duplicate names, containment, interrupted copies, the 2,048 entry ceiling and 512 MiB expanded byte budget. Synthetic malformed files are covered by unit and emulator tests. Reboot cleanup, a full volume and removable storage failure still require injected faults.
* Reviewed EXIF copy verification, source byte checks, deferred publishing, PDF session lifetime and subtitle input bounds. A failed external provider can still retain a partial destination. No universal atomicity claim across providers.
* The merged package has no INTERNET or MANAGE_EXTERNAL_STORAGE permission. External links and shares can transfer content to another app. Recheck URI grants, denial, revocation, picker cancellation, clipboard and session expiry on the target device. No system-wide app visibility grant was added. The scoped lint annotation acknowledges intentionally incomplete package visibility.
* Checked the runtime dependency inventory and resolved artifacts in the SBOM. This is not certification of vulnerability absence. The CI workflow uses disposable signing for emulators. It cannot authenticate the owner's binary. The separate local clean reconstruction and signer checks cover that binary.
* Reviewed versioned file names and scanned for private key blocks and credential patterns. No signing container is included. The public repository cannot provide private artifact delivery. The prior upload HTTP 401 does not justify escalating permissions. No public binary upload, release or merge.

## Restrictions

Single-author review in two passes, without an external audit. Phone hardware, OEM behavior, accessibility speech, legacy data edge cases and production signing approval remain open. Use only synthetic fixtures and keep a recoverable backup separate from the test device.
