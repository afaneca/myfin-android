# Development guide

## Build and test

Run Gradle from `android/`. On Windows, use `gradlew.bat` with the same arguments. Gradle needs a JDK; the one bundled with Android Studio works.

| Command | What it does |
| --- | --- |
| `./gradlew :app:testDevDebugUnitTest` | All local tests, including the Robolectric UI tests |
| `./gradlew :app:testDevDebugUnitTest -PciTestSuite=unit` | Only the non-UI tests (CI check `Unit tests`) |
| `./gradlew :app:testDevDebugUnitTest -PciTestSuite=ui` | Only the `*UiTest` classes (CI check `UI tests`) |
| `./gradlew :app:assembleDevDebug` | Debug build of the dev flavor |
| `./gradlew :app:lintDevDebug` | Android lint |

Keep the existing `dev` and `prod` flavor conventions. The dev flavor allows plain HTTP, which local servers need.

## API contract

The app talks to [myfin-api](https://github.com/afaneca/myfin-api).

- With the API running locally, `http://localhost:3001/docs.json` is the live contract. `docs/openapi-spec.json` is the offline fallback.
- Run `python3 scripts/openapi_contract.py check` before API integration work. Run `python3 scripts/openapi_contract.py sync` only when you mean to refresh the committed snapshot.
- The contract scripts use no credentials or authenticated headers, and print only safe metadata such as the version, path count and operation count.
- Keep API integration manual and layered: Retrofit service and data source → repository → gateway → use case → ViewModel contract. Don't generate Kotlin models.

## Trying the app against an API

Start `npm run dev:sandbox` in myfin-api. It runs the API on port 3011 with a throwaway database and the demo account `demo` / `demo1234`. On an emulator, use `http://10.0.2.2:3011` as the server address in the dev flavor. Don't create test data on an API that uses a real database.

## Branches, commits and pull requests

The repository uses GitHub flow: `main` is the only long-lived branch.

- Branch from `origin/main` without upstream tracking: `git fetch && git switch --no-track -c <issue id>-slug origin/main`, or `feature/…`, `fix/…`, `chore/…` without an issue.
- Commit messages: `[#123] <type>: what changed`, with an optional issue prefix and the type `feature`, `fix`, `chore` or `doc`. For example `[#111] fix: use the build.gradle version for releases`.
- Open pull requests against `main`. The `Unit tests` and `UI tests` checks must pass before merging.
- Merging releases nothing. Releases run manually from `main`, as described in [`ANDROID_RELEASES.md`](ANDROID_RELEASES.md).
