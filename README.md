<div align="center">
  <img src="docs/showcase/nexvary-seal.webp" width="132" alt="NEXVARY Inc. corporate seal">

  <h1>NEXVARY Tool Box</h1>
  <p><strong>One toolbox. Everyday digital essentials.</strong></p>
  <p>Files, media, documents, image editing and local privacy tools — organized in one Android workspace.</p>

  <p>
    <a href="https://nexvary.com/">Company website</a> &nbsp;·&nbsp;
    <a href="#explore-the-toolbox">Explore the toolbox</a> &nbsp;·&nbsp;
    <a href="#واجهة-عربية">العربية</a> &nbsp;·&nbsp;
    <a href="https://github.com/nexvary/Nexvary-Tool-Box/issues">Feedback</a>
  </p>
  <p>
    <img alt="Android 15 target" src="https://img.shields.io/badge/Android-15%20%7C%20API%2035-0B7180?style=flat-square&amp;logo=android&amp;logoColor=white">
    <img alt="Languages English and Arabic" src="https://img.shields.io/badge/Languages-EN%20%7C%20AR-123247?style=flat-square">
    <img alt="Engineering preview" src="https://img.shields.io/badge/Status-Engineering%20preview-B18B42?style=flat-square">
  </p>

  <img src="docs/showcase/en-Files.png" width="29%" alt="Files dashboard in the Android app">
  <img src="docs/showcase/en-Documents.png" width="29%" alt="Documents dashboard in the Android app">
  <img src="docs/showcase/en-Protection.png" width="29%" alt="Protection dashboard in the Android app">
  <p><sub>Actual Android 15 emulator captures from the Version 13 internal engineering preview (Build 157).</sub></p>
</div>

---

## Official product videos

<div align="center">

