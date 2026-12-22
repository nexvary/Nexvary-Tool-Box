# Build 158 baseline

The clean navigation branch and open draft PR 1 pointed to ace03be312a2a08e507efcce50cd6901c2c113f1. No newer remote branch, release or tag was present. A full four-branch bundle was verified and restored independently before changes. Main remains dfc4281b70bd5ae1e369a7398c6eb23ab4377c5c. Owner APK 157 from 2a05c076ae948492e86212962e2a68a2c9aa79bd matched the previously restored head. Its package com.nexvary.smartcleaner.internal and 13.0.0-internal name stay fixed. No vault schema, key or preference reset is planned.

|Build|Verified APK SHA-256|
|---|---|
|155|439be5a27bd0b2763effe30c2805e73fc71a82060936f833543aaa91bd9e114a|
|156|e2d9caa116b940d35d035c3116b0d0e5eef239825ed936aed5cfb29908eadb03|
|157|a9685760b9334fdf9ca401963daeed6408273664d7469c17dee8a0a2338d9605|

All three apksigner checks returned certificate c400dbbfbe2fa8aaea05c048e069d0827409fff8e82720c69ca2bb9b98e0a69c. Previous unit cases 20, lint errors 0 and warnings 10. [Run 50902165843](https://github.com/nexvary/Nexvary-Tool-Box/actions/runs/50902165843) recorded 308 Android passes across eight APIs including 62 on each of 35 and 36. Six synthetic vault outputs matched on three local emulators. These results are historical. Acceptance 21/36, tools 0/71 fully qualified, actions 8/257. See [157](../../navigation/REPORT-157-AR.md).

The retained mixed157.pdf diagnostic observed the first marker at 91,994 ms on unaccelerated API 35. The normal check timed out twice locally. The 157 search opens and parses PDFBox on every click, initializes font fallback even on Android 15, extracts all pages before matching, and has no query generation guard. A repeat query has no session cache. Separate cold and cached measurements are needed.

The lab is Linux without KVM or an attached physical device. Use isolated synthetic AVDs and public Linux CI without private signing assets.
