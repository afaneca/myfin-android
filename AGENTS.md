# MyFin Android Codex Instructions

This repository is public. Treat every tracked file, generated artifact, command, and example as public code.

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

## Required workflow for feature work

Before changing code for a feature:

1. Check `git status --short --branch` and preserve unrelated user changes.
2. Inspect at least two existing sibling features, including their Contract, ViewModel, Screen, Content, use cases, gateways, and repository/data-source path where applicable.
3. Trace the API operation in the OpenAPI contract and existing networking conventions before changing DTOs or services.
4. State the chosen pattern, affected files, behavior, edge cases, and validation commands in a short implementation plan.
5. Implement only the requested behavior. Do not add dependencies, abstractions, model-generation tooling, or broad refactors without explicit need.
6. Add tests at the real behavior boundary, especially for ViewModel and use-case transformations, using the project’s existing testing stack.
7. Run the smallest meaningful focused tests, build/lint checks, and `git diff --check`.
8. Re-scan changed and newly tracked files for secrets, machine paths, IDE state, and generated private data before handoff.

When the user asks for investigation or a plan, do not implement feature code. When the user asks for implementation, the reconnaissance and plan above are still required.

## Living UI/UX documentation

- Before changing UI, UX, or reusable Compose components, read docs/UI_UX_GUIDELINES.md.
- Update that document in the same change whenever you introduce a reusable component, make a durable UI/UX decision, or change behavior already documented there.
- When adding a reusable component, add its name, location, and intended use to the component table.
- If the implementation intentionally does not change the guidelines, still check the document for applicable patterns and keep the code consistent with it.

## API contract workflow

- Use `http://localhost:3001/docs.json` as the live contract when the local API is running.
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
