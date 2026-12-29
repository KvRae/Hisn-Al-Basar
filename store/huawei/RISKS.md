# Will Huawei accept Hisn?

**There is a real risk of rejection, at least the first time.** Nobody can give a serious percentage. Hisn does things that harmful apps also do: it watches the
screen, covers other apps, sends the user back to the home screen, runs a VPN and stays active in the background. A
reviewer has to understand that the user wants this. I found **no** Huawei rule that forbids apps like Hisn, and none that
clearly allows them. I also found no rule that names accessibility services or VPN apps.

## Must be fixed before submitting

| Rule | What it says, in short | Hisn on 29 December 2026 |
| --- | --- | --- |
| 7.1, 7.5 | An easy-to-find link to the privacy policy inside the app, available before asking for consent | In the app: on the page where the user agrees, and at the bottom of “Permissions”. The policy itself must be online first |
| 3.1, 3.3 | Works on common Huawei devices | **Never tested on one** |

## Likely questions

| Rule | What it says, in short | Why it could hit Hisn | What helps |
| --- | --- | --- | --- |
| Malicious App Policy 4.4 | Don't delay closing the app or do it only after a countdown | The waiting time, and the five prayers before protection turns off | It is off until the user chooses it. System settings always work at once. The notes say so. **This is the function most likely to be misunderstood** |
| Malicious App Policy 1.3; 2.9, 2.17 | Don't block or disturb other apps | Hisn closes apps for a while and filters sites | It does so by the user's wish. Show the consent page in the video |
| 2.11 | Don't abuse app locks | An app stays closed for 30 seconds or 5 minutes | Explain it, as the notes do |
| 2.10 | Don't trick users into turning on "auxiliary functions" | The setup leads to the accessibility switch | A full explanation comes first |
| 7.16; Malicious App Policy 1.5 | Don't refuse the app, or close it, when the user says no | **“No thanks”** closes the whole app, although site blocking works without that permission | Better to change the app |
| Malicious App Policy 5 | Don't keep running in the background without need | It has to run all the time | The user turns it on, and can turn it off |
| 2.11; Malicious App Policy 2 | Don't disturb the phone with pop-ups | After the system switch is turned off, a notification comes back every 5 minutes until protection is also turned off in Hisn | The notes explain it. Fewer reminders would be safer |
| 7.8, 7.9, 7.18 | Clear consent and as little data as possible | It sees the whole screen | Everything stays on the phone, with separate consent for sites |
| 4.9 | No names or links of adult sites in the app | A few such names are in the code as plain words, to recognise them. An automatic scan could find them. The long list is stored only as numbers (hashes) | Could be stored as hashes too |
| 1.2, 1.3 | The name must be unique, not a common word | “حصن” is an ordinary Arabic word (fort), and well-known prayer apps have names that begin with it | Search AppGallery for the name first. If needed, a longer name in the app **and** the listing |
| 1.4, 1.16 | No special characters, no other platforms or brands in the listing | | The listing names no brand except Android, where a version is needed. Leave the site blocking page's line with search engine names out of the screenshots |
| 4.3 | Avoid full categories | "Tools" is crowded | Say what is special: on the phone, in Arabic, private |
| 4.14 and local rules | Respect religions. Huawei checks each country | Quran verses and prayers | They must be exact and have a source. Some countries may be removed from your list |

## Common reasons that have nothing to do with the idea

From Huawei's own FAQ: crashes or a blank page at the start, functions that don't work, test data, a listing that doesn't match the app,
a common word as the name, other brands without permission, and missing information for the reviewer.

## Other findings in the app

- **Google Play services files.** The APK of 29 December 2026 still contained `libtensorflowlite_jni_gms_client.so` and
  `liblitert_compiledmodel_gms_client.so`, which come with LiteRT. The Java part of Google's libraries is left out by the build. I haven't seen a
  problem from them, but an automatic scan may take Hisn for an app that needs Google services. Whether they can
  be left out safely has to be tried.
- **Two stores and GitHub.** All versions have the same package name. Someone can switch between them without uninstalling only if they are
  signed with the same key. If a store makes its own key, this doesn't work.
- **Other stores.** Huawei says it warns users if it finds the same app distributed elsewhere. The GitHub version may cause such a
  notice.

## Not found or not confirmed

- The console itself, its rating questions and its exact list of (highly) sensitive permissions: these need a developer account.
- A minimum target Android version, a keyword field, and the size of the "For reviewer" field for phones.
- Whether the console asks sellers in the EU for more information.
- What Huawei really decides about such apps. Only a submission shows that.

## Sources

Huawei's pages load their text with JavaScript, so they look empty in simple tools. I read the text from the same
public address that the pages load it from, in English, on 29 December 2026.

- [AppGallery Review Guidelines](https://developer.huawei.com/consumer/en/doc/app/50104), chapters
  [1](https://developer.huawei.com/consumer/en/doc/app/50104-01), [2](https://developer.huawei.com/consumer/en/doc/app/50104-02),
  [3](https://developer.huawei.com/consumer/en/doc/app/50104-03), [4](https://developer.huawei.com/consumer/en/doc/app/50104-04),
  [7](https://developer.huawei.com/consumer/en/doc/app/50104-07), [8](https://developer.huawei.com/consumer/en/doc/app/50104-08)
- [Malicious App Policy](https://developer.huawei.com/consumer/en/doc/50114) and [App Review FAQs](https://developer.huawei.com/consumer/en/doc/app/50106)
- [Creating an Android app](https://developer.huawei.com/consumer/en/doc/app/agc-help-createapk-0000001912873100),
  [Releasing an APK](https://developer.huawei.com/consumer/en/doc/app/agc-help-releaseapkrpk-0000001106463276),
  [Releasing an App Bundle](https://developer.huawei.com/consumer/en/doc/app/agc-help-releasebundle-0000001100316672),
  [Release FAQs](https://developer.huawei.com/consumer/en/doc/app/agc-help-releasefaq-0000001110342644)
- [Sizes of icons, screenshots and videos](https://developer.huawei.com/consumer/en/doc/app/agc-help-app-material-requirement-0000001146534651)
- [App Signing for a new app](https://developer.huawei.com/consumer/en/doc/development/AppGallery-connect-Guides/agc-appsigning-newapp-0000001052418290)
  and [package error codes](https://developer.huawei.com/consumer/en/doc/app/agc-help-androiderror-0000001652151797)
- [Privacy tags](https://developer.huawei.com/consumer/en/doc/distribution/app/privacy-label), [age ratings](https://developer.huawei.com/consumer/en/doc/app/50125),
  [categories](https://developer.huawei.com/consumer/en/doc/50103)
- [Identity check for individuals](https://developer.huawei.com/consumer/en/doc/start/ibca-0000001062388135)
- [Qualifications for mainland China](https://developer.huawei.com/consumer/en/doc/app/80301) and [ICP filing](https://developer.huawei.com/consumer/en/doc/app/50111-03)
- Android version of current Huawei phones (not from Huawei): GSMArena's reviews of the [Pura 80 Ultra](https://www.gsmarena.com/huawei_pura_80_ultra-review-2863p4.php)
  and [Mate X6](https://m.gsmarena.com/huawei_mate_x6-review-2781p4.php), as shown in search results
