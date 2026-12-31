# Putting Hisn Al-Basar on Huawei AppGallery, step by step

For somebody who has never published an app. Work from top to bottom.

- **[YOU]** Only you can do this: it needs your identity, your keys, your phone or your decision.
- **[PASTE]** Copy the text or file as it is.
- **[CHOOSE]** Pick this answer in the console.

Rules and field names come from Huawei's own guides, read on 29 December 2026 (list in [RISKS.md](RISKS.md)). I had no access to
the console itself, so a field may look different or be new. Never put your e-mail address or other personal details into
this repository. They belong only in the console.

## 0. Fix first: don't submit before these are done

| | What | Why |
| --- | --- | --- |
| ☐ **[YOU]** | **Try the privacy links in the final build**: one on the page where the user agrees, one at the bottom of “Permissions”. Try both in Arabic and in English | Huawei rules 7.1 and 7.5 want the policy to be easy to find, and within reach before the user agrees. If a link is missing or leads nowhere, don't submit |
| ☐ **[YOU]** | **Privacy policy is online** in both languages, and says what the app really does. Open <https://kvrae.tech/hisn-al-basar-website/privacy/> and <https://kvrae.tech/hisn-al-basar-website/en/privacy/>. Turn on "Enforce HTTPS" in the Pages settings of the site that owns `kvrae.tech` | Huawei opens the link. On 29 December 2026 the pages were not online yet, and the domain also answered without encryption |
| ☐ **[YOU]** | **Test the store build on a real Huawei phone**, all the steps in [REVIEWER_NOTES.md](REVIEWER_NOTES.md) | Hisn Al-Basar has only been tested on one phone, with Android 15. Reviews say that Huawei's current phones outside China are based on Android 12, and older ones can have Android 10. The Android 7 to 10 way of checking the screen has never been tried on a phone |
| ☐ | **Decide what happens after “No thanks”** | Now the welcome page comes back and the app stays open, since Huawei's rules are against apps that close on people who refuse. Nothing in the app works without that permission |

**No Huawei phone?** Huawei offers Cloud Debugging (a remote phone) in AppGallery Connect. It may not allow every setting that Hisn Al-Basar needs.

**Blurring people needs Android 14.** So it will probably not work on most Huawei phones. The listing says so, and
the Huawei screenshots don't show it.

## 1. Developer account **[YOU]**

