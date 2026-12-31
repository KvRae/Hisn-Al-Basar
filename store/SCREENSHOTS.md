# Screenshots

Numbers 1 to 6 are done, in both languages: the store build of 30 December 2026 on an emulator with Android 15, in frames with
the captions below. Huawei gets them by itself with the draft, see [RELEASING.md](../docs/RELEASING.md). Google's feature
graphic is next to them. Numbers 7 and 8 are still missing; no store needs them.

When the app looks different, take them again and run:

```sh
python3 store/frame_screenshots.py SHOTS Amiri-Bold.ttf ArefRuqaa-Bold.ttf
```

`SHOTS` has the folders `ar` and `en-US` with the plain screenshots. The captions are in the script.

## Sizes

| | AppGallery | Google Play |
| --- | --- | --- |
| Number | 3 to 8 per language | 2 to 8 per kind of device |
| Size | 450 x 800 or 800 x 450. Sides between 320 and 3840 px | Sides between 320 and 3840 px |
| File | PNG or JPG up to 2 MB, WebP up to 100 KB | JPEG or 24-bit PNG without transparency, up to 8 MB |
| Extra | | Feature graphic, 1024 x 500, JPEG or 24-bit PNG |

**Make them all 1080 x 1920, PNG without transparency, under 2 MB.** That has the 9:16 shape Huawei names and fits
Google's limits. The script does that, and leaves out the status bar.

## Which ones, in this order

Take each once with the app in Arabic and once in English.

| # | Page | Caption, English | Caption, Arabic | Take care |
| --- | --- | --- | --- | --- |
| 1 | Home, with **“You’re protected”** | A calmer phone | هاتف أهدأ | Protection really on. The card with the growing figure may show a layer to add |
| 2 | Welcome page | What is on your screen stays on your phone | ما على شاشتك يبقى على هاتفك | |
| 3 | **“How strict should Hisn Al-Basar be?”** | You choose how strict it is | أنت تختار درجة التشدد | |
| 4 | **“Close inappropriate sites”** | Blocks sites on the built-in list | يحجب المواقع الموجودة في القائمة | The names of search engines must not be visible. The script ends the picture before them |
| 5 | Waiting time | Time to think in a weak moment | وقت للتفكير في لحظة الضعف | Show the verse whole or not at all. Never cut it |
| 6 | **“What you’ve allowed”** | See every permission and why | كل إذن وسببه | |
| 7 | **“Test a photo”** with a landscape | Try it on your own photo | جرّبه على صورة من عندك | Your own photo, without people |
| 8 | **“Blur pictures of people”**, only Google Play | Blur people, keep the app open (Android 14 or later) | تمويه الأشخاص مع بقاء التطبيق مفتوحًا (أندرويد 14 أو أحدث) | The drawn example in the app, no real people |

Captions are optional. The app's own pages also explain themselves.

## Rules for all of them

- Only pages of the store build. Nothing from the version on GitHub that the store build doesn't have.
- At least three clearly different pictures, sharp, upright and complete.
- No real names, messages, other apps' names or logos. The **“Activity”** page lists other apps, so leave it out or show it empty.
- No inappropriate picture, not even blurred.
- Clean status bar: full battery, no notifications.
- Put them in `fastlane/metadata/android/<ar or en-US>/images/phoneScreenshots/1.png`, `2.png` and so on. Number 8 only for Google Play: Huawei's draft takes every picture in that folder.
