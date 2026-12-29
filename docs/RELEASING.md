# Releasing Hisn

A release starts with a tag such as `v1.0.1`. GitHub then tests and builds the app, puts one version in a
GitHub release, and can put the other into AppGallery as a draft. Nothing is ever submitted to Huawei by itself.

| | For GitHub (`direct`) | For the stores (`store`) |
| --- | --- | --- |
| Strong lock (device admin) | Yes | Not in the app at all |
| Files | APK | APK for Huawei, AAB for Google Play later |

- [Everyday release](#everyday-release)
- [One-time setup](#one-time-setup)
- [When something fails](#when-something-fails)
- [Good to know](#good-to-know)

## Everyday release

**1. Raise the version.** On GitHub, open **Actions > Raise the version > Run workflow** on `develop`. Choose
`patch`, `minor` or `major`, and write what is new in Arabic and English. Use gentle words: a child may read
them. The run pushes a branch and shows a link to open its pull request into `develop`.

With Ruby on your computer, you can do the same there, on a new branch from `develop`:

```sh
bundle exec fastlane bump type:patch ar:"تحسين؛ إصلاح" en:"An improvement; a fix"
```

This changes `version.properties` and `fastlane/CHANGELOG.md` and commits them. It doesn't push. Version 1.0.0
is already set, so skip this step for the very first release.

**2. Bring it to `main`.** Merge the pull request into `develop`, then open one from `develop` into `main` and
merge that. Use a merge commit, as for all others.

**3. Try it, if you like.** Run **Actions > Release > Run workflow** with the mode `dry-run`. It tests, builds
and checks everything and publishes nothing. The files are at the bottom of the run's page.

**4. Tag it.**

```sh
git switch main && git pull
git tag -a v1.0.1 -m "Hisn 1.0.1"
git push origin v1.0.1
```

The tag must be the same as `VERSION_NAME`, with a `v` in front, and must be on `main`. Otherwise the release stops.

**5. Send it to Huawei.** How depends on the repository:

- **Private repository on GitHub's free plan (as now):** GitHub offers no approval button there. Run
  **Actions > Release > Run workflow**, choose the tag instead of a branch, and the mode `huawei`. Starting it is
  your approval. It tests and builds again, and doesn't touch the GitHub release.
- **Public repository, with a reviewer set up as below:** the tag's run waits at "Huawei AppGallery draft". Choose
  **Review deployments** and approve.

**6. Submit it.** In AppGallery Connect, open the draft, check the package, write what is new, and submit it for review.

## One-time setup

### 1. Make the signing key

Android only installs an update that has the same key as the app before it. **If you lose this key or its password,
you can't update Hisn for anybody who has it.** Make it once:

```sh
keytool -genkeypair -keystore ~/hisn-release.jks -storetype PKCS12 -alias hisn \
  -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Hisn"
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

### 3. Prepare the app at Huawei

1. Create and verify a developer account, and create the app in AppGallery Connect with the package name
   `com.kvrae.hisn`.
2. Choose the countries for the release. Huawei accepts no package from the API before that.
3. Fill in the store page. The privacy policy is at <https://kvrae.github.io/hisn-website/privacy/> (Arabic) and
   <https://kvrae.github.io/hisn-website/en/privacy/> (English).

The upload tells Huawei that the package isn't meant for mainland China. That needs its own permits; to change it,
pass `mainland_china: true` in `fastlane/upload_huawei.rb`.

### 4. Make the API client

Sign in to AppGallery Connect as the account holder. Open **Users and permissions > API key > Connect API**, the tab
**API client**, and choose **Create**. Leave the project at **N/A**, or every upload fails with 403. Give it only the role
**Operations**: by Huawei's documentation it can upload a package but not submit it, so a stolen secret can't publish anything.

Huawei recommends a Service Account there and says that these will replace API clients. In December 2026 its
documentation named them for only one of the calls that Hisn needs, so the upload uses an API client. If Huawei
ends those, the login in `fastlane/lib/app_gallery.rb` has to change.

### 5. Give it to GitHub

| Name | Kind | Value |
| --- | --- | --- |
| `HUAWEI_CLIENT_ID` | Secret | Client ID |
| `HUAWEI_CLIENT_SECRET` | Secret | Key of the client |
| `HUAWEI_APP_ID` | Variable, optional | Only if Hisn's app ID can't be found by its package name |

**Private repository on the free plan:** set them for the repository, with `gh secret set HUAWEI_CLIENT_ID` and
`gh secret set HUAWEI_CLIENT_SECRET`.

**Public repository:** open **Settings > Environments**, create `huawei-appgallery`, then

1. turn on **Required reviewers** and add yourself. Leave "Prevent self-review" off, or you can't approve your own release.
2. under **Deployment branches and tags**, allow only tags named `v*.*.*`.
3. add the two secrets to the environment instead of the repository.

Without a required reviewer, a tag uploads nothing to Huawei and says so. If the secrets are missing, the upload is skipped with a notice.

## When something fails

| Message | What to do |
| --- | --- |
| The tag is ..., but version.properties says ... | Delete the tag (`git push origin :v1.0.1` and `git tag -d v1.0.1`) and tag the right commit |
| The changelog entry still says TODO | Write the notes in `fastlane/CHANGELOG.md`, bring them to `main`, and tag again |
| The signing secrets are missing | Do step 2 of the setup |
| It holds Google libraries, or the strong lock | Something got into the wrong version. Don't work around it; find the change |
| Huawei refused the API client | Check both secrets |
| ... answered 403 | The client has a project, or the wrong role |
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
| `bundle exec fastlane huawei` | Uploads the built store APK as a draft. Needs the two Huawei values in the shell |
| `bundle exec fastlane huawei submit:true` | Also submits it for review. Needs a client with the role App administrator |

**A private repository has private releases.** Only people with access to it can download the APK. To offer it
on the website, the release has to be somewhere public.

**Both versions have one name and one key.** A phone can hold only one of them, and either can replace the other.
AppGallery may therefore offer its version as an update to somebody who has the one from GitHub, and that one has no strong lock.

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
