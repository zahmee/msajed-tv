# شاشة المسجد — Msajed TV

[العربية](#العربية) · [English](#english)

![التصميم التراثي](docs/images/design-classic.jpg)

<a id="العربية"></a>

<div dir="rtl">

تطبيق مجاني ومفتوح المصدر يعرض مواقيت الصلاة على شاشة التلفزيون في المسجد، وله شاشات خاصة بالجوال. يعمل دون إنترنت، ويُضبط على التلفزيون كله بالريموت، بلا حساب ولا إعلانات ولا اشتراك.

صُمم لمساجد المملكة العربية السعودية، ويحسب المواقيت على الجهاز نفسه بطريقة أم القرى.

## التحميل والتثبيت

**[تحميل أحدث نسخة](https://github.com/zahmee/msajed-tv/releases/latest/download/Msajed-TV.apk)** · [دليل التثبيت والتحديث](docs/install.md) · [كل النسخ والجديد فيها](https://github.com/zahmee/msajed-tv/releases)

١. حمّل الملف، وانقله إلى التلفزيون بذاكرة فلاش أو من الجوال.

٢. افتحه على التلفزيون ووافق على التثبيت.

٣. اكتب اسم المسجد، واختر مكانه، وحدد أوقات الإقامة، ثم احفظ.

عند صدور نسخة جديدة ثبّتها فوق القديمة، فتبقى إعداداتك كما هي.

## لماذا هذا المشروع؟

أغلب المساجد ليس فيها إنترنت، وكثير من شاشات المواقيت مكلفة أو تحتاج إلى متابعة. هذا التطبيق يحوّل أي تلفزيون أو جهاز عرض يعمل بنظام أندرويد إلى شاشة مسجد تعمل وحدها طوال اليوم.

## كيف تعمل الشاشة خلال اليوم

١. **الشاشة الرئيسية:** الساعة، والتاريخ الهجري والميلادي، واسم المسجد، ومواقيت الأذان والإقامة والشروق، والوقت المتبقي على الأذان القادم.

٢. **قبل الأذان:** عد تنازلي مع آية أو دعاء.

٣. **عند الأذان:** تنبيه مرئي باسم الصلاة. لا يصدر صوت، لأن المؤذن هو من يرفع الأذان.

٤. **انتظار الإقامة:** عد تنازلي للإقامة مع نصوص متغيرة.

٥. **أثناء الصلاة:** شاشة سوداء فيها ساعة خافتة فقط، حتى لا تشغل المصلين.

٦. **بعد الصلاة:** أذكار ما بعد الصلاة كاملة بمراجعها، ثم أذكار الصباح بعد الفجر وأذكار المساء بعد العصر، لمن يفعّلها. وبعدها تعود الشاشة الرئيسية.

وليوم الجمعة شاشة خاصة بالخطبة، وفي رمضان يتأخر العشاء نصف ساعة تلقائيًا. ويمكن تعتيم الشاشة وقت خلو المسجد، ليلًا وبعد الشروق، فتعود وحدها قبل الأذان بساعة. تعرض وقتها الساعة والأذان القادم والتاريخ بضوء خافت، وتتنقل في الشاشة.

<table>
  <tr>
    <td align="center"><img src="docs/images/screen-before-adhan.jpg" alt="شاشة ما قبل الأذان" width="400"><br>قبل الأذان</td>
    <td align="center"><img src="docs/images/screen-adhan.jpg" alt="شاشة الأذان" width="400"><br>عند الأذان</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/screen-iqama.jpg" alt="شاشة انتظار الإقامة" width="400"><br>انتظار الإقامة</td>
    <td align="center"><img src="docs/images/screen-prayer.jpg" alt="شاشة الصلاة" width="400"><br>أثناء الصلاة</td>
  </tr>
</table>

## المزايا

**المواقيت والتاريخ**

- حساب المواقيت على الجهاز بطريقة أم القرى، مع تعديل بالدقائق لكل صلاة عند الحاجة.
- الإقامة بعدد دقائق بعد الأذان أو بساعة ثابتة، لكل صلاة على حدة.
- مدة مستقلة لشاشة كل صلاة، ولصلاة الجمعة وخطبتها.
- تقديم بداية الشهر الهجري أو تأخيرها يومًا عند إعلان الرؤية.

**الإعلانات والأذكار**

- شريط أسفل الشاشة لإعلانات المسجد. لكل إعلان أيامه: كل يوم، أو يوم في الأسبوع، أو تاريخ هجري يتكرر كل سنة.
- إعلانات وصور على كامل الشاشة تتناوب مع الشاشة الرئيسية، مع بقاء الساعة والوقت المتبقي على الأذان.
- أذكار ما بعد الصلاة كاملة، وما يخص الفجر والمغرب يظهر بعدهما فقط.
- أذكار الصباح والمساء بمراجعها، واستُبعد منها ما ضُعّف أو اختُلف فيه.
- تذكير بصيام الغد من عصر اليوم السابق: الاثنين والخميس، والأيام البيض، وعرفة، وعاشوراء، وستة شوال.
- وقت صلاة العيد في الشريط قبيل العيدين، ووقت الضحى ومنتصف الليل وثلثه الأخير.
- شريط أسفل الشاشة يمتلئ حتى الأذان القادم، ويتدرج من الأزرق إلى الأحمر كلما اقترب.
- يحمرّ عداد الإقامة في آخر ٩٠ ثانية، مع صوت قصير اختياري لإغلاق الجوال.

<table>
  <tr>
    <td align="center"><img src="docs/images/announcement.jpg" alt="شريط الإعلانات أسفل الشاشة" width="400"><br>شريط الإعلانات</td>
    <td align="center"><img src="docs/images/screen-adhkar.jpg" alt="شاشة أذكار ما بعد الصلاة" width="400"><br>أذكار ما بعد الصلاة</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/slide.jpg" alt="إعلان على كامل الشاشة" width="400"><br>إعلان على كامل الشاشة</td>
    <td align="center"><img src="docs/images/screen-morning.jpg" alt="شاشة أذكار الصباح" width="400"><br>أذكار الصباح</td>
  </tr>
</table>

**المكان**

- أكثر من أربعة آلاف مدينة ومركز وقرية وحي في المملكة، مع بحث بالاسم، وكلها داخل التطبيق.
- تحديد الموقع تلقائيًا، أو كتابة إحداثيات المسجد بدقة.

**المظهر**

- ثمانية تصاميم تشمل التراثية والليلية والمضيئة والرواق والزليج، وثلاثة تصاميم ليلية مستوحاة من الرواق، هي رواق الهلال ورواق المنارة ورواق الفانوس.
- اختيار شكل التاريخ الهجري والميلادي، وأحجام الخط، وشكل الأرقام.
- خط عربي داخل التطبيق، فيظهر النص بالشكل نفسه على كل الأجهزة.

**الاعتمادية**

- حركة خفيفة للصورة كل عدة دقائق تقلل احتراق البكسلات.
- يعود وحده بعد انقطاع الكهرباء، إذا مُنح صلاحية التشغيل التلقائي.
- يعمل كشاشة رئيسية للجهاز، في الأجهزة التي تسمح بذلك.
- تُنقل إعداداته إلى جهاز آخر بذاكرة فلاش، دون إنترنت.
- يتحقق من ساعة الجهاز، ولا يعرض المواقيت إذا شك في صحتها حتى يؤكدها المستخدم.
- يُبقي الشاشة مضاءة، ولا يخرج منها زر الرجوع إلا بضغطتين متتاليتين، حتى لا تُغلق بالخطأ.

## على الجوال

الملف نفسه يُثبَّت على الجوال، ويفتح عليه بشاشات تناسب اللمس:

- **المواقيت:** عد تنازلي للأذان ثم للإقامة، وجدول اليوم مع التنقل بين الأيام.
- **الأذكار:** أذكار ما بعد الصلاة والصباح والمساء بمراجعها.
- **الإعدادات:** المكان، وإقامة مسجدك، والتاريخ الهجري، والألوان. تُحفظ فورًا.
- **عرض شاشة المسجد** كما تظهر على التلفزيون.

لا يرسل التطبيق تنبيهات، ولا يؤذّن، ولا يتحكم الجوال في التلفزيون.

<table>
  <tr>
    <td align="center"><img src="docs/images/phone-times.jpg" alt="المواقيت والعد التنازلي على الجوال" width="240"><br>المواقيت</td>
    <td align="center"><img src="docs/images/phone-adhkar.jpg" alt="الأذكار على الجوال" width="240"><br>الأذكار</td>
    <td align="center"><img src="docs/images/phone-settings.jpg" alt="الإعدادات على الجوال" width="240"><br>الإعدادات</td>
  </tr>
</table>

## التصاميم

<table>
  <tr>
    <td align="center"><img src="docs/images/design-night.jpg" alt="التصميم الليلي" width="400"><br>الليلية</td>
    <td align="center"><img src="docs/images/design-light.jpg" alt="التصميم المضيء" width="400"><br>المضيئة</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/design-riwaq.jpg" alt="تصميم الرواق" width="400"><br>الرواق</td>
    <td align="center"><img src="docs/images/design-zellij.jpg" alt="تصميم الزليج" width="400"><br>الزليج</td>
  </tr>
</table>

### الشريط والتعتيم

<table>
  <tr>
    <td align="center"><img src="docs/images/approach-bar.jpg" alt="شريط من الأزرق إلى الأحمر أسفل الشاشة" width="400"><br>شريط الوقت المتبقي للأذان</td>
    <td align="center"><img src="docs/images/screen-rest.jpg" alt="شاشة سوداء فيها ساعة وأذان قادم وتاريخ بضوء خافت" width="400"><br>التعتيم وقت خلو المسجد</td>
  </tr>
</table>

### أروقة ليلية

<table>
  <tr>
    <td align="center"><img src="docs/images/design-riwaq-crescent.jpg" alt="هلال فضي فوق عقود كحلية" width="280"><br>رواق الهلال</td>
    <td align="center"><img src="docs/images/design-riwaq-minaret.jpg" alt="قبة ومئذنتان بالذهبي على خلفية خضراء" width="280"><br>رواق المنارة</td>
    <td align="center"><img src="docs/images/design-riwaq-lantern.jpg" alt="فانوس نحاسي فوق عقود بنفسجية" width="280"><br>رواق الفانوس</td>
  </tr>
</table>

## الإعدادات

كل الإعدادات في تبويبات تُستخدم بأسهم الريموت: المسجد، الإقامة، الشاشات، الإعلانات، المظهر، التاريخ، الخط، المواقيت، النظام. وفي آخر تبويب النظام صفحة «حول التطبيق»، وفيها رقم الإصدار وتاريخه والجهة المطوّرة.

لفتحها من شاشة العرض اضغط مطوّلًا على زر موافق في الريموت.

<table>
  <tr>
    <td align="center"><img src="docs/images/settings-announcements.jpg" alt="تبويب الإعلانات" width="400"><br>تبويب الإعلانات</td>
    <td align="center"><img src="docs/images/settings-date.jpg" alt="تبويب التاريخ" width="400"><br>تبويب التاريخ</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/settings-place.jpg" alt="اختيار المكان" width="400"><br>اختيار مكان المسجد</td>
    <td align="center"><img src="docs/images/settings-system.jpg" alt="تبويب النظام" width="400"><br>التشغيل ونقل الإعدادات</td>
  </tr>
</table>

## الجهاز المناسب

- للمسجد: تلفزيون أو جهاز عرض بنظام أندرويد ٨ أو أحدث، مع ريموت.
- للاستخدام الشخصي: جوال أو جهاز لوحي بنظام أندرويد ٨ أو أحدث.
- إذا كان المسجد بلا إنترنت فاختر جهازًا فيه بطارية للساعة الداخلية. بدونها قد تخطئ الساعة بعد انقطاع الكهرباء، فيطلب التطبيق تأكيد الوقت قبل عرض المواقيت.

## حالة المشروع

المشروع في مرحلة تجريبية:

- قارن المواقيت بتقويم أم القرى في مدينتك قبل الاعتماد عليها، ولا تعتمد على الشاشة وحدها في رفع الأذان.
- قورنت الآيات والأحاديث والأدعية بمصادرها، ونتيجتها في [صفحة مراجعة النصوص](docs/texts-review.md). هذه مقارنة بالمصادر، وليست إجازة شرعية من عالم.
- بقي ٥٠١ مركز رسمي لم نجد له موقعًا مؤكدًا، وأسماؤها في [قائمة المراكز الناقصة](docs/places-missing.md). من لم يجد مكانه يختار الأقرب ثم يكتب إحداثيات المسجد.
- الخطوات القادمة في [قائمة الميزات المقترحة](docs/features-backlog.md)، وطريقة نشر النسخ في [دليل النشر](docs/releasing.md).

## الخصوصية

- لا يطلب التطبيق صلاحية الإنترنت أصلًا، فلا يستطيع إرسال أي بيانات.
- لا حسابات ولا إعلانات ولا تتبع، والإعدادات محفوظة على الجهاز وحده.
- صلاحية الموقع اختيارية وتقريبية، وتُستخدم فقط عند الضغط على زر تحديد الموقع.
- صلاحية الصور اختيارية، وتُطلب فقط عند إحضار صور المسجد أو استعادة الإعدادات، لأنها تُحفظ داخل صورة. ينسخ التطبيق صور مجلد واحد باسم محدد، ولا ينسخ غيرها.

التفاصيل في [سياسة الخصوصية](PRIVACY_POLICY.md).

## المساهمة

المشروع مفتوح للجميع، وأكثر ما يفيدنا:

- الإبلاغ عن فرق في المواقيت، مع ذكر المدينة والتاريخ والصلاة.
- إرسال أسماء القرى والمراكز الناقصة مع مواقعها.
- مراجعة النصوص الشرعية بمصادرها.
- تجربة التطبيق على أجهزة مختلفة، وتحسين الشيفرة.

افتح بلاغًا في صفحة البلاغات، أو أرسل تعديلك مباشرة.

## الرخصة

الشيفرة متاحة للجميع مجانًا برخصة [MIT](LICENSE): استخدمها وعدّلها وانشرها كما تشاء، مع إبقاء نص الرخصة.

قائمة الأماكن والخط العربي من مصادر مفتوحة تشترط ذكرها، والتفاصيل في [إشعارات المصادر](THIRD_PARTY_NOTICES.md).

</div>

---

<a id="english"></a>

## English

Msajed TV is a free, open-source prayer-times display for mosque TVs. It runs on Android TV and Google TV, works fully offline, and is set up entirely with the remote. On a phone or tablet the same file opens touch screens with the times, the adhkar and the settings. No account, no ads, no subscription.

It is made for mosques in Saudi Arabia: times are calculated on the device with the Umm al-Qura method. The interface is in Arabic.

### Download

**[Download the latest APK](https://github.com/zahmee/msajed-tv/releases/latest/download/Msajed-TV.apk)** and open it on the TV (USB drive, or a file-transfer app such as Send files to TV). Allow installing from that file manager when asked. To update, install the new APK over the old one: the settings are kept. The app never goes online, so it cannot update itself; to hear about new versions choose Watch → Custom → Releases on this page.

### What the screen shows

| Phase | Display |
|---|---|
| Normal | Clock, Hijri and Gregorian dates, mosque name, adhan and iqama times, sunrise, time left to the next adhan, announcements bar |
| Before the adhan | Countdown with a verse or supplication |
| Adhan | Visual notice only, since the muezzin calls live |
| Waiting for the iqama | Countdown with rotating texts |
| Prayer | Black screen with a dim clock |
| After the prayer | Optional full set of adhkar with references, morning adhkar after Fajr and evening adhkar after Asr, then back to normal |
| Empty mosque | Optional dark screen at night and after sunrise, until an hour before the adhan: a dim clock, the next adhan and the date, moving around |

Friday has its own khutbah screen, and Isha moves 30 minutes later in Ramadan.

### Features

- Iqama per prayer: minutes after the adhan, or a fixed clock time
- Separate prayer-screen duration for each prayer and for Jumuah
- Minute corrections per prayer, and a one-day shift of a Hijri month after an announced sighting
- 4,049 built-in Saudi places with search, plus location detection and manual coordinates
- Up to ten messages, in a bar or full screen, each shown daily, on one weekday, or on a Hijri date every year
- Up to 30 pictures, brought from a folder named `Msajed` on a USB drive or the device, taking turns with the home screen
- Optional reminders of recommended fasts, the Eid prayer, and the times of Duha, midnight and the last third of the night
- Bar that fills until the next adhan and turns from blue to red as it comes near
- Small shift of the picture every few minutes against burn-in
- Red countdown in the last 90 seconds before the iqama, with an optional short sound for phones
- Settings carried to another device on a USB drive
- Can be the home screen of the device, where the device allows it
- Eight designs including three night variants of Riwaq, plus date formats, text sizes and digit styles
- Starts again by itself after a power cut, once the permission is granted
- Hides prayer times until the device clock can be trusted
- No `INTERNET` permission, so the app cannot send data anywhere

### Status

The app is in its trial phase. Compare the times with the official Umm al-Qura calendar for your city before relying on them. The Quran, hadith and supplication texts were compared with their sources ([review, in Arabic](docs/texts-review.md)); a scholar has not approved them. For mosques without internet, use a device with a battery-backed clock (RTC).

### Build and install

Requirements: JDK 21, Android SDK Platform 37, and an Android TV device, phone or emulator running Android 8.0 (API 26) or later.

Run the tests and build a debug APK on Windows:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

On Linux or macOS:

```bash
./gradlew testDebugUnitTest assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

To install on a TV over Wi-Fi from Windows, turn on wireless debugging on the TV, then:

```powershell
.\scripts\connect-tv.ps1 -Ip <TV address> -Port <port>
.\scripts\install-tv.ps1
```

`install-tv.ps1` also grants the permission needed to start after a power cut. To sign release builds, copy `keystore.properties.example` to `keystore.properties` and fill in your own key.

### Technology

Kotlin, Jetpack Compose for TV, DataStore, and [adhan2](https://github.com/batoulapps/adhan-kotlin) for the astronomical calculation. The prayer logic in `domain/` is pure Kotlin and covered by unit tests.

| Path | Contents |
|---|---|
| `app/src/main/java/com/msajed/tv/domain` | Prayer times, screen phases, Hijri calendar, places, announcements |
| `app/src/main/java/com/msajed/tv/ui` | TV screens and settings |
| `app/src/main/java/com/msajed/tv/data` | Saved settings and displayed texts |
| `tools` | Builds the places list |
| `scripts` | Connects to a TV, installs the app, publishes releases |

### Contributing

Issues and pull requests are welcome, especially reports of wrong times (city, date, prayer), missing places, reviews of the religious texts, and tests on other devices.

### License

Code: [MIT](LICENSE). The places list is built from GeoNames (CC BY 4.0), Wikidata and OpenStreetMap data, and the bundled font is Noto Naskh Arabic (OFL 1.1); see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