[![Watch in English](https://img.shields.io/badge/Watch-English-FF0000?style=for-the-badge&logo=youtube&logoColor=white)](https://www.youtube.com/watch?v=KsPRsnUF_RI)
[![Watch in Arabic](https://img.shields.io/badge/Watch-Arabic-FF0000?style=for-the-badge&logo=youtube&logoColor=white)](https://www.youtube.com/watch?v=qlaR3MJ-W_E)

[English video](https://www.youtube.com/watch?v=KsPRsnUF_RI) · [Arabic video](https://www.youtube.com/watch?v=qlaR3MJ-W_E) · [NEXVARY Inc. YouTube channel](https://www.youtube.com/channel/UC8GVl1e8Fls_nAL2n-1lEiw)

</div>

---

## A workspace for your digital life

**NEXVARY Tool Box** brings practical Android utilities together through a searchable, five-section interface. Discover files, review storage, work with pictures and documents, play media, and access tools designed for managing sensitive local content.

Developed by **NEXVARY Inc.**, the toolbox is designed with a bilingual experience, clear navigation and locally performed supported file operations.

## Explore the toolbox

| Workspace | What you can do |
| :--- | :--- |
| **Files** | Open files, browse storage, analyze available space, count file types, find duplicate documents and explore ZIP archives. |
| **Media** | View pictures, play audio and video, review media information and play video with SRT subtitles. |
| **Edit** | Access photo editing, image adjustments, rotation, mosaic effects, borders and shadows. |
| **Documents** | Read PDF and supported Office files, search PDF text (Lite), read EPUB books and text files. |
| **Protection** | Access local encrypted file and media vaults, secure archives and file inspection tools. Protection tools are aids, not a guarantee of safety. |

<div align="center">
  <img src="docs/showcase/en-Media.png" width="29%" alt="Media tools screen">
  <img src="docs/showcase/en-Edit.png" width="29%" alt="Photo editing tools screen">
  <img src="docs/showcase/en-FileVaultActivity.png" width="29%" alt="Encrypted file vault with synthetic test files">
  <p><strong>Media playback &nbsp;·&nbsp; Photo editing &nbsp;·&nbsp; Encrypted file vault</strong></p>
</div>

## Designed around everyday use

- **One place to find tools:** a searchable directory and dedicated navigation for the five workspaces.
- **Local-first processing:** supported operations run on the device; the reviewed Version 13 core build does not request Internet or all-files access.
- **Local app lock and private storage:** the reviewed implementation uses Android Keystore-backed AES-GCM vault encryption.
- **User-directed file access:** Android storage permissions and the system file picker govern supported operations.

> **Important:** Keep independent backups of important files. Clearing app data, uninstalling the app or losing its local encryption keys may make protected content unrecoverable. File inspection does not replace comprehensive malware protection.

---

## واجهة عربية

<div dir="rtl" align="right">
  <p><strong>NEXVARY Tool Box</strong> مجموعة أدوات لنظام Android تجمع إدارة الملفات وتحليل مساحة التخزين، وتشغيل الوسائط، وتعديل الصور، وقراءة المستندات، وأدوات الخصوصية المحلية داخل تجربة واحدة تدعم العربية من اليمين إلى اليسار والإنجليزية.</p>
  <p>تنقّل بين خمسة أقسام رئيسية، وابحث عن الأداة المناسبة مباشرة من واجهة التطبيق.</p>
</div>

<div align="center">
  <img src="docs/showcase/ar-Files.png" width="35%" alt="واجهة الملفات باللغة العربية">
  <img src="docs/showcase/ar-Protection.png" width="35%" alt="واجهة الحماية باللغة العربية">
  <p><sub>صور فعلية من النسخة الهندسية الداخلية · Android 15</sub></p>
</div>

## Project availability

**Version 13 is an internal engineering preview, not a production release.** The captured screens demonstrate the interface as tested in Build 157; newer development builds may differ. Review and qualification are ongoing, and the gallery does not establish complete end-to-end or physical-device acceptance.

- [GitHub Releases](https://github.com/nexvary/Nexvary-Tool-Box/releases) — check here for officially published packages when available.
- [Report an issue](https://github.com/nexvary/Nexvary-Tool-Box/issues) — share feedback without personal files, credentials or vault contents.

<details>
<summary><strong>Engineering and source information</strong></summary>

The public default branch retains the historical v12.4.0 source snapshot and Android release gate. Version 13 development and the screenshots above come from internal engineering work. This README update does not promote any internal build or alter application source.

- [Source import status](SOURCE_IMPORT_STATUS.md)
- [Button action and navigation QA](QA_BUTTON_GATE.md)
- [Android release gate workflow](.github/workflows/android-ci.yml)

The original source-level QA gate covers Android 15 (target SDK 35), Arabic RTL and English, subpage Back navigation, home Back/Exit locking and closing the app task, non-overlapping controls, official contact destinations, and removal of the out-of-scope Quran module. The gate is not evidence of complete runtime acceptance.

</details>

---

<div align="center">
  <img src="docs/showcase/nexvary-seal.webp" width="76" alt="NEXVARY Inc.">

  <h3>Connect with NEXVARY Inc.</h3>
  <p>
    <a href="https://nexvary.com/"><strong>nexvary.com</strong></a> &nbsp;·&nbsp;
    <a href="https://nexvary.net/">nexvary.net</a> &nbsp;·&nbsp;
    <a href="mailto:info@nexvary.com">Email</a>
  </p>
  <p>
    <a href="https://www.youtube.com/@NexvaryInc">YouTube</a> &nbsp;·&nbsp;
    <a href="https://www.facebook.com/share/14p9krEn5ij/">Facebook</a> &nbsp;·&nbsp;
    <a href="https://x.com/Nexvary">X</a> &nbsp;·&nbsp;
    <a href="https://github.com/nexvary">GitHub</a>
  </p>
  <p><sub>NEXVARY Tool Box · A product by NEXVARY Inc.</sub></p>
</div>
