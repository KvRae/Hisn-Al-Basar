# Contributing

Hisn Al-Basar is an early prototype, so open an issue before starting a large change.

No licence has been chosen for the project yet. Until there is one, ask before
reusing the code or sending a substantial contribution.

## Making a change

1. Create a branch from `develop`, and open the pull request into `develop`. `main` is only for
   deployment: it changes when `develop` is ready to release.
2. Keep the change small, and add unit tests for logic that doesn't need a phone.
3. Run the checks that CI runs:

   ```sh
   ./gradlew :app:assembleStoreDebug :app:assembleDirectDebug :sites:assembleDebug
   ./gradlew :domain:test :app:testStoreDebugUnitTest :app:testDirectDebugUnitTest :sites:testDebugUnitTest
   ./gradlew :app:lintStoreDebug :app:lintDirectDebug :sites:lintDebug
   ```

   For a pull request into `main`, CI also builds and checks both unsigned release APKs.

4. Open a pull request. Say what you tested on a real phone and what you didn't.

## Commits and pull requests

- Make small commits with one idea each, so a reviewer can follow the change step by step.
- Every commit must build. Put refactoring and new behaviour in separate commits.
- Write the subject as an instruction ("Add blur overlay") and explain *why* in the body if needed.
- Don't credit AI tools: no `Co-Authored-By` trailer or "Generated with" line in commits or pull requests.

## Code structure

- Keep the layers apart. Rules and models don't use Android classes; services, storage, models and
  screens depend on them, never the other way round.
- One responsibility per file. Split a file when it passes about 200 lines or mixes concerns.
- Prefer clear names and short functions. Comments explain why, not what.

## Ground rules

- Screen images stay in memory on the phone. Never save, log or send them.
- Don't log the addresses that are read from the screen.
- Hisn has no internet permission. Don't add it, and don't add libraries that need it.
- Never put explicit images in the repository, issues or pull requests.
- Never commit signing keys, `local.properties` or personal data.
- List new third-party code, models or data in `THIRD_PARTY_NOTICES.md`.
