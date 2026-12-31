# دليل تشغيل ومشاركة اختصار Rahabi Downloader للآيفون (`Apple Shortcuts + a-Shell mini`)

## التثبيت السريع بضغطة واحدة (الموصى به — لجميع مستخدمي الآيفون)

1. ثبّت تطبيق **`a-Shell mini`** المجاني من App Store:  
   **https://apps.apple.com/app/a-shell-mini/id1543537943**
2. افتح رابط الاختصار الرسمي على iCloud واضغط **Add Shortcut** (`إضافة الاختصار`):  
   **https://www.icloud.com/shortcuts/4f728e34a9284caaa70bed24b4575559**
3. افتح أي فيديو من YouTube أو Instagram أو TikTok أو Facebook أو X واضغط **مشاركة (`Share`)** ← اختر **`Rahabi Downloader`** ← اختر الجودة (`فيديو 1080p` / `فيديو 720p` / `صوت MP3`).

> **ملاحظة:** في أول تشغيل فقط، يقوم الاختصار تلقائياً بتنزيل [`rahabi_ios.py`](rahabi_ios.py) وتثبيت `yt-dlp` بدون أي أوامر يدوية. وللتحديث مستقبلاً، شغّل الاختصار واختر **«تحديث»** بضغطة واحدة.
>
> **صفحة التحميل الرسمية (EN / عربي + رمز QR):** [moaath-rahabi.github.io/rahabi-downloader.html#ios](https://moaath-rahabi.github.io/rahabi-downloader.html#ios)

---

## أدلة المطورين والبناء اليدوي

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

## الطريقة 3 (الأسهل على iPhone بدون Mac — اختصار القائمة السريعة من 6 خطوات)

بدلاً من بناء قواميس JSON أو متغيرات معقّدة، يتولى `rahabi_ios.py` (`v1.3.0+`) قراءة الحافظة تلقائياً وفهم الخيارات العربية وإرجاع مسار الملف فقط (`rahabi_out/...`):

1. افتح **Shortcuts** ← **`+`** ← سمّ الاختصار **`Rahabi Downloader`** ← من **`i`** فعّل **Show in Share Sheet** (URLs, Safari web pages, Text).
2. أضف **`If`** ← `Shortcut Input` **`begins with`** `rahabi_out/`.
3. داخل الـ `If`: أضف **`a-Shell mini → Get File`** (`Shortcut Input`) مع تفعيل خيار **`as a copy = ON`** (مهم على iOS 17.2/18/26 لتجنب توقف الاختصار، والسكربت يحفظ الملفات تلقائياً داخل `$SHORTCUTS/rahabi_out/` عند توفره) ← ثم **`Share`** (لحفظ الفيديو في الصور أو MP3 في الملفات).
4. بعد **`Otherwise`**: أضف **`List`** بالعناصر:
   - `فيديو 1080p`
   - `فيديو 720p`
   - `صوت MP3`
   - `تحديث`
5. أضف **`Choose from List`** (الإدخال: `List`).
6. أضف **`a-Shell mini → Execute Command`** مع ضبط **`Open Window`: `Open`** والصق الأمر التالي (مع استبدال `[Chosen Item]` و`[Shortcut Input]` بالمتغيرات الفعلية):
   ```
   cd ~/Documents
   python3 rahabi_ios.py --mode "[Chosen Item]" --url "[Shortcut Input]" --simple-callback "Rahabi Downloader"
   ```

> *(ملاحظة: يتيح `ios/build_shortcut.py` أيضاً النسخة المتقدمة بنظام `JSON callback` عبر `--callback "Rahabi Downloader"` للتحويل والتوقيع عبر Mac.)*

> **تحديثات فورية:** أي تحسين تضيفه في [`ios/rahabi_ios.py`](rahabi_ios.py) على GitHub يصل لكل مستخدمي الآيفون بضغطة واحدة من خيار **«تحديث»** دون إعادة تثبيت الاختصار!

---

## نصائح إضافية (اختيارية)

- **الستوري أو الفيديوهات الخاصة:** ضع ملف كوكيز Netscape باسم `rahabi_cookies.txt` داخل **`On My iPhone → a-Shell mini`** (`~/Documents/rahabi_cookies.txt`) وسيتعرف عليه السكربت تلقائياً محلياً.
- **صيانة المساحة:** يحتفظ السكربت تلقائياً بآخر 3 ملفات فقط داخل `$SHORTCUTS/rahabi_out/` (أو `~/Documents/rahabi_out/` كبديل).
- **النسخة الكاملة من `a-Shell`:** لبناء الاختصار لنسخة `a-Shell` الكاملة بدلاً من `a-Shell mini`:
  ```bash
  python3 ios/build_shortcut.py --app full --output Rahabi-Downloader-unsigned.shortcut
  ```
