# Notes for the reviewer

Paste the full text into "For reviewer". Huawei's guide gives no limit for phone apps. If the field is too
small, use the short one, which fits the 300 characters allowed for watches, and attach the demo video.

These steps were written from the code and have **not** been tried on a Huawei phone. Do them once yourself on the
exact build you upload.

## Short

```text max=300
No sign-in needed. Opens in Arabic: tap "English" after the animation. Safe test: Activity > Test a photo, with any ordinary photo. Site blocking: turn it on, then open one.one.one.one; it must not load. Please do not search for inappropriate content. Turn off or uninstall it in system settings.
```

## Full

```text max=4000
WHAT THE APP IS
Hisn Al-Basar helps adults and families avoid inappropriate (adult) images. It checks the screen on the phone itself, covers such images and leaves the app that shows them. It contains no such images. No account, no server, no ads, no purchases. No test account is needed.

PLEASE DO NOT LOOK FOR ADULT CONTENT TO TEST IT. These steps are safe.

1. START
- The app opens in Arabic with a short animation and a verse. The button at the bottom skips it.
- Tap "English" at the top of the welcome page, then "See how it works".
- The next page explains what the Accessibility Service is used for. Nothing is checked before you agree. "Privacy policy" is linked on this page, next to the question, and later at the bottom of the "Permissions" tab. Tap "I agree".
- Choose a level and tap "Next". On Android 14 or later there is one more page, about blurring people.
- On the waiting time page, tap "Continue without a waiting time", so that turning protection off is quick later.

2. TURN ON PROTECTION
- "Let Hisn Al-Basar check the screen": tap "Open settings", find Hisn Al-Basar in the system's accessibility settings and turn it on. The app comes back by itself.
- On Android 10 and older, also allow screen capture in the system's dialog.
- The other steps are optional and can be left with "Later".
- Home now says "You're protected".

3. SAFE TEST OF THE IMAGE CHECK
- Open the "Activity" tab and tap "Test a photo".
- Choose an ordinary photo, such as a landscape, food or a pet.
- The app says what it would do ("Hisn Al-Basar would leave this picture visible.") and shows two scores. It uses the same check as for the screen.
- Then use other apps normally for a minute and come back. "Activity" lists the apps that were checked, without any picture.
- What happens after a real detection is shown in the demo video.

4. SAFE TEST OF SITE BLOCKING
- First open https://one.one.one.one in a browser. It is a harmless page of a DNS service, and it loads.
- In Hisn Al-Basar, open Home > "Inappropriate sites", tap "I agree, block these sites" and accept the system's VPN question. Tap once to pass the prayer page. The page then says "Site blocking is working."
- Close the browser completely, open it again and load the same address in a new tab. It no longer opens, because DNS services that would go around the filter are on the block list too. Ordinary sites still open.
- If it still opens, set Private DNS in the system settings to off or automatic, and turn off any DNS option in the browser.
- The VPN is local. It has no server, does not change the region and does not open blocked services.

5. TURN OFF AND UNINSTALL
- At any time: system settings > Accessibility > Hisn Al-Basar > off. The app can also be uninstalled there as usual. The app never prevents this.
- If only the system switch is turned off, a notification reminds the user every 5 minutes that protection has stopped. It ends when protection is also turned off in the app, or when its notifications are switched off.
- In the app: tap "Turn protection off" on Home. A calm page opens ("Take a deep breath"). Tap "Turn protection off" there again, below the large button. Five short prayers follow, as a pause for users who asked for help with self-control. Tap "Next" through them, then "Turn protection off" on the last page. Protection ends at once.
- While protection is on, the app's own settings are locked, except the strictness level. This affects only this app. Turn protection off to change them.

KNOWN LIMITS
- Detection is not perfect in either direction. The app and its description say so.
- Blurring people needs Android 14 or later. On older versions the app says so and everything else works.
- Pages that other apps protect from screenshots can't be checked.
```

## What was left out on purpose

- There is **no harmless picture that always makes Hisn Al-Basar close an app**. Beachwear sometimes does and sometimes doesn't,
  so the notes don't promise it. That is why the demo video matters.
- In the video, the detection is **simulated** in a test build. Say so in the video; never show it as a real one.
