# Third-party notices

The app shows the same on its page "Licences", from `app/src/main/java/com/kvrae/hisn/ui/licences/Credit.kt`. Change
both together.

## Files included in this repository

### NSFW detection model

- File: `app/src/main/assets/nsfw_v1_2_0.tflite`, unchanged (`saved_model.tflite` of the release)
- Source: [GantMan/nsfw_model, release 1.2.0](https://github.com/GantMan/nsfw_model/releases/tag/1.2.0)
- Licence: MIT, Copyright (c) 2020 The nsfw_model Developers
- Full text: [`app/src/main/assets/licenses/nsfw_model.txt`](app/src/main/assets/licenses/nsfw_model.txt)

The upstream licence notes that the project also contains third-party material under other licences. Its
[history](https://github.com/GantMan/nsfw_model/commit/b5ac1ed) says what is meant: training code copied from
TensorFlow. Hisn Al-Basar contains only the trained model, not that code.

### Second opinion model

- File: `app/src/main/assets/second_opinion.tflite`, converted and stored in 8 bits with
  `tools/convert_second_opinion.py`
- Source: [Marqo/nsfw-image-detection-384](https://huggingface.co/Marqo/nsfw-image-detection-384)
- Licence: Apache License 2.0
- Full text: [`app/src/main/assets/licenses/timm.txt`](app/src/main/assets/licenses/timm.txt)

### Face detection model

- Files: `app/src/main/assets/faces_832x384.tflite` and `faces_384x832.tflite`, converted with
  `tools/convert_face_model.py`
- Source: [YuNet, 2023mar](https://huggingface.co/opencv/face_detection_yunet)
- Licence: MIT, Copyright (c) 2020 Shiqi Yu
- Full text: [`app/src/main/assets/licenses/yunet.txt`](app/src/main/assets/licenses/yunet.txt)

### Body detection model

- File: `app/src/main/assets/bodies.tflite`, unchanged
- Source: [YOLOX-Nano for LiteRT](https://huggingface.co/litert-community/yolox-nano-litert), from
  [Megvii YOLOX](https://github.com/Megvii-BaseDetection/YOLOX)
- Licence: Apache License 2.0, Copyright (c) 2021-2022 Megvii Inc.
- Full text: [`app/src/main/assets/licenses/yolox.txt`](app/src/main/assets/licenses/yolox.txt)

### Women and men model

- File: `app/src/main/assets/gender.tflite`, trained for Hisn Al-Basar with `tools/train_gender_model.py`
- Training pictures: [FairFace](https://github.com/joojs/fairface) by Kimmo Kärkkäinen and Jungseock
  Joo, licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). They were cropped,
  resized and altered at random for training, and are not included.
- Full text: [`app/src/main/assets/licenses/cc_by_4_0.txt`](app/src/main/assets/licenses/cc_by_4_0.txt)
- Starting weights: [mobilenetv3_small_100.lamb_in1k](https://huggingface.co/timm/mobilenetv3_small_100.lamb_in1k)
  from timm, Apache License 2.0, changed by further training
- Full text: [`app/src/main/assets/licenses/timm.txt`](app/src/main/assets/licenses/timm.txt)

### Person model

- File: `app/src/main/assets/person.tflite`, trained for Hisn Al-Basar with `tools/train_person_model.py`
- Training pictures: people, clothes and things cut out of [Open Images V7](https://storage.googleapis.com/openimages/web/index.html).
  Its boxes and labels by Google LLC are licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
  and its pictures are listed as [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/). They were
  cropped, resized and altered at random for training, and are not included.
- Full texts: [`cc_by_4_0.txt`](app/src/main/assets/licenses/cc_by_4_0.txt) and
  [`cc_by_2_0.txt`](app/src/main/assets/licenses/cc_by_2_0.txt)
- Starting weights: [mobilenetv3_large_100.ra_in1k](https://huggingface.co/timm/mobilenetv3_large_100.ra_in1k)
  from timm, Apache License 2.0, changed by further training
- Full text: [`app/src/main/assets/licenses/timm.txt`](app/src/main/assets/licenses/timm.txt)

### Readex Pro font

- Files: `app/src/main/res/font/readex_pro_regular.ttf` and `readex_pro_semibold.ttf`, two fixed
  weights taken from the variable font
- Source: [Readex Pro](https://github.com/ThomasJockin/readexpro)
- Licence: SIL Open Font License 1.1, Copyright 2018 The Readex Pro Project Authors
- Full text: [`app/src/main/assets/licenses/readex_pro.txt`](app/src/main/assets/licenses/readex_pro.txt)

### Amiri Quran font

- File: `app/src/main/res/font/amiri_quran.ttf`, unchanged, for the verse shown at the start
- Source: [Amiri](https://github.com/aliftype/amiri)
- Licence: SIL Open Font License 1.1, Copyright 2010-2022 The Amiri Quran Project Authors
- Full text: [`app/src/main/assets/licenses/amiri_quran.txt`](app/src/main/assets/licenses/amiri_quran.txt)

### Logo lettering

- Files: `logo_word.xml`, `ic_hisn.xml` and `ic_launcher_*.xml` in `app/src/main/res/drawable/`,
  drawn with `tools/draw_logo.py`. The font itself is not included.
- Source: [Noto Nastaliq Urdu](https://github.com/notofonts/nastaliq), Copyright 2022 The Noto Project Authors
- Licence: SIL Open Font License 1.1
- Full text: [`app/src/main/assets/licenses/noto_nastaliq.txt`](app/src/main/assets/licenses/noto_nastaliq.txt)

### Adult-site blocklist

- File: `sites/src/main/assets/blocklist.bin`, hashed from the source by `tools/build_blocklist.py`
- Source: [StevenBlack/hosts](https://github.com/StevenBlack/hosts), "porn-only" list
- Licence of that repository: MIT, Copyright © 2026 Steven Black
- Full text: [`sites/src/main/assets/licenses/stevenblack_hosts.txt`](sites/src/main/assets/licenses/stevenblack_hosts.txt)

That list is merged from these, checked on 2026-12-29. Only hashes of the names are included, names inside
another listed name were dropped, and a few large shared services were taken out. The licence texts are in
`sites/src/main/assets/licenses/`, and CC BY 4.0 is in `app/src/main/assets/licenses/cc_by_4_0.txt`.

| Source | Licence |
| --- | --- |
| [Sinfonietta/hostfiles](https://github.com/Sinfonietta/hostfiles), pornography and snuff | MIT, Copyright (c) 2016 Sinfonietta |
| [Clefspeare13/pornhosts](https://github.com/Clefspeare13/pornhosts), as kept by StevenBlack/hosts | MIT, as the file itself says. GitHub has blocked the original project since 2021 |
| [bigdargon/hostsVN](https://github.com/bigdargon/hostsVN), adult | MIT, Copyright (c) 2026 BigDargon |
| [tiuxo/hosts](https://github.com/tiuxo/hosts), porn | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| [brijrajparmar27/host-sources](https://github.com/brijrajparmar27/host-sources), adult | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) according to StevenBlack/hosts. The project itself names no licence |

### Test picture

- File: `app/src/androidTest/assets/chat.png`, a drawn contact list
- Faces: NASA portraits of the Apollo 11 crew and Eileen Collins, public domain

### Gradle wrapper

- Files: `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`
- Source: [Gradle](https://github.com/gradle/gradle)
- Licence: Apache License 2.0

### Notices of LiteRT

- File: `app/src/main/assets/licenses/litert_notices.txt`, the unchanged `THIRD_PARTY_NOTICE.txt` of LiteRT 2.3.2, taken
  from `litert-2.3.2.aar`. `litert-api` ships the same file. The app shows it from the card of LiteRT.
- What it is: the licences of the parts inside LiteRT's own libraries, such as Abseil, Eigen, FlatBuffers and XNNPACK,
  as LiteRT lists them. Among them is the Mozilla Public License 2.0.
- When the version of LiteRT changes, take the file from the new `.aar` again.

## Libraries downloaded by the build

The text of the Apache License 2.0 is in `app/src/main/assets/licenses/apache_2_0.txt`.

Main direct dependencies, with the licence each one declares. Versions are in
`gradle/libs.versions.toml`. This is not a complete list of transitive dependencies. LiteRT also asks for Google
Play libraries, which have their own terms; the build leaves them out.

| Library | Licence |
| --- | --- |
| Kotlin, kotlinx.coroutines and kotlinx.serialization | Apache License 2.0 |
| AndroidX and Jetpack Compose | Apache License 2.0 |
| [LiteRT](https://github.com/google-ai-edge/LiteRT) | Apache License 2.0 |
| Guava, Error Prone, J2ObjC and JSpecify annotations (brought along by others) | Apache License 2.0 |
| JUnit 4 (tests only) | Eclipse Public License 1.0 |
