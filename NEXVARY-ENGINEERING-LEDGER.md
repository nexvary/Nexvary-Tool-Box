# Engineering ledger

| Revision | Change | Evidence |
|---|---|---|
| 177883f | Baseline, draft #3. Preserves all six observed branch tips. | [Audit](docs/upgrade160/BASELINE-AUDIT.md) |
| 278594c | Fixed inventory snapshot and risks. | [Tools](docs/upgrade160/TOOLS-INVENTORY.csv) |
| 63ad675 | Internal 160 safety, selection, coverage, grant reuse, layout and session changes. | [First gate](https://github.com/nexvary/Nexvary-Tool-Box/actions/runs/51961584577). Local JVM tests passed. Unchanged SAF target incorrectly rejected on emulators. |
| e4aab20 | Handle known tree URIs directly. Include Seal 14, local guides, static coverage and visual test collection. | [Retest](https://github.com/nexvary/Nexvary-Tool-Box/actions/runs/51962099756), [JVM cases](docs/qualification/160/JVM-RESULTS.csv), [owner report](docs/qualification/160/OWNER-REPORT-AR.md) |
| 9d3d1a2 | Removed the attribution in both locales. Verified compiled resources and rebuilt. | [Debug package identity](docs/qualification/160/ARTIFACT.txt) |

The selected seal is the owner-provided palace design dated 2026. Source PNG SHA-256 is `66e833e777b230adb8b8d802523bd58e9f99c2edea2d0fb18207fdf5dc1d19a3`. Only the 640 × 640 display WebP belongs in this branch. The previous company graphic and launcher remain available. No raw corporate archives, signing keys or APKs belong in Git.

Reproduce the local checks with JDK 17, SDK 35 and build tools 34 and 35.

```sh
for gate in validate check_ui_actions qualify157 qualify158 qualify159 guide160; do python3 "tools/$gate.py" || exit 1; done
./gradlew testInternalDebugUnitTest assembleInternalDebug assembleInternalDebugAndroidTest lintInternalDebug -I tools/sbom160.gradle :app:sbom160
```

The matrices distinguish partial device evidence from full acceptance. ANDROID-RESULTS.csv is a snapshot from e4aab20. The subsequent edit only affects two text resources. A successful card route, JVM case or earlier build cannot independently certify a tool. The provisional release decision remains HOLD. See [resume state](NEXVARY-ENGINEERING-RESUME.json).

## البناء 161

- نجح تشغيل 51962886079 للبناء 160 على API 29–34. احتفظنا بفشل تنظيف ملفات الخزنة الوسيطة بعد انقطاع الكتابة على 35 و36.
- أضاف 2bd45e9 إدارة ملفات الكتابة النشطة وفحص الوحدات والمجلدات والفهرس الاختياري والمقارنة الكاملة وحماية الحذف. تشغيل المحاكيات 51975233409 يخص هذا المصدر.
- أضاف c31195f تنبيه إعادة الفحص بعد الانقطاع وتقدير زمن الخطوة ومراقبة تغيّر الوسائط. نجح البناء و50 اختبار وحدة. راجع [تقرير التحقق](docs/qualification/161/OWNER-REPORT-AR.md).
- يبقى قرار الإنتاج معلّقًا. لم تتغير هوية القناة الأصلية أو مفاتيح التوقيع.
- أخفق فحص الصورة المقصوصة في 51975233409 على 33 و34. أصلح ee7b02c أخذ عينات التدرج واجتاز 51 اختبار وحدة، ومطابقة محاكيات Android مطلوبة.

## البناء 162

نجح اختبار القص في عينة 161 من التشغيل 51975606242 على 30 و32 و33 و34. تضم العينة 118 تنفيذًا. أضاف 33a7337 لوحة التحكم والمفضلة وتبديل المظهر والفحص الشامل. نجح التجميع المحلي و51 اختبار وحدة. راجع [تقرير 162](docs/qualification/162/OWNER-REPORT-AR.md). التحقق الميداني والترقيات والتأهيل الشامل ما زالت مطلوبة.

## البناء 163

اكتملت عينة 161 على 29–34 بنجاح 394 تنفيذًا. أظهر فحص لقطات 162 حاجة بطاقة الذاكرة لتسمية محلية. أضاف 98eab22 التسمية والبحث بموافقة ومجلدات فرعية ونسخًا إلى الوجهة المحددة. نجح البناء المحلي و54 اختبار وحدة. راجع [تقرير 163](docs/qualification/163/OWNER-REPORT-AR.md).

## البناء 164

اكتملت عينة 162 على 29–34 بنجاح 394 تنفيذًا. تحققت عينة 163 من نسخ ملف إلى مجلد فرعي على 30 و32 و33 و34. أضاف 337f06e تحويل الصور مع المعاينة والإيقاف وإعادة المحاولة. نجح البناء و57 اختبار وحدة. راجع [تقرير 164](docs/qualification/164/OWNER-REPORT-AR.md).

## البناء 165

44c28e1 · نجح 400 تنفيذ على 29–34 للبناء 163 و93 تنفيذًا ضمن عينة 164. أضاف 165 ترتيب صفحات PDF وتدويرها واستيراد الصور وتحسين المستندات ونجح 63 اختبار وحدة.

[تقرير البناء](docs/qualification/165/OWNER-REPORT-AR.md)

## البناء 166

c9f0a32 · نجح اختبار الصفحات المحمية وترتيب النسخة على API 34 في 165. أضاف 166 إزاحة توقيت الترجمة ومعاينتها وتصدير نسخة منفصلة. نجح 67 اختبار وحدة.

[تقرير البناء](docs/qualification/166/OWNER-REPORT-AR.md)
نجح اختبار الخزنة بعد قطع الكتابة على 35 و36 في 51975233409. أخفق تشغيل 166 رقم 51977902493 في الإعداد بسبب تغيير عارض في معرّف upload-artifact. استعدنا المعرّف وقارنّا جميع معرّفات الإجراءات مع البناء 160.

## البناء 167

dcfd658 · نجح 684 تنفيذًا في 161 على 29–36. عاد تشغيل 166 المصحح لاجتياز البناء. نجح بناء رفيق Windows على Linux ونقل بيانات اصطناعية بين Java و.NET عبر TLS في 167.

[تقرير البناء](docs/qualification/167/OWNER-REPORT-AR.md)

## البناء 168

1f60fbc · نجح بناء 168 محليًا و69 اختبار وحدة. تم فصل مدة التذكير عن قفل التطبيق وإضافة مؤشرات النظام ودليل ثنائي اللغة. أعيد تجهيز شهادة جلسة Windows لمزوّد نظام التشغيل.

[تقرير البناء](docs/qualification/168/OWNER-REPORT-AR.md)

نجح تشغيل Windows رقم 51979003590. تعثرت اختبارات واجهة في البناء 164 على API 35 بعد فقدان التركيز في vaultRows. أضاف d465998 النسخة المحمولة للإعدادات وقواعد الاقتراحات، ونجح 72 اختبار وحدة. لا يزال الاعتماد معلقًا.

### 168 · Synthetic upgrade gate
Rebuild pinned 155–159 sources with the ephemeral CI identity and check ten isolated API 29 routes to 168. Compare certificate, first installation, UID, preferences, favorites, PIN and 100 decrypted entries. Check fresh encrypted writes after reboot at 159 and 168. No owner key or owner upgrade. Results must be taken from the upgrade168 job. Retain the incomplete 159 field evidence and historical failures. HOLD.

First upgrade job 160713743812 verified the 159 → 168 route including both reboots, then stopped before the next VM boot because the runner lost /dev/kvm permissions. Reapply the runner ACL before each fresh emulator. A partial run cannot clear this gate.

Job 160717227102 passed 159 → 168 and launched the second VM. The newer runner assumed Kotlin classes absent from 155. Build the same harness and assets with each historical runner. All five historical app/test pairs compiled locally. No edits to production sources or signing.

Job 160720186084 completed four routes including 155 → 156 → 157 → 158 → 159 → 168. Host GL decoder aborted on guest reboot within 156 → 159 → 168. Use a cold boot with the same synced AVD disk, no snapshots, retaining checks of boot ID, install identity and data.
