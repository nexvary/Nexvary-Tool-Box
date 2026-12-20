# Nexvary Tool box v12.4.0 — Release Gate Report

## Button and click-action audit
- XML Buttons audited: 231
- Explicit clickable non-button rows audited: 5
- Buttons missing Java references: 0
- Buttons without click/binder evidence: 0
- Clickable rows without action evidence: 0
- Missing navigation target classes: 0
- Duplicate XML IDs: 0

## Back / Exit gate
- Normal subpage Back path: present via `super.onBackPressed()`.
- Real home Back path: clears `SessionGuard.unlocked` and calls `finishAffinity()`.
- Explicit Exit button: bound and performs the same session lock + `finishAffinity()`.
- Old repeated-home-toast path: absent.

## Quran removal gate
- Quran Java classes: 0
- Quran layouts: 0
- Quran assets: 0
- Quran manifest activities: 0
- Quran/Mushaf source/resource references: 0

## Structural validation
- Android XML parse issues: 0
- Missing Arabic string parity entries: 0
- Forbidden permissions audited: 0
- Whole-tree Java parser syntax hits: 0
- `tools/validate.py`: PASS
- `tools/check_ui_actions.py`: PASS

## Important verification boundary
This report proves source-level wiring and structural consistency. A physical/emulator runtime tap-through still requires a successful Android SDK build and runtime environment. GitHub Actions is the intended next build gate so runtime claims are not made from static analysis alone.