1. ☐ Create a HUAWEI ID at [developer.huawei.com](https://developer.huawei.com/consumer/en/) and register as a developer.
2. ☐ Choose **Individual**, unless you have a registered company. An individual must be of legal age.
3. ☐ Have ready, both with your full name in English letters:
   - your ID card **or** passport **or** another official document with a photo, issued by the country you choose;
   - a bank document (bank card, statement or account letter), valid for at least 6 more months.
4. ☐ Upload them. Huawei says it answers in 1 to 2 working days, by e-mail.
5. ☐ Accept the agreements yourself after reading them.

The developer name you verify is shown to users. As an individual you can't choose freely here.

## 2. Build the file

1. ☐ **[YOU]** Create a signing key and keep **two safe copies** and its passwords. If it is lost, you can't update the app for people who have it.
2. ☐ Raise the version if needed: `version.properties` (`VERSION_NAME=1.0.0`, `VERSION_CODE=1`). The name of the changelog file must match the code: `changelogs/1.txt`.
3. ☐ Build the signed **store** version. Its APK is in `app/build/outputs/apk/store/release/`.
4. ☐ Check it. The first command must list no `BIND_DEVICE_ADMIN`:

   ```sh
   python3 store/check_store.py path/to/the/merged/store/release/AndroidManifest.xml
   unzip -l app/build/outputs/apk/store/release/*.apk | grep lib/arm64-v8a
   unzip -l app/build/outputs/apk/store/release/*.apk | grep -i gms
   ```

   The second must list some files, and the third none: a file with `gms` in its name would belong to Google Play.

**APK or AAB? Take the APK for Huawei.** Both are accepted. An AAB needs Huawei's App Signing service, where Huawei holds the
key. With the APK, you keep your own key and have one step less.

| Huawei's rule | Hisn Al-Basar |
| --- | --- |
| Package under 4 GB | **[YOU]** Read the size of the final signed APK (`ls -lh` on the file). It is far below: a few dozen MB |
| Phone packages must be 64-bit | That APK has `arm64-v8a` libraries |
| Package name not used by a released app | `com.kvrae.hisn`. The console tells you if it is taken |
| Target Android version | The package must name one. I found no minimum in Huawei's guides. Hisn Al-Basar targets 37 |
| Not debuggable | Use only the `release` build |
| Same name in package and listing | “حصن البصر” in Arabic, “Hisn Al-Basar” in English |

## 3. Create the app

AppGallery Connect > **Apps and atomic services** > **Android** > **Release**.

| Field | Answer |
| --- | --- |
| Package type | **[CHOOSE]** APK (Android app) |
| Device | **[CHOOSE]** Mobile phone (includes tablets) |
| App name | **[PASTE]** `Hisn Al-Basar` |
| App category | **[CHOOSE]** App. It can't be changed later |
| Default language | **[CHOOSE]** English (US). Huawei requires it for releases outside mainland China |
| Add to project | **[CHOOSE]** No. That is for Huawei's own services, and Hisn Al-Basar uses none |

## 4. Page "App information"

**The workflow fills in most of this.** Choose the countries in step 5 first, then run **Actions > Release** with the mode
`huawei`. It sends the names, introductions, new features, icon and screenshots in both languages, the privacy policy, and
the package. Check them here; paste only what is missing. The **[CHOOSE]** rows stay yours.

| Field | Limit | English (US) | Arabic |
| --- | --- | --- | --- |
| App name | 30 | **[PASTE]** `fastlane/metadata/android/en-US/title.txt` | **[PASTE]** `…/ar/title.txt` |
| Full introduction | 8000 | **[PASTE]** `…/en-US/full_description.txt` | **[PASTE]** `…/ar/full_description.txt` |
| Brief introduction | 80 | **[PASTE]** `…/en-US/short_description.txt` | **[PASTE]** `…/ar/short_description.txt` |
| New features | 500 | **[PASTE]** `…/en-US/changelogs/1.txt` | **[PASTE]** `…/ar/changelogs/1.txt` |
| Icon | PNG up to 2 MB, 216 or 512 px square | **[PASTE]** `store/icon/icon-216.png` | the same |
| Screenshots | 3 to 8 | `fastlane/metadata/android/en-US/images/phoneScreenshots/` | `…/ar/images/phoneScreenshots/` |
| Introduction video | optional, 720 x 1280, 15 s to 2 min | `store/huawei/video/store-en.mp4` | `store/huawei/video/store-ar.mp4` |

Add Arabic with **Manage languages**. Each language needs a green check mark.

Huawei says a brief introduction looks best with 25 characters or fewer. If the page cuts it off, use these:

```text max=25
Your screen, kept decent
```

```text max=25
شاشة نظيفة على هاتفك
```

| Field | Answer |
| --- | --- |
| Compatible devices | **[CHOOSE]** Mobile phone only |
| Category | **[CHOOSE]** Apps > Tools > Security. If it is not offered or Huawei changes it: Tools > Tools. **Not** Kids |
| Developer and provider name | Filled in from your verification |
| Website | Huawei offers this field only to companies outside mainland China. If you see it: `https://kvrae.tech/hisn-al-basar-website/` |
| Contact information | **[YOU]** Only in the console. Public support: `https://github.com/KvRae/hisn-al-basar-website/issues` |

**Keywords.** The guides I read have no such field. If the console shows one:

```text max=100
digital wellbeing, self-control, screen filter, family, focus, safe search, site blocker, privacy
```

```text max=100
ضبط النفس، غض البصر، حماية الشاشة، الأسرة، البحث الآمن، حجب المواقع، الخصوصية
```

## 5. Page "Version information"

| Field | Answer |
| --- | --- |
| Countries/regions | **[YOU]** Choose **Selected countries/regions**. Suggestion: Arabic-speaking countries first. Leave out **mainland China** (see below) and don't tick "New countries/regions" |
| Open testing | **[CHOOSE]** No for the release. **Yes** first is a good idea if you know people with Huawei phones |
| App package | **[YOU]** Upload the signed store APK |
| Payment type | **[CHOOSE]** Free. It can't be changed after the release |
| In-app purchases | **[CHOOSE]** None |
| Content rating | Answers in [PRIVACY_ANSWERS.md](PRIVACY_ANSWERS.md) |
| Privacy description (if shown) | **[PASTE]** from [PERMISSIONS.md](PERMISSIONS.md) |
| Highly sensitive permissions (if shown) | **[CHOOSE]** the use closest to "main function of the app", paste the reason, add the demo video `store/huawei/video/review-en.mp4` |
| Privacy policy URL | **[PASTE]** `https://kvrae.tech/hisn-al-basar-website/en/privacy/` (Arabic: `https://kvrae.tech/hisn-al-basar-website/privacy/`) |
| Data subject right URL | Optional, leave empty |
| Privacy tags: collect personal data | **[CHOOSE]** No. Reasons in [PRIVACY_ANSWERS.md](PRIVACY_ANSWERS.md) |
| Generative AI service | **[CHOOSE]** Not involved |
| Copyright certificate | Optional outside mainland China. Leave empty if you have none |
| Publication number | Only for games |
| For reviewer | **[PASTE]** from [REVIEWER_NOTES.md](REVIEWER_NOTES.md) |
| Release time | **[CHOOSE]** Immediately after approval |

### Why not mainland China

It needs more than the other countries: registration of the app with the authorities, Simplified Chinese in the app and
the listing, and, for religious information services online, a special licence. Hisn Al-Basar shows Quran verses and prayers, so
that licence may apply. Phones sold there may also run a newer HarmonyOS that can't install Android apps. If you ever want it, ask a specialist
there first.

## 6. Last look, then submit **[YOU]**

- ☐ `python3 store/check_store.py` finds no problem.
- ☐ Everything in step 0 is done.
- ☐ Privacy links open on a phone without being signed in to anything.
- ☐ Screenshots are from this version and show no private things.
- ☐ You installed exactly this file, went through the reviewer's steps, and uninstalled it.
- ☐ **Submit**. Huawei's guides say 1 to 3 working days in one place and 3 to 5 in another. The answer comes by e-mail.

## 7. If it is rejected

That is common and not the end. Read which rule the e-mail names, look it up in [RISKS.md](RISKS.md), change what is needed and submit
again. Answer in a friendly way, with facts and the demo video. Don't hide a function to get through:
Huawei can close an account for that (rule 4.4).

## 8. Later updates

Same key, same package name, a higher `VERSION_CODE`, a new `changelogs/<code>.txt` in both languages. If permissions or
data use changed, update the privacy policy, the permission reasons and the rating first.

If Hisn Al-Basar is on Google Play by then, Huawei may ask you to prove that both are yours, by e-mail from the same contact.
