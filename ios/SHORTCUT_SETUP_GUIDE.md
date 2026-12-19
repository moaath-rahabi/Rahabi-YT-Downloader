# دليل إنشاء ومشاركة اختصار Rahabi Downloader للآيفون (`Apple Shortcuts + a-Shell mini`)

هذا الدليل يوضح لك خطوة بخطوة كيف تبني اختصار **Rahabi Downloader** الرسمي على جهاز **iPhone** (مرة واحدة فقط خلال ~5 دقائق)، ثم تنسخ رابط **iCloud** الخاص به لتضعه في صفحة التحميل وتشاركه مع أي مستخدم آيفون مجاناً بدون سيرفر وبدون App Store.

> **لماذا هذا التصميم ذكي؟**  
> الاختصار نفسه خفيف وثابت (قشرة/Launcher)، وكل منطق التحميل والتوافق مع ألبوم الصور موجود داخل سكربت [`rahabi_ios.py`](rahabi_ios.py) على GitHub — يعني أي تحسين أو إصلاح مستقبلي تضيفه على GitHub يصل لجميع مستخدمي الآيفون بضغطة زر **«تحديث المحرك والسكربت»** دون إعادة تثبيت الاختصار!

---

## 1. المتطلبات (مرة واحدة على الآيفون)

1. حمّل تطبيق **`a-Shell mini`** المجاني من App Store (حجمه أقل من 250 MB ويحتوي جاهزاً على `Python 3` و`FFmpeg`).
2. تطبيق **`الاختصارات` (`Shortcuts`)** المثبّت أصلاً على الآيفون.

---

## 2. خطوات بناء الاختصار داخل Apple Shortcuts (~12 إجراء فقط)

افتح تطبيق **Shortcuts** واضغط **`+`** لإنشاء اختصار جديد وسمّهِ **`Rahabi Downloader`**.

### الخطوة 1: تفعيل الظهور في قائمة المشاركة (Share Sheet)
- اضغط أيقونة **`i` (التفاصيل / Details)** بالأسفل:
  - فعّل خيار **Show in Share Sheet** (إظهار في ورقة المشاركة).
  - من أنواع المدخلات (**Accepts**)، فعّل فقط: **URLs** و**Safari web pages** و**Text**.

### الخطوة 2: التقاط الرابط (من المشاركة أو من الحافظة)
1. أضف إجراء **If** (إذا):
   - الشرط: `Shortcut Input` → `has any value` (له أي قيمة).
   - بداخل `If`: أضف **Set Variable** (تعيين متغير) باسم **`URL`** = `Shortcut Input`.
   - بداخل `Otherwise` (وإلا):
     - أضف **Get Clipboard** (إحضار الحافظة).
     - أضف **Set Variable** باسم **`URL`** = `Clipboard`.
   - بعد `End If`.

### الخطوة 3: قائمة اختيار الجودة أو التحديث
2. أضف إجراء **Choose from Menu** (اختر من قائمة) بعنوان **`Rahabi Downloader — اختر الجودة:`** بالخيارات الـ 5 التالية:
   - `فيديو 1080p (متوافق مع الصور)` → ضع بداخله **Set Variable** باسم **`Mode`** = نص `video_1080`
   - `فيديو 720p (سريع وخفيف)` → **Set Variable** باسم **`Mode`** = نص `video_720`
   - `أعلى جودة (حتى 4K)` → **Set Variable** باسم **`Mode`** = نص `video_best`
   - `صوت MP3` → **Set Variable** باسم **`Mode`** = نص `audio_mp3`
   - `تحديث المحرك والسكربت` → **Set Variable** باسم **`Mode`** = نص `update`

*(يمكنك أيضاً إضافة خيار `صوت M4A` مع `Mode = audio_m4a` إذا رغبت).*

### الخطوة 4: تشغيل المحرك داخل `a-Shell mini`
3. بعد `End Menu`، أضف إجراء **`a-Shell mini → Execute Command`** (تنفيذ أمر):
   - **الأمر (Command):**
     ```sh
     cd ~/Documents
     [ -f rahabi_ios.py ] || curl -fsSL https://raw.githubusercontent.com/moaath-rahabi/Rahabi-YT-Downloader/main/ios/rahabi_ios.py -o rahabi_ios.py
     python3 rahabi_ios.py --mode "[Mode]" --url "[URL]" --json
     ```
     *(استبدل `[Mode]` و`[URL]` باختيار المتغيرين من شريط المتغيرات بالأسفل، مع إبقاء علامات التنصيص `"` حولهما).*
   - **إعداد مهم داخل الإجراء:** افتح السهم الصغير داخل إجراء `Execute Command` واجعل **Open Window** على **`Always`** (أو `Yes`) لضمان بقاء `a-Shell mini` نشطاً أثناء تحميل الفيديوهات الطويلة دون أن يوقفه نظام iOS.

