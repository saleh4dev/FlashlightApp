# كشاف — تطبيق فلاش لأندرويد (Kotlin)

تطبيق أندرويد حديث وخفيف لتشغيل الفلاش بلغة **Kotlin** وواجهة **Jetpack Compose (Material 3)**.

## تحميل التطبيق مباشرة (APK)

- **الإصدار الأول v1.0.0:** [تحميل FlashlightApp-v1.0.0.apk](https://github.com/saleh4dev/FlashlightApp/raw/main/releases/FlashlightApp-v1.0.0.apk)

## المميزات

- **تشغيل / إيقاف فوري** باستخدام `CameraManager.setTorchMode` (يدعم Android 6.0+ ولا يتطلب إذن الكاميرا `CAMERA`).
- **التحكم في شدة الإضاءة** تلقائياً على أجهزة Android 13+ التي تدعم مستويات سطوع متعددة للفلاش.
- **وضع الوميض (Strobe)** مع شريط للتحكم بالسرعة من 1 إلى 10 ومضات في الثانية.
- **وضع إشارة الطوارئ (SOS)** بنمط مورس الدولي (`··· --- ···`) مع مؤشر بصري حي للإشارة.
- **مصباح الشاشة (Screen Light)** بثلاثة ألوان (أبيض، دافئ، أحمر) مع رفع سطوع الشاشة تلقائياً كبديل للأجهزة التي لا تحتوي على فلاش.
- **مزامنة تلقائية لحالة الفلاش** عبر `TorchCallback` (يتحدث التطبيق تلقائياً إذا أغلقت/شغّلت الفلاش من الإعدادات السريعة).
- **واجهة عربية (RTL)** مع دعم اللغة الإنجليزية وتصميم داكن مناسب لشاشات OLED.

## هيكل المشروع

```text
FlashlightApp/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/flashlight/app/
│       │   │   ├── MainActivity.kt          # النشاط الرئيسي وإدارة الأوضاع ودورة الحياة
│       │   │   ├── FlashlightController.kt  # التحكم في الفلاش عبر Camera2 API
│       │   │   ├── MorseSos.kt              # تسلسل إشارة الطوارئ SOS
│       │   │   └── ui/
│       │   │       ├── FlashlightScreen.kt  # واجهة التطبيق بـ Jetpack Compose
│       │   │       └── theme/Theme.kt       # الألوان والثيم الداكن
│       │   └── res/                         # النصوص (عربي/إنجليزي) والأيقونات
│       └── test/
│           └── java/com/flashlight/app/
│               └── MorseSosTest.kt          # اختبارات الوحدة لتسلسل SOS
├── build.gradle.kts
└── settings.gradle.kts
```

## التشغيل والبناء

### عبر Android Studio
1. افتح Android Studio واختر **Open** ثم حدد مجلد `FlashlightApp`.
2. انتظر انتهاء **Gradle Sync**.
3. وصّل هاتفك أو اختر محاكياً واضغط **Run**.

### عبر سطر الأوامر
```bash
gradle testDebugUnitTest assembleDebug
```
ستجد ملف APK الناتج في:
```text
app/build/outputs/apk/debug/app-debug.apk
```
ولتثبيته مباشرة على هاتف متصل عبر USB:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
