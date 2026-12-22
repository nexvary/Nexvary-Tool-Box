# Internal 159

- Baseline restored independently and validated. Preserve all prior branches. No field device attached. Only synthetic fixtures.
- WP5/7. Added complete authenticated readback of staged vault writes, interrupted input and collision tests, 6/100/500/1000 datasets and an opt-in 100-entry migration fixture. Provider exports reopen after rename. Test execution pending.
- WP1/4/5/6. Directory queries moved off the UI thread. SAF lists are cancellable. A new comparison supersedes the previous request. Search sessions invalidate document revisions. Added a 25-page fixture, clipboard sensitivity guard, session, bilingual message and vault picker tests. Awaiting platform results.
- WP5/9. Non-blocking PIN and recovery verification rejects stale callbacks after pause. Opt-in signed migration and endurance tests require a disposable unconfigured installation. No secrets in metrics.
- WP1/2/3. Handle unknown length and empty duplicates using observed bytes, reject partial scans, move histogram and palette computation off the UI thread, validate resize bounds and protect one-pixel crops. First local run before this batch passed 27 unit cases with zero lint findings. Rebuild required.
