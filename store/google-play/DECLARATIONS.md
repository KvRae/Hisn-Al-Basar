# Google Play: answers for later

Hisn Al-Basar goes to AppGallery first. This file keeps the answers for Google Play, read from Google's help pages on 29 December 2026. I had
no access to the Play Console. Read the rules again before submitting, because Google changes them often.

## Before you start **[YOU]**

- A developer account with an identity check and a one-time fee.
- A **personal** account made after 13 November 2023 needs a closed test first: at least **12 testers, for 14 days in a row**. Start early.
- New apps must target at least Android 16 (API 36). Hisn Al-Basar targets 37.
- Upload the AAB: `app/build/outputs/bundle/storeRelease/`. Decide about the signing key before the first upload. If people should be able to
  move between the versions, the key must be the same everywhere.

## Listing

Same files as for Huawei: `fastlane/metadata/android/`. Limits: name 30, short description 80, full description 4000.
Google wants the use of the VPN to be described in the listing. It is. Category **Tools**. Icon 512 x 512 and
screenshots: see [SCREENSHOTS.md](../SCREENSHOTS.md).

## App content

| Question | Answer |
| --- | --- |
| Privacy policy | `https://kvrae.tech/hisn-al-basar-website/en/privacy/` |
| Ads | No |
| App access | All functions are available without special access |
| Target age | **18 and over.** The app is made for adults and parents, and younger groups bring extra rules |
| Appeals to children? | No |
| Content rating | As in [PRIVACY_ANSWERS.md](../huawei/PRIVACY_ANSWERS.md#content-rating-questionnaire) |
| News, health, finance, government app | No |

## Accessibility API declaration

Hisn Al-Basar is **not** an accessibility tool. Say so.

| Question | Answer |
| --- | --- |
| Why does the app use it? | **[PASTE]** the text from [ACCESSIBILITY.md](../ACCESSIBILITY.md#text-to-paste-wherever-a-store-asks-how-the-service-is-used) |
| Does it collect or share personal or sensitive data through it? | No. It is processed on the phone and never sent |
| Video | **[YOU]** Link to the demo video, unlisted. It must show the whole explanation, refusing, agreeing and the function |

Rules that matter for Hisn Al-Basar:

- The service must not keep users from turning off or uninstalling an app. The store build doesn't. The waiting time only delays the button **inside** Hisn Al-Basar.
- Apps must not "autonomously initiate, plan, and execute actions" with it. Hisn Al-Basar follows one fixed rule: after a detection it
  covers the screen and presses Back and Home. If asked:

```text max=500
The app follows one fixed rule that the user agreed to: when the on-device check finds an inappropriate image, it covers the screen and presses Back and Home. It doesn't plan, choose goals, tap buttons in other apps, fill in forms or carry out tasks. The model only scores images.
```

## VpnService declaration

```text max=1000
Hisn Al-Basar uses VpnService for one of its main functions, blocking inappropriate sites on the phone. The VPN is local: the app itself is the end point, there is no remote server, and no user traffic leaves the phone through a tunnel. It receives DNS lookups only. Blocked names get the answer that they don't exist, search engines get the address of their own safe search version, and all other lookups go to the DNS server of the phone's network. Page contents are never seen and names are not logged. During a 5-minute break that the user starts for a bank app, it takes in the traffic of other apps and drops it unread, so that they are offline while the screen isn't checked. No traffic is redirected for advertising or money. A separate page explains this and asks for consent before the system's VPN question.
```

**Risk:** Google allows VPN tunnels to a server only for certain kinds of app. Hisn Al-Basar has no server, so that part should not apply,
but a reviewer can ask. Google also wants data encrypted up to the tunnel's end. Here, that end is on the phone. Lookups that go
on from there are encrypted on Android 10 and later where the network allows it, as Android does itself.

## Foreground services

| Type in the manifest | Where to declare |
| --- | --- |
| `mediaProjection` | "Media or content projection". A video link is needed. **[YOU]** Record it on a phone with Android 7 to 10 |
| `systemExempted` | Android allows it for active VPN apps. Google's help page doesn't mention it in its declaration list. Fill it in if the console asks |

`mediaProjection`:

```text max=500
On Android 7 to 10 an accessibility service can't take screenshots. The user allows screen capture in the system's dialog, so that the app can check the screen on the phone for inappropriate images. A notification is shown while it runs. If it is interrupted, screen protection stops at once. Frames arrive only while the app in front may be checked; the newest stays in memory until the next check takes or replaces it. Nothing is saved or sent.
```

`systemExempted`:

```text max=500
Keeps the local VPN for site blocking active after the user turned it on. A notification is shown while it runs. If the system stopped or delayed it, inappropriate sites would open again without notice.
```

## Data safety

| Question | Answer |
| --- | --- |
| Does the app collect or share any of the required user data types? | **No** |
| Account creation | None |

Google counts data as collected when the app sends it off the phone. Screen images, words, app names, photos picked for the test
and settings never leave it, so they don't have to be declared.

**One point to decide [YOU]:** with site blocking on, Hisn Al-Basar passes allowed site names to the DNS server of the phone's own network, as the phone does without
Hisn Al-Basar. The developer never gets them. I would answer No and describe it in the privacy policy. The strictest
reading would be **Yes: Web browsing history, processed ephemerally, optional, for app functionality**. Google's page has no rule for this
exact case.

## Will Google accept it?

Possible, but strict: accessibility and VPN together get a close look. The waiting time is the part to explain best.
The strong lock of the GitHub version must never be in this build.

## Sources

[Accessibility API](https://support.google.com/googleplay/android-developer/answer/10964491) ·
[Permissions policy](https://support.google.com/googleplay/android-developer/answer/9888170) ·
[VpnService](https://support.google.com/googleplay/android-developer/answer/12564964) ·
[Foreground services](https://support.google.com/googleplay/android-developer/answer/13392821) ·
[Types on Android](https://developer.android.com/develop/background-work/services/fgs/service-types) ·
[Data safety](https://support.google.com/googleplay/android-developer/answer/10787469) ·
[Listing](https://support.google.com/googleplay/android-developer/answer/9859152) ·
[Pictures](https://support.google.com/googleplay/android-developer/answer/9866151) ·
[Closed test](https://support.google.com/googleplay/android-developer/answer/14151465) ·
[Target version](https://support.google.com/googleplay/android-developer/answer/11926878)
