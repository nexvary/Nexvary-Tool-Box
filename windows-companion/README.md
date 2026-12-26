# NEXVARY Share · internal lab

Use only synthetic files and isolated private networks. Windows runs the .NET 10 WPF application. The Android client is the separate Gradle module `:share`. The original tool box remains offline. No account, automatic discovery, relay or cloud service is used.

1. Run `dotnet restore windows-companion/Desktop --locked-mode` and `dotnet run --project windows-companion/Desktop` on Windows. Choose a private IPv4 interface. Select one source or an unused destination. Never choose a sensitive path or overwrite an existing file.
2. Build the optional Android app with `./gradlew :share:assembleDebug`. Use the QR image of the Windows session only when you can verify the screen in person. The image contains a one-use credential and the public certificate. Do not sync or forward it. Remove the temporary picture after use. The app does not request camera or broad storage access.
3. Confirm the direction and host on Android and accept or decline on Windows. Wait for verification on the receiving side. End the session. The Android receiver writes a unique .bin in Downloads. The sending side does not remotely choose the file name. Inspect content before opening it.

The QR is valid for five minutes. TLS uses a fresh certificate scoped to the chosen IP, supplied out of band to a per-session trust store. HTTPS still checks host identity. The possession token authorizes one request and the desktop requires a separate confirmation. The recipient verifies SHA-256. An interrupted transfer requires a fresh session. A process kill can leave a partial file. No folder transfer, automatic discovery, resumption, Android server, transfer history or production installer is included.

Run `bash windows-companion/check.sh` with JDK 17 and .NET 10. The checks use loopback and synthetic files. No personal files, external endpoints, persisted credentials or production keys are required. Windows CI builds the desktop and runs isolated .NET checks. Java interoperability on Linux is separate from physical phone testing.

Desktop QR generation uses QRCoder 1.8.0 (MIT). Android QR decoding uses ZXing core 3.5.3 (Apache-2.0). Review redistribution notices before packaging.
