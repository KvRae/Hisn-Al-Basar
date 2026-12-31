# Permissions, one by one

Compared with the merged release manifest of the store build on 29 December 2026: the permissions are the same. Check
it again on the final store build (see step 2 of the checklist).

**None of these gives access to contacts, location, camera, microphone, messages, calls or files.** Only
notifications bring up Android's ordinary permission question. AppGallery shows its "Privacy description" area only
if it finds permissions that it calls sensitive. Huawei's guide doesn't list which ones those are, so I can't say in
advance which of these it will ask about. Paste the matching text; each is at most 500 characters.

## The two that matter most

These are not in the permission list of the manifest. They protect two services, and the user turns each on in
Android's own screens. If the console has no field for them, they are explained in the reviewer notes.

### android.permission.BIND_ACCESSIBILITY_SERVICE

```text max=500
Core function. With the user's consent, the service sees which app is open, takes screenshots (Android 11 and later), reads visible words to spot warning labels, covers inappropriate images and presses Back and Home. Everything is checked on the phone; nothing is saved or sent. Passwords and the field being typed in are not read. The app explains this and asks for consent before the system switch. The user can turn it off in system settings at any time.
```

```text max=500
الوظيفة الأساسية. بعد موافقة المستخدم تعرف الخدمة التطبيق المفتوح، وتلتقط صورًا للشاشة (أندرويد 11 وما بعده)، وتقرأ الكلمات الظاهرة للتعرّف على علامات التحذير، وتغطي الصور غير اللائقة وتضغط زري الرجوع والشاشة الرئيسية. يتم الفحص كله على الهاتف ولا يُحفظ شيء ولا يُرسل. لا تُقرأ كلمات المرور ولا الحقل الذي يُكتب فيه. يشرح التطبيق ذلك ويطلب الموافقة قبل فتح إعدادات النظام، ويمكن إيقاف الخدمة من إعدادات النظام في أي وقت.
```

### android.permission.BIND_VPN_SERVICE

```text max=500
Only during a 5-minute break that the user starts for a bank app which refuses to run beside an accessibility service. It keeps the other apps offline while the screen isn't checked, by dropping their traffic unread. There is no VPN server, and the app has no internet permission, so it can't pass anything on. It is not used to change region or to reach blocked services.
```

```text max=500
فقط أثناء توقف مدته 5 دقائق يبدؤه المستخدم لتطبيق بنك لا يعمل مع خدمة إمكانية الوصول. يُبقي التطبيقات الأخرى بلا إنترنت ما دامت الشاشة لا تُفحص، ويُهمل اتصالها دون قراءته. لا يوجد خادم VPN، ولا يملك التطبيق إذن الإنترنت، فلا يستطيع إرسال أي شيء. لا يُستخدم لتغيير المنطقة أو للوصول إلى خدمات محجوبة.
```

## Permissions the app requests

### android.permission.POST_NOTIFICATIONS

```text max=500
Warns the user when protection has stopped, reminds them during a break for a bank app, and shows the notice that the system requires while a bank break or screen capture runs. No advertising and no push messages from a server. The app also works without it.
```

### android.permission.RECEIVE_BOOT_COMPLETED

```text max=500
After a restart or an update, the app checks whether the protection the user turned on is still running, and shows a notification if screen protection has stopped.
```

### android.permission.REQUEST_DELETE_PACKAGES

```text max=500
Only for the app's own "Uninstall" button. It opens the system's normal uninstall question for this app itself, so that leaving is easy. It is never used for other apps, and nothing is removed without the user's answer in the system dialog.
```

### android.permission.FOREGROUND_SERVICE

```text max=500
Required by the system for the two services below, which run only after the user turned them on and show a notification while they run.
```

### android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION

```text max=500
Only for Android 7 to 10, where an accessibility service can't take screenshots. The user allows capture in the system dialog. Frames arrive only while the app in front may be checked. The newest one stays in memory until the next check takes or replaces it. For excluded apps, the home screen, settings and this app, during a bank break or with the service off, capture is detached and any frame is dropped. Nothing is saved or sent.
```

### android.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED

```text max=500
The foreground service type that the system reserves for active VPN apps, among others. It keeps other apps offline during a break that the user started for a bank app.
```

### com.kvrae.hisn.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION

```text max=500
Added by the AndroidX library. It is private to this app and keeps other apps from sending it internal messages. It gives no access to any user data.
```

## Seeing other apps

The manifest asks only to see launchable apps, browsers, home screens and the system settings app
(`<queries>`), not all packages (`QUERY_ALL_PACKAGES` is not there). If you are asked:

```text max=500
The app sees the apps that can be opened from the home screen, so the user can pick a bank app for a break or a payment app that is never checked, and so that it knows which app is open. The list stays on the phone.
```
