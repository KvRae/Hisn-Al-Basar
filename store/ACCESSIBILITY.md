# Accessibility Service: what users are told, and the demo video

## What the app already does

All of this is in the code (`ui/disclosure/Disclosure.kt`, `res/values*/strings.xml`):

- A full page explains the use **before** the system's switch: **“To protect you, Hisn Al-Basar has to look at your screen”**.
- It says what is seen, what is read, what is not read, what Hisn Al-Basar does with the screen, and that nothing is saved or sent.
- The privacy policy is linked on the same page, and later at the bottom of “Permissions”.
- The user has to tap **“I agree”**. **“No thanks”** leads back to the welcome page, and nothing is checked.
- The system's own description of the service says the same in short.
- The service is not marked as a tool for people with disabilities (`isAccessibilityTool` is not set). That is right:
  Google allows it only for apps made for them.

Google wants this page to stand alone, not inside a privacy policy. It does.

## Text to paste wherever a store asks how the service is used

```text max=1000
Hisn Al-Basar is not a tool for people with disabilities. It uses the Accessibility Service for its main function: keeping inappropriate images off the user's screen, at the user's own wish. The service is used to see which app is open; to take screenshots on Android 11 and later, which are checked on the phone (Android 7 to 10 use screen capture instead, with its own system dialog); to read visible words, in order to spot warning labels and the names of inappropriate sites; to cover the screen or blur parts of it; and to press Back and Home after a detection. No other single interface lets an app do all of this. Images and words are kept in memory only, and never saved, logged or sent. Passwords and the field being typed in are not read. A separate page explains this and asks for consent before the system's switch opens. The service can be turned off in system settings at any time, and the app never prevents that or its own removal.
```

## Demo video

One recording can serve both stores: it follows what Google asks of apps like Hisn Al-Basar (opening the app, the whole
explanation, refusing, agreeing, and the main function), and Huawei takes it as an optional proof.

**Format:** MP4, portrait. For a video shown on the AppGallery page: 720 x 1280, 15 seconds to 2 minutes. For the
reviewer's permission video, the guide only gives a limit of 500 MB. Google wants a link, such as an unlisted YouTube video.

**The finished videos** are in `huawei/video/`, all without a sound track: `review-en.mp4` for the reviewers (a real recording
of the store version's test build in an emulator with Android 15, inside a frame with captions; two seconds are cut out
where a stray tap opened another app), and `store-ar.mp4` and `store-en.mp4` for the AppGallery page (made from
screenshots). The review recording leaves out scene 9 and shows that an ordinary app stays open instead. `make_videos.py`
makes them, and the guide on the website; the words are in `video_scenes.py`.

**Before recording**

- Use the test build from the same commit as the store build. The simulated detection is only in the debug build.
- Use a phone or profile without private things. Turn on Do Not Disturb.
- Show English, with Arabic subtitles if you like. No music with rights.
- Open only harmless things: a weather app or a photo of a landscape. Show no other company's app or logo if you can avoid it.
- The first verse is part of the app. Let it be shown whole, or start after it. Don't cut into it.

| # | Time | On the screen | Caption |
| --- | --- | --- | --- |
| 1 | 0:00 | Tap the app's icon, then the opening page | Hisn Al-Basar helps you keep inappropriate images off your phone. |
| 2 | 0:06 | Welcome page, tap **“See how it works”** | Before it asks for anything, Hisn Al-Basar explains what it does. |
| 3 | 0:10 | Scroll slowly through the whole explanation, down to the end | It uses Android's Accessibility Service to check the screen. Everything stays on this phone. |
| 4 | 0:30 | Tap **“No thanks”**: the welcome page comes back | If you say no, nothing is checked. |
| 5 | 0:36 | Open again, go to the same page, tap **“I agree”** | Hisn Al-Basar starts only after you agree. |
| 6 | 0:44 | The page about the one switch that is needed | One switch is enough to begin. |
| 7 | 0:52 | **“Open settings”**, turn Hisn Al-Basar on, accept the system's warning | You turn the service on yourself, in the system settings. |
| 8 | 1:04 | Home shows **“You’re protected”** | Protection is on. |
| 9 | 1:08 | **“Activity”** > **“Test a photo”**, choose a landscape | An ordinary photo stays visible. |
| 10 | 1:18 | Open a harmless app, trigger the simulated detection, the cover appears, the home screen follows | **Simulated detection in a test build.** Hisn Al-Basar covers the screen and leaves the app. |
| 11 | 1:32 | System settings > Accessibility > Hisn Al-Basar > off | You can turn it off at any time. |
| 12 | 1:42 | Uninstall question of the system, then cancel | Or uninstall it, like any other app. |

For scene 10, with the phone connected to a computer (debug build only):

```sh
adb shell am broadcast -n com.kvrae.hisn/.SimulateDetectionReceiver
```

Add 15 seconds for a site: add example.com under **“Inappropriate sites”**, open it in a browser and show how the page is closed.
