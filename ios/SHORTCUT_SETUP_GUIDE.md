# تثبيت اختصار Rahabi Downloader للآيفون (`Apple Shortcuts + a-Shell mini`)

أسهل وأسرع طريقة لتشغيل **Rahabi Downloader** على الآيفون هي تحميل ملف الاختصار **`Rahabi-Downloader.shortcut` الموقّع رسمياً من أبل** (عبر GitHub Actions `macos-latest` بأمر `shortcuts sign --mode anyone`) — **بدون بناء أي خطوة يدوياً!**

---

## الطريقة السريعة (الموصى بها — بضغطة واحدة)

### 1. المتطلب الوحيد (مرة واحدة)
حمّل تطبيق **`a-Shell mini`** المجاني من App Store (يحتوي جاهزاً على `Python 3` و`FFmpeg`).

### 2. إضافة الاختصار الموقّع
1. افتح رابط التحميل المباشر من **Safari** على الآيفون:  
   **https://github.com/moaath-rahabi/Rahabi-YT-Downloader/releases/download/ios-shortcut/Rahabi-Downloader.shortcut**
2. اضغط **تنزيل (Download)**.
3. افتح تطبيق **الملفات (Files)** ← مجلد **Downloads** ← اضغط على ملف **`Rahabi-Downloader.shortcut`**.
4. سيُفتح تلقائياً داخل تطبيق **Shortcuts** ← اضغط **«إضافة اختصار / Add Shortcut»**.

### 3. الاستخدام اليومي
- من أي تطبيق (YouTube · Instagram · TikTok · Facebook · X):  
  **مشاركة (`Share`) ← `Rahabi Downloader`** ← اختر الجودة (فيديو `1080p` / `720p` / `4K` / صوت `MP3` / أو `تحديث المحرك والسكربت`).
- سيفتح `a-Shell mini` مؤقتاً أثناء التحميل (في أول مرة فقط سيثبّت `yt-dlp` تلقائياً)، وبعد الانتهاء يعود تلقائياً للاختصار ويحفظ الفيديو في **ألبوم الصور (`Photos`)** أو الصوت في **الملفات (`Files`)**!

### 4. (اختياري) إصدار رابط `iCloud` لمشاركته بضغطة في الموقع
بعد تجربة الاختصار والتأكد أنه يعمل على الآيفون:
- افتح تطبيق **Shortcuts** ← اضغط مطوّلاً على **`Rahabi Downloader`** ← **مشاركة (`Share`)** ← **نسخ رابط `iCloud` (`Copy iCloud Link`)**.
- أضف الرابط في حقل `shortcut_icloud_url` داخل [`ios/version.json`](version.json) وفي صفحة التحميل `rahabi-downloader.html`.

---

## كيف يعمل الاختصار؟ (الآلية التقنية)

الاختصار المبني تلقائياً عبر [`ios/build_shortcut.py`](build_shortcut.py) يعمل بنظام **تمريرتين (`Callback Loop`)** مثل `SW-DLT`:
1. **التمريرة الأولى:** يلتقط الرابط (من `Share Sheet` أو `Clipboard`) ← يعرض قائمة الجودة بالعربية ← يشغّل [`ios/rahabi_ios.py`](rahabi_ios.py) داخل `a-Shell mini` مع `--callback "Rahabi Downloader"`.
2. **التمريرة الثانية (بعد اكتمال التحميل):** يفتح السكربت رابط `shortcuts://run-shortcut?name=Rahabi%20Downloader&input=text&text=<JSON>` تلقائياً، فيجلب الاختصار الملف عبر `Get File` ويحفظه في **الصور** (للفيديو) أو **الملفات** (للصوت)، أو يعرض رسالة الخطأ/التحديث بالعربية.

> **تحديثات فورية:** أي تحسين تضيفه في [`ios/rahabi_ios.py`](rahabi_ios.py) على GitHub يصل لكل مستخدمي الآيفون بضغطة واحدة من خيار **«تحديث المحرك والسكربت»** دون إعادة تحميل ملف الاختصار.

---

## البناء والتوقيع محلياً (للمطورين)

لتوليد ملف `.shortcut` غير موقّع على أي جهاز (Windows / Linux / macOS):
```bash
python3 ios/build_shortcut.py --app mini --output Rahabi-Downloader-unsigned.shortcut
```
وللتوقيع الرسمي على macOS (أو تلقائياً عبر GitHub Actions [`.github/workflows/sign-ios-shortcut.yml`](../.github/workflows/sign-ios-shortcut.yml)):
```bash
shortcuts sign --mode anyone --input Rahabi-Downloader-unsigned.shortcut --output Rahabi-Downloader.shortcut
```

---

## نصائح إضافية (اختيارية)

- **الستوري أو الفيديوهات الخاصة:** ضع ملف كوكيز Netscape باسم `rahabi_cookies.txt` داخل مجلد **`On My iPhone → a-Shell mini`** (`~/Documents/rahabi_cookies.txt`) وسيتعرف عليه السكربت تلقائياً محلياً.
- **صيانة المساحة:** يحتفظ السكربت تلقائياً بآخر 3 ملفات فقط داخل `~/Documents/rahabi_out/`.
- **توليد الاختصار يدوياً (بديل احتياطي):** يمكنك دائماً الاطلاع على الإجراءات الكاملة داخل [`ios/build_shortcut.py`](build_shortcut.py) أو استبدال `a-Shell mini` بـ `a-Shell` الكامل بتمرير `--app full`.
