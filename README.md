<div align="center">

<img src="fastlane/metadata/android/ar/images/icon.png" alt="The logo: حصن البصر in a star shaped like a fortress" width="144">

# حصن البصر · Hisn Al-Basar

**A calmer phone starts here.** An Android app that hides inappropriate pictures, blurs people<br>and closes inappropriate sites. Everything happens on the phone.

[![CI](https://github.com/KvRae/Hisn-Al-Basar/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/KvRae/Hisn-Al-Basar/actions/workflows/ci.yml)
![Android 7.0 or later](https://img.shields.io/badge/Android-7.0%2B-0E6469?logo=android&logoColor=white)
![Kotlin and Jetpack Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-0E6469?logo=kotlin&logoColor=white)
![No internet permission](https://img.shields.io/badge/internet%20permission-none-1C4A50)
![No ads, no tracking](https://img.shields.io/badge/ads%20%26%20tracking-none-1C4A50)
![Arabic and English](https://img.shields.io/badge/languages-العربية%20%7C%20English-FFB48F)
[![Newest version](https://img.shields.io/github/v/release/KvRae/hisn-al-basar-website?label=release&color=A2361A)](https://github.com/KvRae/hisn-al-basar-website/releases/latest)

<a href="https://kvrae.tech/hisn-al-basar-website/en/#download"><img src="docs/img/get-google-play.svg" alt="Google Play: coming soon" height="60"></a>
<a href="https://kvrae.tech/hisn-al-basar-website/en/#download"><img src="docs/img/get-appgallery.svg" alt="Huawei AppGallery: coming soon" height="60"></a>
<a href="https://github.com/KvRae/hisn-al-basar-website/releases/latest/download/Hisn-Al-Basar.apk"><img src="docs/img/get-github.svg" alt="Download the APK from GitHub" height="60"></a>

[Website](https://kvrae.tech/hisn-al-basar-website/en/) · [الموقع بالعربية](https://kvrae.tech/hisn-al-basar-website/) · [Privacy policy](https://kvrae.tech/hisn-al-basar-website/en/privacy/) · [Help](https://kvrae.tech/hisn-al-basar-website/en/help/)

</div>

<!-- The pictures of the store listing. store/SCREENSHOTS.md says how to take them again. -->
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="Home, with “You’re protected”" width="30%">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" alt="The welcome page" width="30%">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" alt="How strict the app should be" width="30%">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" alt="Closing inappropriate sites" width="30%">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" alt="The waiting time" width="30%">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" alt="Every permission and why" width="30%">
</p>

> **First version.** Version 1.0.0 is out as an APK, and Hisn Al-Basar's detection accuracy on real
> content has not been measured. Don't rely on it as your only protection.

It is meant for adults who want help with self-control, and for parents.

## Which version?

| | Google Play and Huawei AppGallery | APK from GitHub |
| --- | --- | --- |
| Screen check, blur, closing sites | Yes | Yes |
| Strong lock on uninstalling | No, the stores forbid it | Optional |
| Coming back by itself after a banking break | No | If you allow it once from a computer |
| Updates | From the store | A button in the app opens the download page |
| Android's extra step for apps from a file (Android 13 and later) | Not with Google Play | Yes, the setup shows how |

## What it does

- **Easy to begin, stronger step by step**: one switch is enough to be protected. Every further layer (a warning if protection
  stops, running without battery limits, blurring people, a waiting time, the strong lock) can be added later from Home,
  where a small, cracked tower grows into a strong castle with each of them.
- **Screen protection** checks what is on the screen with a model that runs on the phone. On a
  detection, it covers the screen, backs out of the page and returns to the home screen.
- **App lock** keeps the app closed for 30 seconds after a detection, or for 5 minutes after
  three detections within 10 minutes.
- **No internet permission**: Hisn Al-Basar sees the screen, so Android itself keeps it from sending anything.
- **Site blocking** closes the page when a browser shows the address of an adult site, from a list inside the app, or of
  a site the user added. It needs no internet and no VPN.
- **Alerts** warn you when screen protection has stopped and link to the setting that turns it
  back on.
- **Banking support** covers apps that refuse to run beside an accessibility service: 5-minute
  breaks, twice in 24 hours, for one chosen app, while every other app is offline; and a list of up to five apps that are never scanned.
  In the release on GitHub, screen checking comes back by itself after a break, if you allow it once from a computer:
  `adb shell pm grant com.kvrae.hisn android.permission.WRITE_SECURE_SETTINGS`. Otherwise you switch it back on.
- **Before uninstalling**, a page in the menu of the app's icon and under Permissions gives hope (Quran 39:53) and
  offers help with the reason. Uninstalling is one tap away, unless the strong lock is on, and the answer isn't kept.
- **Turning protection off** in the app shows five prayers first, read at the user's own pace, which gives a weak moment time to pass.
- **Locked settings**: while protection is on, layers and sites can be added, but what was chosen can't be weakened. Only the
  strictness level stays free. Turning protection off unlocks everything.
- **Waiting time** is optional. Turning protection off then happens only after 1 hour, 12 hours, 1 day or 3 days,
  and can be cancelled until then. Five prayers end a wait early. Whoever switched that off can still end it with
  100 istighfar, one tap each.
- **Strong lock**, only in the release on GitHub and off unless chosen. Android refuses to uninstall Hisn Al-Basar as soon as
  the lock is on. While protection is also on, Hisn Al-Basar goes back from Android's own pages about Hisn Al-Basar (App info,
  uninstalling, accessibility, device admin). It is a device admin without any rights. The lock ends
  together with protection, and while protection is off, its own switch ends it.

Three strictness levels and an optional, slower check for small images are available in the app.

Home shows at a glance whether you are protected. Each choice has its own page, and the Permissions tab
lists what Hisn Al-Basar may do, why, and what stops without it.

The app opens in Arabic on every phone, and the user can switch it to English. Its name is حصن البصر
(Hisn Al-Basar, "fortress of the gaze"). Android's own settings and the launcher follow the phone's language, so
they may show "Hisn Al-Basar" instead. In December 2026 it was called Faraj and then Hisn, which the code still uses.

## How it works

### Screen protection

1. An accessibility service reacts to screen changes, and also checks every second because
   video often sends no events.
2. It takes a screenshot (Android 11 and later) or reads a frame from screen capture
   (Android 7 to 10). Only the areas that changed since the last safe frame are scanned.
3. Each picture on the page is looked at by itself, the largest first, since thumbnails are lost in a whole screen
   shrunk to the model's 224 × 224 input. Pictures are found by the plain colour around them; where that leaves
   much of the screen out, it is split into overlapping squares. A video that plays in a page is also scanned by itself.
4. [LiteRT](https://ai.google.dev/edge/litert), built into the app, scores each area on two of the
   processor's cores. This quick model takes many ordinary people for porn, so it only picks what to look at.
5. A second, slower model judges the most suspicious of every four areas, six at most. The app closes only if that one agrees.
6. A clear detection acts at once. A less certain one needs a second frame within 10 seconds, because
   half-drawn frames of an opening app can look unsafe. The frames in between don't have to agree, since
   the scores of a video rise and fall.
7. From the first such detection on, Hisn Al-Basar looks again without a pause. On Android 11 and later the whole
   app is hidden behind a strong blur until that is settled.
8. If the user agreed to it, Hisn Al-Basar also reads the words on the screen, at most once a second and never while a
   page moves. Labels such as "NSFW" or "18+" and the names and addresses of porn sites hide the app until two
   looks were safe, and make one detection enough. Other words alone never close an app.

### Site blocking

While reading the words on the screen, Hisn Al-Basar compares the address that stands beside an open web page with a bundled list of
hashed domain names, a few adult endings and keywords, and the sites the user added. If it matches, it covers the
screen and leaves the page. An address inside a page, in a chat or being typed doesn't count. Without the consent to
read words, sites aren't recognised.

During a banking break, a VPN that leads nowhere takes in the traffic of every app except the chosen one and Google Play
services, and Android drops it unread. That needs no internet permission.

## Status

| Feature | State |
| --- | --- |
| Screen scanning | Works on one phone (Redmi 13C, Android 15) |
| Model output | Matches the desktop result on the same phone |
| Cover, back-out and app lock | Work on the same phone with a **simulated** detection |
| Harmless pages closed by mistake | On 440 made-up feed pages with an ordinary photo of a person, 2.0% on Strict and 1.4% on Balanced. With the quick model alone it was 33% and 23%. 0 of 160 pages without people |
| Time until a picture is covered | On a Redmi 13C, with 24 harmless patterns that a test build treats as forbidden: 0.9 to 1.3 s in the middle, 1.8 s at worst. When Hisn Al-Basar isn't certain, it closes the app about 0.6 s after covering it |
| Finding thumbnails | On 160 made-up pages with one swimwear picture among others, Strict hides 21% for a closer look and closes 6%; before pictures were looked at by themselves it was 2% and 0%. On 160 pages without one, it wrongly hides 6% and closes 1%. Measured on a computer, not yet on a phone |
| Finding explicit content | Not measured. On 160 pages with swimwear, which is a borderline case, Strict closes 40% |
| Blurring only women or only men (Android 11+) | Hisn Al-Basar goes by the face, the body and the clothes together, and by what is more likely. On made-up feed pages with pictures the models never saw, "women" still blurs something on 43% of 287 pages with a man, and nothing on 5.6% of 304 with a woman. Weaker for babies, people over 60 and sports clothes; long black robes of women can be taken for a man's. Faces behind a veil were not measured |
| Site blocking | Works in Chrome on an emulator with Android 15. Other browsers and real phones: not yet tried |
| Strong lock (`direct` only) | Its rules are unit tested. Not yet tried on a phone |
| Banking break and stopped-protection alerts | Built, not yet verified on a phone |
| Behaviour after a restart | Built, not yet verified on a phone |
| Screen capture on Android 7 to 10 | Built, not yet verified on a phone. That nothing is taken or kept while capture is paused is unit tested. When it pauses and resumes is not, and neither is what Android itself does |
| Blurring pictures of people (Android 11+) | Works on test pictures, for whole bodies and also from behind. Of 600 made-up feed pages that show clothes, 22% still get a blur with "everyone", and 9% of 321 with "women"; of pages without anybody, 13% and 3%. Tiny people in the background can be missed. While a page moves, the blur follows the people on it; where that fails, the whole page is softly blurred. It trails a little, most in Chrome, so part of someone can show when a scroll starts. People who scroll into view show until Hisn Al-Basar has looked again, and pictures cut off by the screen edge can be missed |

### Known limitations

- Detection makes mistakes in both directions: it can miss explicit content and block harmless images.
- Content can be visible briefly before it is scanned and covered. Between scans, Hisn Al-Basar rests for up to
  350 ms so that the open app stays smooth. When nothing has changed for a while, it looks every 2 seconds
  instead of every second, so something that starts without any notice from the app can show a second longer.
- Without the strong lock, Hisn Al-Basar can always be turned off or uninstalled in Android's settings, also during a
  waiting time. Google Play [forbids](https://support.google.com/googleplay/android-developer/answer/9888170) preventing that, except
  in parental control or company apps. Changing the phone's clock ends a wait early, and banking breaks
  don't have to wait.
- The strong lock recognises Android's pages by their names and words, which differ between phones, so it can miss
  some. It holds nothing back while Hisn Al-Basar isn't running, and does nothing if another app has the same name as Hisn Al-Basar.
- During a banking break, pictures and videos that are already on the phone aren't checked. The other apps stay
  offline until screen checking is back on, unless the VPN is switched off in Android's settings.
- Screens that an app protects from screenshots can't be scanned.
- Some apps don't tell Android what words they show, so their labels are missed. The hiding needs Android 11.
- On Android 11 to 13, a screenshot also shows our own blur, so Hisn Al-Basar remembers what is behind it. It lifts the
  blur for a moment when that has changed or can't be told, and keeps a film that shows someone blurred as a whole. So
  far this was only tried on an emulator, not on a phone with one of these versions.
- On Android 7 to 10, screen capture must be allowed again after every restart.
- Some phones stop background apps. Setup links to the battery and, on Xiaomi phones, autostart settings.
- Another VPN can't run during a banking break, and one that is set to “Always-on” keeps the break from starting.
- A site can show for a moment before its page is closed. Apps that show pages without their address aren't recognised, and safe search isn't turned on.
- An adult site that isn't on the list opens. The screen check is what is left then.

## Privacy

- Screen images are checked on the phone and are only ever in memory, never saved or sent. On Android 11 and later,
  each one is dropped after its check.
- On Android 7 to 10, Android delivers the images through screen capture, and only while Hisn Al-Basar may check the app in
  front. While an app is being checked, the newest image stays in memory until the next check takes it or a newer one
  replaces it. As soon as Hisn Al-Basar notices the home screen, the settings, Hisn Al-Basar itself or a never-scanned app in front, it
  detaches the capture and drops that image. The same happens during a break and when the accessibility service is off.
- Reading the words on the screen is part of the first consent. Only people who agreed before Hisn Al-Basar could do this, or
  who switch it back on, are asked about it separately. The words are compared with a short list on the phone and
  forgotten: never saved, logged or sent. Password fields and the field being typed in are not read.
- While the strong lock and protection are on, Hisn Al-Basar compares the words on the pages of Android's settings, its package
  installer and Xiaomi's security app with its own name and a few labels, also without that consent. The page of the
  lock says so. Nothing of it is kept.
- Recent scan results (app name, time and result, no images) are kept in memory only.
- The app has no internet permission. Site addresses are compared on the phone and forgotten. The user's own list is stored on the phone only.
- Hisn Al-Basar has no account, ads, analytics or server of its own.
- The models and what they run on are part of the app. Nothing about their use is sent to Google or anybody else.
- Settings, including the list of never-scanned apps, are stored on the phone only and are left out of backups.
- The store version writes nothing to the phone's log. The test versions write times and scores, but no words,
  pictures or app names.

Screen protection asks for consent before it starts.

## Requirements

- **To run:** Android 7.0 (API 24) or later. Google Play services isn't needed.
- **To build:** a recent Android Studio, or a JDK (17 or later) and the Android SDK with platform 37. Gradle
  itself runs on JDK 25 and downloads it if needed.

## Build and test

```sh
git clone https://github.com/KvRae/Hisn-Al-Basar.git
cd Hisn-Al-Basar

./gradlew :app:assembleStoreDebug                          # build
./gradlew :app:assembleStoreFast                           # optimised like the release, to judge speed
./gradlew :app:installDirectDebug                          # install on a connected phone
./gradlew :domain:test :app:testStoreDebugUnitTest :app:testDirectDebugUnitTest :sites:testDebugUnitTest  # unit tests
./gradlew :app:lintStoreDebug :app:lintDirectDebug :sites:lintDebug  # lint
./gradlew :app:connectedStoreDebugAndroidTest              # tests that need a phone
```

There are two builds of the app, and one replaces the other on a phone:

| Name | For | Difference |
| --- | --- | --- |
| `store` | Huawei AppGallery, later Google Play | Never gets in the way of uninstalling. Only the unused name of the setting, `strongLock`, is in its code |
| `direct` | The [release on GitHub](https://github.com/KvRae/hisn-al-basar-website/releases/latest), in the public repository of the website | Offers the optional strong lock, can come back by itself after a banking break, and links to the page with new versions. All of it is in `app/src/direct` |

```sh
./gradlew :app:bundleStoreRelease                          # app/build/outputs/bundle/storeRelease/
./gradlew :app:assembleStoreRelease                        # app/build/outputs/apk/store/release/
./gradlew :app:assembleDirectRelease                       # app/build/outputs/apk/direct/release/
```

The version is in `version.properties`. A release is signed if `HISN_KEYSTORE_FILE`, `HISN_KEYSTORE_PASSWORD`,
`HISN_KEY_ALIAS` and `HISN_KEY_PASSWORD` are set in the environment, and stays unsigned otherwise.

To try the cover without explicit content, turn protection on in a debug build, open an app that is scanned and
run:

```sh
adb shell am broadcast -n com.kvrae.hisn/.SimulateDetectionReceiver
```

## Project layout

```text
domain/              Rules and models. Plain Kotlin, so it can't depend on Android
  detection/         Scores, strictness, scan areas
  protection/        App lock, banking break, alerts, choice of app to scan
  settings/, setup/  Settings and their repository interface, setup steps
app/                 The app: package com.kvrae.hisn
  data/              Stored settings, detection models, installed apps, photos
  capture/           Accessibility service, screen watcher, screenshots
  blocking/          Screen cover and blur
  guard/, setup/     Alerts, and shortcuts to Android's settings screens
  channel/           What differs between the store build and the one for GitHub
  ui/                Compose screens and the ViewModel, one folder per section
app/src/direct/      The strong lock and coming back after a break, only in the build for GitHub
sites/               The list of adult sites
tools/               Blocklist generator, model training and conversion
```

Screens and services depend on `data` and `domain`; `domain` depends on neither. Don't rename or move
`capture/ProtectionService`: Android stores its name, so protection would switch off on every phone that updates.

## Updating the blocklist

This needs Python 3.9 or later. Run it from the project folder:

```sh
curl -fL -o hosts.txt https://raw.githubusercontent.com/StevenBlack/hosts/master/alternates/porn-only/hosts
python3 tools/build_blocklist.py hosts.txt sites/src/main/assets/blocklist.bin
```

The source list changes over time, so the result will differ from the committed file. Run the `sites` unit tests afterwards.

## Credits

- Detection models: [GantMan/nsfw_model](https://github.com/GantMan/nsfw_model) 1.2.0, MIT, and
  [Marqo/nsfw-image-detection-384](https://huggingface.co/Marqo/nsfw-image-detection-384), Apache 2.0
- Blocklist: derived from [StevenBlack/hosts](https://github.com/StevenBlack/hosts), MIT, which
  merges lists under MIT and CC BY 4.0
- Font: [Readex Pro](https://github.com/ThomasJockin/readexpro), SIL Open Font License 1.1
- Verses (Quran 24:30 at the start and on the cover, 4:28 with the waiting time and while an app rests, 19:59 before site blocking is turned off, 39:53 before uninstalling) and prayers: set in [Amiri Quran](https://github.com/aliftype/amiri), SIL Open Font License 1.1
- Logo lettering: [Amiri](https://github.com/aliftype/amiri), SIL Open Font License 1.1

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for details, and
[CONTRIBUTING.md](CONTRIBUTING.md) to help.

## Licence

No licence has been chosen for Hisn Al-Basar yet. Until one is added, no permission is given to use, copy or distribute
the project's own code. Third-party parts keep their own licences.