> **ملاحظة:** في أول تشغيل، إذا لم يكن `yt-dlp` مثبّتاً بعد، سيقوم السكربت بتثبيته تلقائياً عبر `pip` دون أن يحتاج المستخدم لكتابة أي أمر!

### الخطوة 5: قراءة نتيجة JSON والتعامل مع الأخطاء
4. أضف إجراء **Get Dictionary from Input** (إحضار قاموس من الإدخال) على مخرجات **`Execute Command`**.
5. أضف **Get Dictionary Value** (إحضار قيمة القاموس) للمفتاح **`ok`** من `Dictionary`.
6. أضف **If** (`Dictionary Value` `is` `false` أو `0` أو `does not equal` `true` — *ملاحظة: في Shortcuts الأفضل استخدام **Get Dictionary Value** للمفتاح `ok` واختيار **`As Boolean`** أو مقارنته مع `0` / `false`*):
   - أضف **Get Dictionary Value** للمفتاح **`error`** من `Dictionary`.
   - أضف **Show Alert** (إظهار تنبيه) يعرض قيمة `error` (مع تعطيل Cancel).
   - أضف **Stop Shortcut** (إيقاف الاختصار).
   - `End If`.

### الخطوة 6: إنهاء وضع التحديث
7. أضف **If** (`Mode` `is` `update`):
   - أضف **Get Dictionary Value** للمفتاح **`message`** من `Dictionary`.
   - أضف **Show Notification** (إظهار إشعار) يعرض `message`.
   - أضف **Stop Shortcut**.
   - `End If`.

### الخطوة 7: جلب الملف وحفظه في «الصور» أو «الملفات»
8. أضف **Get Dictionary Value** للمفتاح **`file`** من `Dictionary`.
9. أضف إجراء **`a-Shell mini → Get File`** واجعل المسار هو قيمة **`file`** (مثل `rahabi_out/...`).
10. أضف **Get Dictionary Value** للمفتاح **`kind`** من `Dictionary`.
11. أضف **If** (`kind` `is` `video`):
    - أضف **Save to Photo Album** (حفظ في ألبوم الصور) ← `File` إلى ألبوم **`Recents`** (الأحدث).
    - أضف **Show Notification**: `تم حفظ الفيديو في ألبوم الصور بنجاح!`.
    - بداخل **Otherwise** (صوت MP3/M4A):
      - أضف **Save File** (حفظ الملف) ← `File` مع تفعيل **Ask Where to Save** (أو مجلد `On My iPhone/Downloads`).
      - أضف **Show Notification**: `تم حفظ الملف الصوتي بنجاح!`.
    - `End If`.

---

## 3. تخصيص الأيقونة ومشاركة رابط `iCloud` للجميع

1. اضغط على أيقونة الاختصار بجانب الاسم واختر لوناً أخضر زمردياً مع رمز السهم للأسفل (`Arrow Down`).
2. يمكنك إضافة الاختصار للشاشة الرئيسية عبر: **`i` ← Add to Home Screen** واختيار صورة أيقونة **Rahabi Downloader** من صفحة التحميل.
3. للحصول على رابط المشاركة العام لكل مستخدمي الآيفون:
   - اضغط زر **المشاركة (Share)** أسفل الاختصار.
   - اختر **Copy iCloud Link** (نسخ رابط iCloud).
   - ستحصل على رابط بصيغة `https://www.icloud.com/shortcuts/...`
4. ضع هذا الرابط داخل:
   - حقل `shortcut_icloud_url` في [`ios/version.json`](version.json).
   - صفحة التحميل `rahabi-downloader.html` (تحت قسم **«لمستخدمي iPhone»**).

---

## 4. نصائح إضافية (اختيارية)

- **الترجمة العربية/الإنجليزية:** أضف `--subtitles` إلى أمر `python3 rahabi_ios.py` في الخطوة 4 لتحميل ودمج الترجمة تلقائياً في الفيديوهات.
- **الفيديوهات الخاصة أو ستوري Instagram / Facebook:** إذا صدّرت ملف كوكيز بصيغة Netscape باسم `rahabi_cookies.txt` ووضعته داخل مجلد **`On My iPhone → a-Shell mini`** (`~/Documents/rahabi_cookies.txt`)، سيتعرف عليه السكربت تلقائياً ويستخدمه محلياً بدون أي خادم خارجي.
- **صيانة المساحة:** ينظف السكربت تلقائياً الملفات القديمة داخل `~/Documents/rahabi_out/` ويحتفظ بآخر 3 ملفات فقط.
