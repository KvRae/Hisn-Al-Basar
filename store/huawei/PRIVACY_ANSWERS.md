# Answers about privacy and content

Each answer was checked against the code on 29 December 2026. If the app changes, check them again: Huawei can
remove an app for false answers.

## Privacy

| Question or field | Answer | Why this is true |
| --- | --- | --- |
| Privacy policy URL, Arabic listing | `https://kvrae.tech/hisn-al-basar-website/privacy/` | |
| Privacy policy URL, English listing or if there is only one field | `https://kvrae.tech/hisn-al-basar-website/en/privacy/` | |
| Data subject right URL (optional) | Leave empty, or use the privacy policy if it has such a section | There is no account and no stored user data outside the phone |
| Collect personal data? | **No** | See below |
| Service scenarios and data items | Not shown after "No" | |
| Third parties or built-in SDKs that collect data | None | No analytics or advertising library in the build files. The Google Play libraries that LiteRT asks for are left out, and the store APK has no file of theirs |
| Does it have accounts or sign-in? | No | |
| Is data sent abroad? | No | There is no server |
| How can users delete their data? | Clear the app's storage, or uninstall it | Settings are only on the phone and are left out of backups |

### Why "No" is the honest answer, and its one weak spot

Hisn Al-Basar **looks at** very private things: the screen and its words. It checks them in memory and forgets them.
On Android 7 to 10, screen capture delivers pictures only while Hisn Al-Basar may check the app in front, and the newest one stays in
memory until the next check takes it or a newer one replaces it. As soon as Hisn Al-Basar notices an app the user excluded, the home
screen, the settings or Hisn Al-Basar itself in front, during a bank break and while the accessibility service is off, capture is
detached and a picture still held is dropped. This has not been tried on a phone with these versions yet.
Nothing is sent to the developer or to anybody the developer works with. In Huawei's form, "collect" is about
personal data that the app or its components gather, so the answer is **No**.

The weak spot is site blocking. When it is on, Hisn Al-Basar passes the names of allowed sites to the DNS server of the
phone's own network, and for safe search it asks for the search engine's safe address. The same lookups would go
to the same network without Hisn Al-Basar, but it is now Hisn Al-Basar that sends them. The developer never receives them. The text
below says so openly. If Huawei sees it differently, answer **Yes > App functionality > App information > Browsing
history**.

If you are asked to explain:

```text max=500
The app does not collect personal data. Screen images and words are checked in memory on the phone, then discarded, and never saved or sent. Site names are checked on the phone, and allowed ones are looked up by the phone's own network as usual. The developer has no server and receives nothing. Settings stay on the phone and are excluded from backups. There are no accounts, ads or analytics.
```

### If somebody asks about faces

The optional blur looks for faces and bodies in the picture on the screen, and estimates woman or man, in order to
cover them. It does not recognise who someone is, makes no template and stores nothing. So don't tick "Facial
recognition features".

### What is stored on the phone

Useful if a reviewer asks: the language, consent and settings, the chosen strictness, blur and waiting time, the apps
the user excluded, the times of recent bank breaks, and whether site blocking is on. The list on the
**“Activity”** page (app name, time, result) is only in memory and disappears when Hisn Al-Basar restarts.

## Content rating questionnaire

I couldn't see the questions: they are inside the console. Answer about what **the app itself** shows, which is:

| Topic | Answer |
| --- | --- |
| Violence, blood, fear | None |
| Sexual content or nudity | None. The app hides it and contains no such pictures |
| Bad language, crude humour | None |
| Gambling, simulated gambling, loot boxes | None |
| Alcohol, tobacco, drugs | None |
| Users can talk to each other or share content | No |
| Contains ads or purchases | No |
| Shares the user's location | No |
| Unrestricted web access or a browser | No |
| Religious content | Yes, if asked: short Quran verses and prayers |
| Made specially for children | **No** |

Then take the rating the console offers. Don't choose 18+ to be careful: Huawei says that 18+ apps may not be
approved in some countries, and apps only for adults may have to check ages. If you are asked whether the app is only for
kids, choose **No**.

## AI declaration

**Generative AI service: Not involved.** Hisn Al-Basar's models only judge pictures. They don't create text, images, audio or
video.
