# استرجاع وبناء النسخة الداخلية
من النسخة المستنسخة على فرع feature/toolbox-13-navigation استخدم JDK 17 وSDK 35 وأدوات البناء 35 وGradle Wrapper 8.9.

```sh
python3 tools/validate.py
python3 tools/check_ui_actions.py
python3 tools/qualify157.py
./gradlew --no-daemon clean assembleInternalDebug assembleInternalDebugAndroidTest testInternalDebugUnitTest lintInternalDebug -I tools/sbom157.gradle :app:sbom157
apksigner verify --verbose --print-certs app/build/outputs/apk/internal/debug/*.apk
```

للاسترجاع دون اتصال بالمستودع استخدم git clone -b feature/toolbox-13-navigation NEXVARY-Tool-Box-157-Git.bundle restored. تنزيل التبعيات لأول مرة يحتاج اتصالًا. توقيع debug جديد لا يحدّث التثبيت السابق. تحقّق من SHA256SUMS ومن الشهادة الواردة في UPGRADE-157.md. استخدم ملف المالك فقط لتجربة الترقية بعد حماية البيانات. أمر التثبيت على محاكي مختبر متوافق هو
```sh
adb install -r NEXVARY-Tool-Box-13.0.0-Internal-157.apk
```
لا تُشغّل اختبارات التهيئة على بيانات حقيقية، ولا تستخدم إزالة التطبيق أو مسح بياناته كعلاج. لم تُنقل مفاتيح إلى المستودع. لا يُدمج طلب السحب ولا تتغير الخصوصية تلقائيًا. ملفات البوابة مؤقتة، احتفظ بحزمة المالك وSHA256SUMS خارجها.
