# Nexvary Tool box — Privacy

The current build performs supported cleaning, file, media, document and security analysis locally on the device. It does not request INTERNET or MANAGE_EXTERNAL_STORAGE.

Banking applications remain outside NEXVARY access: the app does not log in to, read, inspect, capture, modify or control banking apps and does not access balances, transactions, PINs, passwords or OTP codes.

File access uses Android-scoped APIs and the Storage Access Framework where applicable. User-selected deletion remains user initiated and uses Android confirmation or document-provider permissions as appropriate.

The local app lock stores salted PBKDF2-HMAC-SHA256 derived hashes rather than plaintext PIN or recovery values.
