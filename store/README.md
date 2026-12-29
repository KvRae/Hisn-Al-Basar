# Store submission

Everything needed to put the **store** build of Hisn Al-Basar on Huawei AppGallery, and later on Google Play.

| File | What it is for |
| --- | --- |
| [huawei/CHECKLIST.md](huawei/CHECKLIST.md) | **Start here.** Every step and every console field, in order |
| [huawei/RISKS.md](huawei/RISKS.md) | What could get Hisn Al-Basar rejected, with Huawei's own rules and sources |
| [huawei/PERMISSIONS.md](huawei/PERMISSIONS.md) | Why Hisn Al-Basar needs each permission, ready to paste |
| [huawei/PRIVACY_ANSWERS.md](huawei/PRIVACY_ANSWERS.md) | Answers for the privacy and content questions |
| [huawei/REVIEWER_NOTES.md](huawei/REVIEWER_NOTES.md) | How a reviewer tests Hisn Al-Basar safely, ready to paste |
| [ACCESSIBILITY.md](ACCESSIBILITY.md) | What the app tells the user, and a script for the demo video |
| [SCREENSHOTS.md](SCREENSHOTS.md) | The screenshots: what they show, and how to renew them |
| [google-play/DECLARATIONS.md](google-play/DECLARATIONS.md) | The same for Google Play |
| `icon/icon-216.png` | Icon for AppGallery, drawn from the app's own icon |
| `../fastlane/metadata/android/` | Listing texts, screenshots and feature graphic in Arabic and English, used for both stores |

After changing any text, run:

```sh
python3 store/check_store.py                       # against the manifests in the source
python3 store/check_store.py path/to/merged/AndroidManifest.xml   # against a built one
```

It checks the length of every text to paste, that listings name no other brands and stay gentle, that every
button quoted as **“…”** exists in the app, and that every permission is explained.
