# MyFin Android

Guidance for anyone working on this repository, including AI coding agents. This repository is public. Treat every tracked file, generated artifact, command, and example as public code.

## Public-repository safety

- Never commit passwords, tokens, API keys, signing credentials, private certificates, session data, `.env` contents, local properties, or authenticated request headers with values.
- Never commit IDE chat history, Copilot/Codex runtime state, telemetry state, machine-specific metadata, absolute paths, usernames, or private environment values.
- Use repository-relative paths in documentation and examples. Do not copy local home-directory paths into tracked files.
- Do not print secret values while investigating. Report only the filename and a redacted category, then stop and ask before rotating credentials or rewriting history.
- Before adding a generated or IDE-owned file, verify that it is deterministic, portable, and intentionally useful to every contributor.

## Git workflow

The repo uses GitHub flow: `main` is the only long-lived branch.

- Create branches from `origin/main` without upstream tracking, e.g. `git fetch && git switch --no-track -c feature/short-slug origin/main`. Name them `<issue id>-slug` when there is an issue, otherwise `feature/...`, `fix/...` or `chore/...`.
- Open pull requests against `main`. The `Unit tests` and `UI tests` checks must pass before merging.
- Merging does not release anything. Releases run manually from `main`; see docs/ANDROID_RELEASES.md.
- Commit messages: `[#123] <type>: what changed`, where the issue prefix is optional and the type is `feature`, `fix`, `chore` or `doc`. For example `[#111] fix: use the build.gradle version for releases`. Describe the change only, with no tool signatures or trailers.

## Repository layout

- The Android project is under `android/`.
- The app is a single `:app` module using Kotlin, Jetpack Compose, Hilt, Retrofit/Moshi, DataStore, and Jetpack Navigation 3.
- `ui/` contains feature presentation code; `domain/` contains use cases, gateways, domain models, and `Result`; `data/` contains DTOs, mappers, data sources, and repository implementations; `di/` contains Hilt wiring.
- docs/UI_UX_GUIDELINES.md is the living reference for durable UI/UX decisions and reusable Compose components.

## Architecture contract

Follow the established hybrid MVVM/MVI pattern. Do not substitute a generic Android architecture.

- Each feature normally uses `Contract` + `ViewModel` + `Screen` + `Content`.
- `Contract` defines the feature `MainState`, `Event`, and `Effect`, plus the ViewModel interface exposing `StateFlow<MainState>`, `SharedFlow<Effect>`, and `triggerEvent`.
- `MainState` is the persistent UI state. Expose it as an immutable `StateFlow`; do not model one-shot navigation, snackbars, dialogs, or transient errors as state flags.
- `Event` is the input boundary for user interactions and screen initialization. Route events through `triggerEvent`.
- `Effect` is the one-shot output boundary for navigation, error presentation, and other transient UI work. Use the existing `EffectMutableSharedFlow` pattern and expose only `SharedFlow`.
- `ViewModel` owns presentation state transitions and calls domain use cases. It must not contain composable UI code or navigation implementation details.
- `Screen` owns `hiltViewModel()`, lifecycle-aware state/effect collection, and navigation callbacks supplied by the app shell.
- `Content` remains primarily presentational: it receives state and callbacks, renders UI, and does not call repositories, use cases, or navigation directly.
- New feature behavior should normally flow through `domain/usecase/*UseCase.kt`, `domain/repository/*Gateway.kt`, `data/repository/`, and the existing data-source abstractions.
- DTO-to-domain mapping belongs with the DTOs in `data/model/`. Do not expose API DTOs to UI contracts.
- `MainActivity.kt` and `ui/common/nav/` own the custom Navigation 3 route and entry wiring. Do not introduce a standard `NavHost` or a second navigation system. Use the existing bottom-sheet scene pattern for sheet destinations.
- Reuse the centralized loading, authentication, persistence, networking, and error mechanisms before adding another path.

## Workflow

Size the work to the task. For a small fix (a few lines, one screen, no new API call), read the code you touch, make the change, run the focused tests and say what you checked.

For a new feature or a change across layers:

1. Check `git status --short --branch` and leave uncommitted changes you didn't make alone.
2. Read at least one similar existing feature end to end (Contract, ViewModel, Screen, Content, use case, gateway, repository) and follow its pattern.
3. Check the API operation in the OpenAPI contract before changing DTOs or services.
4. Before editing, say in a few lines which pattern you follow, which files change and how you will check it.
5. Implement only the requested behavior. Don't add dependencies, abstractions, code generation or broad refactors without a clear need.
6. Add tests where the behavior lives, especially ViewModel and use-case transformations, with the existing test stack.
7. Run the focused tests, the build or lint check that fits, and `git diff --check`.
8. Before handing over, check new and changed files for secrets, machine paths, IDE state and private data.

When asked for an investigation or a plan, don't change feature code.

## Keeping the docs current

- Before changing an area, read this file and the doc for that area in `docs/` (for UI, `docs/UI_UX_GUIDELINES.md`, see below).
- In the same commit, update the doc or this file when your change makes it wrong (a command, path, workflow or rule) or adds a rule or decision that can't be seen in the code. Why: contributors and agents follow these files, so a stale line causes the next mistake.
- Skip doc updates for routine changes that follow existing patterns, such as a bug fix, a new field or a copy tweak, so the docs stay short.

## Living UI/UX documentation

- Before changing UI, UX, or reusable Compose components, read docs/UI_UX_GUIDELINES.md.
- Update that document in the same change whenever you introduce a reusable component, make a durable UI/UX decision, or change behavior already documented there.
- When adding a reusable component, add its name, location, and intended use to the component table.
- If the implementation intentionally does not change the guidelines, still check the document for applicable patterns and keep the code consistent with it.

## API contract workflow

- Use `http://localhost:3001/docs.json` as the live contract when the local API is running.
- To try the app against a working API without a real account, start `npm run dev:sandbox` in myfin-api and use `http://10.0.2.2:3011` as the server address in the dev flavor on an emulator. Log in as `demo` / `demo1234`. Don't create test data on an API that uses a real database.
- Use `docs/openapi-spec.json` as the offline fallback.
- Run `python3 scripts/openapi_contract.py check` before API integration work. Use `python3 scripts/openapi_contract.py sync` only when intentionally refreshing the committed snapshot.
- The workflow must use no credentials or authenticated headers and must print only safe metadata such as version, path count, and operation count.
- Keep API integration manual and layered: Retrofit/data source → repository → gateway → use case → ViewModel contract. Do not generate Kotlin models automatically.

## Validation commands

Run commands from `android/` unless noted otherwise:

- `./gradlew :app:testDevDebugUnitTest`
- `./gradlew :app:assembleDevDebug`
- `./gradlew :app:lintDevDebug`

On Windows, use the equivalent `gradlew.bat` commands. Preserve the existing `dev` and `prod` flavor conventions.
