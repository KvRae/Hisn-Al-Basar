# Permissions, one by one

Taken from the merged release manifest of `develop` on 29 December 2026, before the store and direct builds were
split. Check it again on the final store build (see step 2 of the checklist).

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
Optional, off until the user agrees. A local VPN on the phone receives DNS lookups only, to block inappropriate sites and turn on safe search. There is no VPN server. Other traffic does not pass through it, page contents are never seen and site names are not logged. During a 5-minute break that the user starts for a bank app, it keeps other apps offline by dropping their traffic unread. It is not used to change region or to reach blocked services.
```

```text max=500
اختياري، ومتوقف حتى يوافق المستخدم. اتصال VPN محلي داخل الهاتف يستقبل طلبات أسماء المواقع (DNS) فقط لحجب المواقع غير اللائقة وتفعيل البحث الآمن. لا يوجد خادم VPN. لا يمرّ به باقي الاتصال، ولا تُرى محتويات الصفحات، ولا تُسجَّل أسماء المواقع. وأثناء توقف مدته 5 دقائق يبدؤه المستخدم لتطبيق بنك، يُبقي التطبيقات الأخرى بلا إنترنت دون قراءة بياناتها. لا يُستخدم لتغيير المنطقة أو للوصول إلى خدمات محجوبة.
```

## Permissions the app requests

### android.permission.INTERNET

```text max=500
Site blocking passes allowed DNS lookups on to the phone's own network, as they would go without the app. The app has no server, no account, no ads and no analytics.
```

### android.permission.ACCESS_NETWORK_STATE

```text max=500
Site blocking needs to know which network the phone is using, and its DNS server, so that allowed site lookups go through the phone's own network.
```

### android.permission.POST_NOTIFICATIONS

```text max=500
Warns the user when protection has stopped, reminds them during a break for a bank app, and shows the notice that the system requires while site blocking or screen capture runs. No advertising and no push messages from a server. The app also works without it.
```

### android.permission.RECEIVE_BOOT_COMPLETED

```text max=500
After a restart or an update, the app checks whether the protection the user turned on is still running, restarts site blocking if the user had turned it on, and shows a notification if screen protection has stopped.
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
The foreground service type that the system reserves for active VPN apps, among others. It keeps the optional local site blocking running after the user turned it on.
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
