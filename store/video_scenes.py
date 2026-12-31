"""What the silent videos show and say. make_videos.py turns this into films.

A scene without shots is a page with the logo. "home@home" shows the picture home, then taps where taps.json says for
home. "step" counts the scene. "least": seconds for each picture, for texts that must be read whole.

Rules: no music and no voice, no people, nothing inappropriate, not even blurred. Verses and prayers are shown whole.
In the store video, only pages of the store version and no other app's logo. A simulated detection says so.
"""

STORE = [
    {"en": "Hisn Al-Basar\nA calmer phone starts here", "ar": "حصن البصر\nبداية أهدأ لهاتفك"},
    {"shots": ["welcome"], "en": "What is on your screen stays on your phone", "ar": "ما على شاشتك يبقى على هاتفك"},
    {"shots": ["home"], "en": "One switch, and you’re protected", "ar": "مفتاح واحد، وأنت محمي"},
    {"shots": ["clock", "cover"], "least": 3.4,
     "en": "It covers inappropriate images and leaves the app (simulated here)",
     "ar": "يغطي الصور غير اللائقة ويخرج من التطبيق (محاكاة هنا)"},
    {"shots": ["home", "home2", "home3"], "en": "Each layer you add makes your castle stronger",
     "ar": "كل طبقة تضيفها تزيد حصنك قوة"},
    {"shots": ["strict"], "en": "You choose how strict it is", "ar": "أنت تختار درجة التشدد"},
    {"shots": ["sites"], "en": "Close inappropriate sites, and add your own", "ar": "أغلق المواقع غير اللائقة، وأضف مواقع من عندك"},
    {"shots": ["wait"], "least": 5, "en": "Time to think in a weak moment", "ar": "وقت للتفكير في لحظة الضعف"},
    {"en": "No internet permission\nNo ads, no account", "ar": "بلا إذن للإنترنت\nبلا إعلانات ولا حساب"},
]

GUIDE = [
    {"en": "How to use Hisn Al-Basar\nfrom start to finish\n(no sound)", "ar": "كيف تستخدم «حصن البصر»\nمن البداية إلى النهاية\n(بلا صوت)"},
    {"en": "First, download the file from this website and open it.\nIf Android asks, allow your browser to install apps.",
     "ar": "أولًا، نزّل الملف من هذا الموقع وافتحه.\nإن سألك أندرويد، فاسمح لمتصفحك بتثبيت التطبيقات."},
    {"step": 1, "shots": ["welcome@welcome"], "en": "Open the app and tap “See how it works”", "ar": "افتح التطبيق واضغط «كيف يعمل؟»"},
    {"step": 1, "shots": ["explain", "explain2@explain2"], "least": 3, "en": "Read what it does. If you agree, tap “I agree”",
     "ar": "اقرأ ما يفعله. إن وافقت، فاضغط «أوافق»"},
    {"step": 1, "shots": ["setup@setup", "a11y@a11y2"], "least": 2.4, "en": "Tap “Open settings”, then “Hisn Al-Basar”",
     "ar": "اضغط «فتح الإعدادات»، ثم «حصن البصر»"},
    {"step": 1, "shots": ["refused"], "least": 5, "en": "Android may refuse at first. That’s normal for an app from a file. Go back",
     "ar": "قد يرفض أندرويد في البداية. هذا طبيعي لتطبيق من ملف. ارجع"},
    {"step": 1, "shots": ["unlock@unlock", "appinfo@appinfo", "dots@dots", "allowed"], "least": 2.4,
     "en": "Tap “App info”, the three dots, then “Allow restricted settings”",
     "ar": "اضغط «معلومات التطبيق»، ثم النقاط الثلاث، ثم «السماح بالإعدادات المحظورة»"},
    {"step": 1, "shots": ["setup@setup", "a11y2@a11y2", "switch@switch", "confirm@confirm"], "least": 2.4,
     "en": "Go back, open the settings again, turn it on and allow it", "ar": "ارجع، وافتح الإعدادات من جديد، ثم فعّله واسمح له"},
    {"step": 1, "shots": ["home"], "least": 4, "en": "You’re protected. This is all it needs", "ar": "أنت محمي الآن. هذا كل ما يلزم"},
    {"step": 1, "shots": ["home@home", "notify@notify", "notifyask@notifyask", "home2"], "least": 2,
     "en": "Add layers when you like. Each makes your castle stronger", "ar": "أضف طبقات متى شئت. كل طبقة تزيد حصنك قوة"},
    {"step": 1, "shots": ["home2@home2", "battery@battery", "batapp@batapp", "batchoice@batchoice", "batdone", "home3"], "least": 2.1,
     "en": "Choose “Unrestricted”, so your phone doesn’t stop it. The app shows the way",
     "ar": "أزل قيود البطارية حتى لا يوقفه هاتفك. التطبيق يريك الطريقة"},
    {"step": 1, "shots": ["homeend@strict", "strict"], "least": 2.6, "en": "Choose how strict it is", "ar": "اختر درجة التشدد"},
    {"step": 1, "shots": ["homeend@homeend", "sites@sites", "typed"], "least": 2.2, "en": "Add sites that you want closed",
     "ar": "أضف المواقع التي تريد إغلاقها"},
    {"step": 1, "shots": ["clock", "cover"], "least": 4,
     "en": "If something inappropriate appears, it covers the screen and leaves the app (simulated here)",
     "ar": "إذا ظهر شيء غير لائق، يغطي الشاشة ويخرج من التطبيق (محاكاة هنا)"},
    {"step": 1, "shots": ["homeend2@wait", "wait"], "least": 4, "en": "While you’re calm, choose a waiting time for weak moments",
     "ar": "وأنت هادئ، اختر وقت انتظار للحظات الضعف"},
    {"step": 1, "shots": ["homeend2@homeend2", "stop@stop", "prayer"], "least": 3.6, "en": "Turning it off? Five prayers come first",
     "ar": "تريد إيقافه؟ تظهر لك خمسة أدعية أولًا"},
    {"en": "Need help?\nLook at the Help page of this website", "ar": "تحتاج إلى مساعدة؟\nانظر صفحة المساعدة في هذا الموقع"},
]

# Seconds of the recording that are left out: a stray tap opened a page of the phone's maker.
REVIEW_CUT = (86.1, 88.35)
