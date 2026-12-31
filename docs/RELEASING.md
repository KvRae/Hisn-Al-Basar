# Releasing Hisn Al-Basar

A release starts when a new version is merged into `main`. GitHub makes the tag, such as `v1.0.1`, tests and builds the app, releases one version publicly at
<https://github.com/KvRae/hisn-al-basar-website/releases/latest>, and can put the other into Huawei AppGallery and Google Play as a draft.
Nothing is ever submitted to a store by itself.

| | For GitHub (`direct`) | For the stores (`store`) |
| --- | --- | --- |
| Strong lock (device admin) | Yes | Not in the app at all |
| Files | APK | APK for Huawei, AAB for Google Play |

**What is where.** People get the app from the repository of the website,
[KvRae/hisn-al-basar-website](https://github.com/KvRae/hisn-al-basar-website). This repository has been public since
27 December 2026, so its releases can be seen too; they are marked as internal files.

| In `KvRae/hisn-al-basar-website` | In this repository |
| --- | --- |
| The `direct` APK, `SHA256SUMS`, and the notes from `fastlane/CHANGELOG.md` | The source code |
| A tag with the same name, made by the workflow on the newest commit of that repository's `main`. It marks a state of the website, not of the app | The tag, on the released commit |
| "Source code" files, which GitHub adds to every release by itself. They hold the website, not the app | A release with the store APK and AAB, their `SHA256SUMS`, and the two mapping files, which make crash reports readable |

- [Everyday release](#everyday-release)
- [One-time setup](#one-time-setup)
- [When something fails](#when-something-fails)
- [Good to know](#good-to-know)

## Everyday release

**1. Raise the version.** On GitHub, open **Actions > Raise the version > Run workflow**. The box shows
`main` at first: **change it to `develop`**, or the run stops with an error. Choose `patch`, `minor` or `major`, and
write what is new in Arabic and English, at most 500 characters each. Use gentle words, since a child may read them,
and name neither other brands nor the strong lock, since the stores get the same text. The run
pushes a branch and shows a link to open its pull request into `develop`. GitHub lists the workflows under **Actions** only
once they are on `main`.

With Ruby on your computer, you can do the same there, on a new branch from `develop`:

```sh
bundle exec fastlane bump type:patch ar:"تحسين؛ إصلاح" en:"An improvement; a fix"
```

This changes and commits four files, and doesn't push:

- `version.properties`
- `fastlane/CHANGELOG.md`, for the public release
- `fastlane/metadata/android/ar/changelogs/<code>.txt` and `fastlane/metadata/android/en-US/changelogs/<code>.txt`, for
  the stores. `<code>` is the new `VERSION_CODE`

To correct the notes later, change them in all three places. Version 1.0.0 is already set, so skip this step for the
very first release.

**2. Try it.** Merge the pull request into `develop`. Then run **Actions > Release > Run workflow** on `develop` with the mode
`dry-run`. It tests, builds and checks everything and publishes nothing. The files are at the bottom of the run's page.
Wait until it is green. The run shows a warning if the signing secrets are missing, and a notice if `HISN_WEBSITE_TOKEN`
is. It can't tell whether that token still works.

**3. Open a pull request from `develop` into `main`.** This runs the CI, and also builds and checks the release files.

**4. Merge it, with a merge commit as for all others. This publishes the app**, and a public release can't be taken back
from people who already have it. The workflow **Release a new version** sees that `VERSION_NAME` has no tag yet, makes
the tag and starts the release. If the version was released before, it does nothing, so other changes can go to `main`
at any time.

When the run of **Release** is green, open <https://github.com/KvRae/hisn-al-basar-website/releases/latest> and see
whether the APK is there. Pushing a tag by hand still works too. It must be the same as `VERSION_NAME`, with a `v` in
front, and must be on `main`. Otherwise the release stops.

**5. Send it to Huawei.** The release waits at "Huawei AppGallery draft". Choose **Review deployments** and approve.

To send it again later, run **Actions > Release > Run workflow**, choose the tag instead of a branch, and the mode `huawei`.
It asks for the same approval, tests and builds again, and doesn't touch the releases.

**6. Submit it.** In AppGallery Connect, open the draft and check the package and the store page. Texts,
what is new, icon, screenshots and the privacy policy come from this repository and replace what was in the draft, so
change them here and not there. What is new is in
`fastlane/metadata/android/ar/changelogs/<code>.txt` and `fastlane/metadata/android/en-US/changelogs/<code>.txt`, where
`<code>` is the `VERSION_CODE` in `version.properties`. Then submit it for review.

**7. Send it to Google Play**, once [step 7 of the setup](#7-prepare-google-play) is done. It works like Huawei: run the
workflow on the tag with the mode `google-play`, or approve "Google Play draft". The AAB and both notes arrive as a draft
under **Internal testing** in the Play Console. Try it there, then promote it to the next track by hand.

## One-time setup

**The short way:** run this in your own terminal, in the project folder. It makes the signing key, asks for each value without
showing it, checks it, and puts it in the right place. Enter skips what you don't have yet, and it can be run again.

```sh
tools/release_setup.sh            # asks for what is missing
tools/release_setup.sh --status   # shows what is set
```

The steps below say where the values come from, and how to do it by hand.

### 1. Make the signing key

Android only installs an update that has the same key as the app before it. **If you lose this key or its password,
you can't update Hisn Al-Basar for anybody who has it.** Make it once:

```sh
keytool -genkeypair -keystore ~/hisn-release.jks -storetype PKCS12 -alias hisn \
  -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Hisn Al-Basar"
```

It asks for a new password. Take a long one from a password manager. The key has the same password as its file.

Then back it up: the file and the password, in at least two places that aren't this computer, for example a USB
stick in a drawer and the password manager. GitHub's copy is no backup, since it can't be read back. Never put the
file into the repository.

### 2. Give the key to GitHub

Run this in the project folder. The last three commands ask for the value, so it doesn't stay in the shell's history.

```sh
base64 -w0 ~/hisn-release.jks | gh secret set HISN_KEYSTORE_BASE64
gh secret set HISN_KEYSTORE_PASSWORD
gh secret set HISN_KEY_ALIAS          # hisn
gh secret set HISN_KEY_PASSWORD       # the same password again
```

### 3. Let the workflow release in the website's repository

The workflow needs a token that may write to `KvRae/hisn-al-basar-website` and to nothing else.

1. The repository `KvRae/hisn-al-basar-website` must exist, be public, and have a branch `main`.
2. On GitHub, click your picture and open **Settings > Developer settings > Personal access tokens > Fine-grained tokens**, and
   choose **Generate new token**.
3. **Token name:** `Hisn Al-Basar releases`. **Resource owner:** `KvRae`. **Expiration:** choose a date within a year, and put it into your calendar.
4. **Repository access:** **Only select repositories**, and select only `KvRae/hisn-al-basar-website`.
5. **Permissions**, for repositories: add **Contents** and set it to **Read and write**. GitHub adds **Metadata: Read-only** by itself.
   Add nothing else.
6. Choose **Generate token** and copy it. GitHub shows it only once.
7. In the folder of this project, run the following and paste the token when asked. Don't save it anywhere else.

   ```sh
   gh secret set HISN_WEBSITE_TOKEN --repo KvRae/Hisn-Al-Basar
   ```

Only the step that publishes gets the token. An earlier step looks just whether it is set, so that a tag without it fails
at once. **Contents: write** also allows changing the files of the website, so treat the token like a password. If it may
have leaked, delete it on the same page and make a new one. When it expires, do the same and set the secret again.

### 4. Prepare the app at Huawei

1. Create and verify a developer account, and create the app in AppGallery Connect with the package name
   `com.kvrae.hisn`.
2. Choose the countries for the release. Huawei accepts no package from the API before that.
3. Choose the category and the other answers in [CHECKLIST.md](../store/huawei/CHECKLIST.md). The upload fills in the texts, the
   pictures and the English privacy policy. The policy is at <https://kvrae.tech/hisn-al-basar-website/privacy/> (Arabic) and
   <https://kvrae.tech/hisn-al-basar-website/en/privacy/> (English).

The upload tells Huawei that the package isn't meant for mainland China. That needs its own permits; to change it,
pass `mainland_china: true` in `fastlane/upload_huawei.rb`.

### 5. Make the API client

Sign in to AppGallery Connect as the account holder. Open **Users and permissions > API key > Connect API**, the tab
**API client**, and choose **Create**. Leave the project at **N/A**, or every upload fails with 403. Give it only the role
**Operations**: by Huawei's documentation it can upload a package and change the store page but not submit it, so a stolen secret can't publish anything.

Huawei recommends a Service Account there and says that these will replace API clients. In December 2026 its
documentation named them for only one of the calls that Hisn Al-Basar needs, so the upload uses an API client. If Huawei
ends those, the login in `fastlane/lib/app_gallery.rb` has to change.

### 6. Give it to GitHub

| Name | Kind | Value |
| --- | --- | --- |
| `HUAWEI_CLIENT_ID` | Secret | Client ID |
| `HUAWEI_CLIENT_SECRET` | Secret | Key of the client |
| `HUAWEI_APP_ID` | Variable, optional | Only if Hisn Al-Basar's app ID can't be found by its package name |

The two secrets belong to the environment `huawei-appgallery`, not to the repository:

```sh
gh secret set HUAWEI_CLIENT_ID --env huawei-appgallery
gh secret set HUAWEI_CLIENT_SECRET --env huawei-appgallery
gh variable set HUAWEI_APP_ID --env huawei-appgallery      # only if needed
```

The environments `huawei-appgallery` and `google-play` exist since 31 December 2026. In both, KvRae has to approve every upload,
"Prevent self-review" is off, and only tags named `v*.*.*` may use them. See them under **Settings > Environments**.

Without a required reviewer, a tag uploads nothing to Huawei and says so. If the secrets are missing, the upload is skipped with a notice.

### 7. Prepare Google Play

Do this when you want to publish there; until then, the upload is skipped with a notice.

1. Create and verify a developer account in the Play Console, and create the app. A personal account made after
   13 November 2023 needs a closed test with 12 people for 14 days before it may publish to everybody.
2. **Upload the first AAB by hand**, under **Internal testing**. Google's interface accepts an app only after that. The file is
   in the release of this repository, or at the bottom of a run's page. This also sets the package name `com.kvrae.hisn` for good.
3. **Decide about the key at that moment.** Google signs what people install. If it makes a key of its own, phones can't switch
   between the version from Google Play and the others without uninstalling. To avoid that, give Google the key from step 1
   of this setup when it asks about app signing.
4. Fill in the forms with the texts in `store/google-play/DECLARATIONS.md`. The use of the accessibility service needs Google's approval.
5. In the Google Cloud console, create a project, turn on the **Google Play Android Developer API**, create a service account
   without any role, and make a key for it in the format JSON.
6. In the Play Console, open **Users and permissions**, invite the address of the service account, and give it, only for Hisn Al-Basar, the
   right to release to testing tracks. It doesn't need the right to release to production.
7. Give the key to GitHub and then delete the file from your computer:

   ```sh
   gh secret set GOOGLE_PLAY_KEY_JSON --env google-play < key.json
   ```

## When something fails

| Message | What to do |
| --- | --- |
| The tag is ..., but version.properties says ... | Delete the tag (`git push origin :v1.0.1` and `git tag -d v1.0.1`) and tag the right commit |
| ... still says TODO, or is missing or empty | Write the notes in the file it names, bring them to `main`, and tag again |
| PROBLEM: ... | The store texts don't fit the app or a store's rules. Correct the file it names |
| Choose the branch develop under Run workflow | Start **Raise the version** again and change `main` to `develop` in the box |
| HISN_WEBSITE_TOKEN is missing | Do step 3 of the setup, then choose **Re-run all jobs** |
| "Public release" answers 401, 403 or 404 | The token has expired, or lacks **Contents: Read and write** for `KvRae/hisn-al-basar-website`. Make a new one as in step 3 of the setup, then **Re-run failed jobs** |
| a release with the same tag name already exists | That version is out, or an earlier run left something. If people can't have it yet, delete it with `gh release delete v1.0.1 --repo ...`, for `KvRae/Hisn-Al-Basar` or `KvRae/hisn-al-basar-website`, and choose **Re-run failed jobs**. Otherwise raise the version |
| The signing secrets are missing | Do step 2 of the setup |
| It holds Google libraries, or the strong lock | Something got into the wrong version. Don't work around it; find the change |
| Huawei refused the API client | Check both secrets |
| ... answered 403 | The client has a project, or the wrong role |
| Google Play: "Package not found" | The first AAB wasn't uploaded by hand yet, or the service account wasn't invited |
| Huawei refused upload-url or app-file-info | Check the client's role and that the countries are chosen |

If only one job failed, **Re-run failed jobs** is enough. A release that people may already have can't be taken back:
raise the version and release again.

## Good to know

**Building on your computer.** Install Ruby (the version is in `.ruby-version`), then run `bundle install`. Set
`HISN_KEYSTORE_FILE`, `HISN_KEYSTORE_PASSWORD`, `HISN_KEY_ALIAS` and `HISN_KEY_PASSWORD` in the shell.

| Command | What it does |
| --- | --- |
| `bundle exec fastlane build_direct` | Builds and checks the APK for GitHub |
| `bundle exec fastlane build_store` | Builds and checks the APK and AAB for the stores |
| `bundle exec fastlane huawei` | Uploads the built store APK and the store page as a draft. Needs the two Huawei values in the shell |
| `bundle exec fastlane google_play` | Uploads the built AAB as a draft for internal testing. Needs `SUPPLY_JSON_KEY_DATA` in the shell |
| `bundle exec fastlane huawei submit:true` | Also submits it for review. Needs a client with the role App administrator |

**Both versions have one package name and one key.** A phone can hold only one of them, and either can replace the other.
AppGallery may therefore offer its version as an update to somebody who installed the one from GitHub. Whoever accepts
it loses the strong lock, because the store version doesn't have it. The notes of every public release say so, from
`fastlane/release_footer.md`.

**Neither version updates itself**, because the app has no internet permission. In the `direct` version, a button under About opens
the page of the newest release in the browser (`DOWNLOAD_ADDRESS`). `fastlane/check_build.sh` stops every build that has the
internet permission. So:

- Nobody with the `direct` version hears of a release by themselves. Say it where they read, such as the website.
- The APK must be called `Hisn-Al-Basar.apk`: the button on the website leads to that name in the newest release.
- A build with another key, such as the debug key, can't be updated by a release. Uninstall it first.

**Why an APK for Huawei?** For an AAB, Huawei signs the app itself, so it would need the key, and its limit is 150 MB.

**Why no plugin for Huawei?** `fastlane-plugin-huawei_appgallery_connect` 1.1.3 is maintained, but its code

- ends without an error when Huawei refuses the login, so a failed upload looks like a good one,
- submits for review unless told not to,
- doesn't send `chineseMainlandFlag`, which Huawei requires from accounts registered outside mainland China,
- would run with fastlane's hundred other packages beside the secret.

`fastlane/lib/app_gallery.rb` does the few calls that are needed with Ruby alone. It is tested against a stand-in, not
against Huawei.

**Updating the tools.** Actions are pinned to a commit in `.github/workflows/`, with the version beside it, and Ruby's
packages in `Gemfile.lock`. fastlane's usage statistics are turned off.

**Testing the release scripts:** `for test in fastlane/test/*_test.rb; do ruby "$test"; done`
