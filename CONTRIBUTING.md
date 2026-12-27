# Contributing

Faraj is an early prototype, so open an issue before starting a large change.

No licence has been chosen for the project yet. Until there is one, ask before
reusing the code or sending a substantial contribution.

## Making a change

1. Create a branch from `main`.
2. Keep the change small, and add unit tests for logic that doesn't need a phone.
3. Run the checks that CI runs:

   ```sh
   ./gradlew :app:assembleDebug :sites:assembleDebug
   ./gradlew :app:testDebugUnitTest :sites:testDebugUnitTest
   ./gradlew :app:lintDebug :sites:lintDebug
   ```

4. Open a pull request. Say what you tested on a real phone and what you didn't.

## Ground rules

- Screen images stay in memory on the phone. Never save, log or send them.
- Don't log the host names that site blocking looks up.
- Never put explicit images in the repository, issues or pull requests.
- Never commit signing keys, `local.properties` or personal data.
- List new third-party code, models or data in `THIRD_PARTY_NOTICES.md`.
