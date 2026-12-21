# Build 155 to 156

Build 155 had 90 activity declarations. The initial lock opened AllInOneHubActivity, with five accordion sections. MainActivity performed storage scanning. The search index exposed some category screens and contained repeated targets. Opening the same action via search and a card now uses the same registry entry. Seven category activities were retired, SafetyHub became the standalone report action, and ImagePreview was added. The 84 activities include pickers, detail screens, the lock and shared pages.

Counts below are code-path taps after unlock, excluding the system picker and mandatory confirmations. Scrolling distance, typing and time are separate. Counts for the old layout use the initial accordion state. The starting point for the new layout is Files.

|Action|155 path|156 path|
|---|---|---|
|Open file|Documents, file hub, choose (3)|Open file (1)|
|Read PDF directly|Documents, file hub, choose, continue (4)|Documents, Read PDF (2)|
|Basic editor|Images, editor (2)|Edit, Edit photo (2)|
|Preview without editing|Routed into editor|Media, View photos (2)|
|File vault|Quick vault (1)|Protection, File vault (2)|
|Audio extraction|Audio, extraction, choose (3)|Edit, extraction, choose (3)|
|Merge PDF|Images, PDF tools, merge after an initial pick (3)|Edit, Merge PDFs (2)|
|Storage|Storage, cleaner (2) with automatic permission logic|Analyze storage (1), then choose scan (2)|
|Exit|Company, exit (2)|Menu, lock and exit (2)|

The optional frequent tools list contains shortcuts only. Safety confirmation remains on the universal file route. The reader cards select a typed URI directly. Search only indexes the two tool labels, aliases, IDs and sections. The program does not query stored file names or clipboard content for suggestions. The legacy archive workflow and the repository workflow were reviewed. Only the checked-out Gradle project builds the internal variant.
