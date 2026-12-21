# NEXVARY Android

* Keep original channel identifiers and versions intact. Work on the internal flavor and the feature branch. Never merge, publish or change repository visibility automatically.
* Never commit signing material, credentials, real user data or vaults. Verify the internal signing certificate against the approved public digest before any upgrade. A runner's ephemeral test signature is never an owner deliverable.
* Preserve existing keystore aliases and formats. Read failures must never trigger regeneration or deletion. Stage outputs separately and verify them before reporting success.
* Keep the 155 and 156 records. Run synthetic fixtures only on isolated emulators. Report navigation, engine, end-to-end and physical evidence separately. Preserve failed results.
