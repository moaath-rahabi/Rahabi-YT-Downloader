# دليل تشغيل ومشاركة اختصار Rahabi Downloader للآيفون (`Apple Shortcuts + a-Shell mini`)

يتم بناء ملف الاختصار **`Rahabi-Downloader-unsigned.shortcut`** تلقائياً عبر GitHub Actions عند كل تحديث، وبصيغة Apple Binary Plist مطابقة تماماً لبنية `SW-DLT` وأوامر **`a-Shell mini`**.

> **ملاحظة شفافة حول التوقيع (Signing):**  
> أصبحت أبل تشترط تسجيل دخول **iCloud** على جهاز macOS لتنفيذ أمر `shortcuts sign --mode anyone` (لذلك يظهر الخطأ `In order to do this, you must be signed into iCloud.` على خوادم GitHub Actions الفارغة). كما أن خدمة التوقيع عن بُعد **RoutineHub HubSign** تتطلب اشتراكاً مدفوعاً (يدعمها الـ workflow اختيارياً إذا أُضيف `ROUTINEHUB_API_KEY`).

---

## الطريقة 1 (الأسرع — 5 ثوانٍ إذا توفّر جهاز Mac مسجّل بـ iCloud)

1. حمّل ملف الاختصار الجاهز المبني تلقائياً:  
   **https://github.com/moaath-rahabi/Rahabi-YT-Downloader/releases/download/ios-shortcut/Rahabi-Downloader-unsigned.shortcut**
2. نفّذ هذا الأمر الواحد فقط في Terminal على جهاز Mac:
   ```bash
   shortcuts sign --mode anyone --input Rahabi-Downloader-unsigned.shortcut --output Rahabi-Downloader.shortcut
   ```
3. الآن أصبح لديك ملف **`Rahabi-Downloader.shortcut`** موقّع رسمياً من أبل ويقبله أي آيفون فوراً — أو افتحه على الـ Mac واضغط **مشاركة (`Share`) ← نسخ رابط `iCloud` (`Copy iCloud Link`)** لتحصل على رابط `https://www.icloud.com/shortcuts/...` الدائم للجميع!

*(بعد الحصول على رابط `iCloud` أو الملف الموقّع، أضفه في [`ios/version.json`](version.json) وصفحة التحميل `rahabi-downloader.html`).*

---

## الطريقة 2 (تجربة فورية في 30 ثانية على iPhone فقط بدون Mac)

1. حمّل تطبيق **`a-Shell mini`** المجاني من App Store.
2. افتح `a-Shell mini` والصق الأمرين التاليين (مع استبدال رابط أي فيديو):
   ```sh
   cd ~/Documents && curl -fsSL https://raw.githubusercontent.com/moaath-rahabi/Rahabi-YT-Downloader/main/ios/rahabi_ios.py -o rahabi_ios.py
   python3 rahabi_ios.py --mode video_1080 --url "رابط_الفيديو_هنا" --json
   ```
3. في أول تشغيل فقط، سيثبّت السكربت `yt-dlp` تلقائياً ثم يحمّل الفيديو بصيغة MP4 متوافقة مع ألبوم الصور في `~/Documents/rahabi_out/`.

---

## الطريقة 3 (بناء الاختصار يدوياً على iPhone بدون Mac — نظام التمريرتين)

إذا لم يتوفر جهاز Mac، يمكنك بناء نفس الاختصار الموجود داخل [`ios/build_shortcut.py`](build_shortcut.py) داخل تطبيق **Shortcuts** على الآيفون بالآلية التالية (**Callback Loop** مثل `SW-DLT`):

### التمريرة 1 — إرسال الطلب إلى `a-Shell mini`
1. فعّل **Show in Share Sheet** (Accepts: URLs, Safari web pages, Text).
2. التقط الرابط من `Shortcut Input` (أو من `Clipboard` عند التشغيل من الشاشة الرئيسية) وضعه في متغير **`TargetURL`**.
3. أضف قائمة **Choose from Menu** بـ 5 خيارات تضبط متغير **`Mode`**:
   - `فيديو 1080p (متوافق مع الصور)` → `video_1080`
   - `فيديو 720p (سريع وخفيف)` → `video_720`
   - `أعلى جودة (حتى 4K)` → `video_best`
   - `صوت MP3` → `audio_mp3`
   - `تحديث المحرك والسكربت` → `update`
4. مرّر الأمر التالي إلى **`a-Shell mini → Execute Command`** (مع **`Open Window: Open/Always`** حتى لا يوقف iOS التحميلات الطويلة):
   ```sh
   clear
   cd ~/Documents
   python3 -c "import os,urllib.request; p='rahabi_ios.py'; os.path.exists(p) or urllib.request.urlretrieve('https://raw.githubusercontent.com/moaath-rahabi/Rahabi-YT-Downloader/main/ios/rahabi_ios.py',p)"
   python3 rahabi_ios.py --mode "[Mode]" --url "[TargetURL]" --callback "Rahabi Downloader"
   ```

### التمريرة 2 — استقبال النتيجة وحفظ الملف (يضعها الاختصار في بدايته)
بعد انتهاء التحميل، يفتح السكربت تلقائياً رابط `shortcuts://run-shortcut?name=Rahabi%20Downloader&input=text&text=<JSON>` مع حقل `rahabi_cb: "1"` و`status`:
1. `Get Dictionary from Input` ← اقرأ `rahabi_cb`.
2. إذا كانت `rahabi_cb` تحتوي قيمة:
   - إذا `status == "error"` ← `Show Alert` لرسالة `error` ثم `Stop Shortcut`.
   - إذا `status == "updated"` ← `Show Notification` لرسالة `message` ثم `Stop Shortcut`.
   - غير ذلك: **`a-Shell mini → Get File`** للمسار الموجود في مفتاح `file`:
     - إذا `kind == "video"` ← `Save to Photo Album` + إشعار نجاح.
     - غير ذلك ← `Save File` (في الملفات) + إشعار نجاح.
   - `Stop Shortcut`.

> **تحديثات فورية:** أي تحسين تضيفه في [`ios/rahabi_ios.py`](rahabi_ios.py) على GitHub يصل لكل مستخدمي الآيفون بضغطة واحدة من خيار **«تحديث المحرك والسكربت»** دون إعادة تثبيت الاختصار!

---

## نصائح إضافية (اختيارية)

- **الستوري أو الفيديوهات الخاصة:** ضع ملف كوكيز Netscape باسم `rahabi_cookies.txt` داخل **`On My iPhone → a-Shell mini`** (`~/Documents/rahabi_cookies.txt`) وسيتعرف عليه السكربت تلقائياً محلياً.
- **صيانة المساحة:** يحتفظ السكربت تلقائياً بآخر 3 ملفات فقط داخل `~/Documents/rahabi_out/`.
- **النسخة الكاملة من `a-Shell`:** لبناء الاختصار لنسخة `a-Shell` الكاملة بدلاً من `a-Shell mini`:
  ```bash
  python3 ios/build_shortcut.py --app full --output Rahabi-Downloader-unsigned.shortcut
  ```
