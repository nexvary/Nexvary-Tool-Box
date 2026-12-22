# Build 158 qualification

Read [baseline](BASELINE-158.md), [acceptance](../../navigation/ACCEPTANCE-158.md), [tools](TOOLS-MATRIX-158.md), [actions](ACTION-MATRIX-158.md) and [security](SECURITY-REVIEW-158.md). Run `python3 tools/qualify158.py` from the repository root. The action table keeps every original ID. The callback-site CSV is a separate static review queue. Multiple sites may implement one control. It does not add verified actions.

## How to interpret the evidence

One GitHub Actions run is the unit for Android totals. [Job ledger](results/runs.csv) preserves earlier failures and skipped jobs. Counts are method executions across APIs, including repeats of the same test. The public lab uses a disposable debug identity. The owner's package was verified separately. The source SHA in each matrix identifies the production-code revision. Later commits add validation, instrumentation and records. Receipt and history checks use the signed package or the baseline, as appropriate.

In run 51055366901, 378 executions passed across APIs 29 through 36. Four shorter suites ran 15 tests each. API 29 and 31 ran 79 each, 35 and 36 ran 80 each. The earlier media test checked subtitles before the new asynchronous read completed. The wait now checks the cue result. Earlier failed runs also exposed an obsolete dependency assumption, validation drift, timing failures and half-pixel rounding. See the per-run excerpts and individual commits. The optional endurance job succeeded on d376a47 before the last collage and rounding fixes. Its 8,248 transitions and 1,650 vault visits in two hours are a five-card stress sample. They cannot establish fleet stability or eight-hour durability.

The control inventory distinguishes reaching a screen, dispatch, execution and independent checks. L4 applies only to the named operation under the recorded input conditions. For example, saving a PNG and checking its size, decoded pixels and source digest does not qualify every editing parameter. The nine editor journeys substitute the external picker callback. QR validation decodes a new image with ZXing, a distinct decoder path in the same library. Android field verification remains pending. Evidence counts in acceptance are minimum checks, environments or fixtures for each requirement, never additive.

## Timing boundaries

[PDF measurements](PERFORMANCE-158.csv) use milliseconds. A first result of -1 means no hit. Session rows reuse extracted text. Mixed rows measure the UI. The other rows instrument the search engine. Compare only similar workloads. The historical 91,994 ms sample came from software emulation. A CI time on a different host cannot establish an 80% improvement there. Startup percentiles use only actual launch states matching the requested state. See individual LAUNCH158 rows for mismatches. Memory snapshots and janky frame counts depend on the runner and observation window.

The [lint register](LINT-158.csv) records each of ten previous warnings and the limited visibility rationale. No global lint baseline was added. See [unit results](results/unit.csv) and [soak samples](results/soak.tsv). Fresh upgrades or additional owner-only captures after the ledger cutoff are included separately in the delivery evidence.

## Extended run 51055710044

Both API 35 and 36 reached all 71 destinations via cards, with synthetic picker responses. The run finished with 381 successful executions and a timeout on API 36 waiting for a replacement activity during repeated rotation. The display driver now chooses the opposite of the observed orientation, allows a transition to settle, and reissues a pending request when necessary. Each of 50 iterations still requires a distinct resumed instance, the opposite orientation, the retained tab and query, focus, and a cancelled result. The final CI run is linked in draft PR 2. An individual successful method in a failed run certifies only the assertions it actually completed.

On API 35 the 30 cold launches had median 717 ms and P95 822 ms. The warm set of 30 had median 117 ms. Of 100 hot requests, 99 were classified as hot with median 49 ms. The unknown launch is excluded. On API 36 the cold, warm and hot medians were 1075, 222 and 54 ms. Both measured event windows recorded zero app ANR or crash events. Local Android 12 encountered emulator system service restarts during upgrades. A system restart is not a successful continuity test.
