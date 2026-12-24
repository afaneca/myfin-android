# MyFin Android

Guidance for anyone working on this repository, including AI coding agents. MyFin Android is the Android app of MyFin, a personal finance app: one Kotlin and Jetpack Compose module under `android/`, talking to [myfin-api](https://github.com/afaneca/myfin-api).

## Docs: read the one that fits the task

- [`docs/architecture.md`](docs/architecture.md): before adding a feature, a screen or an API call, or changing how layers, navigation or data flow work.
- [`docs/UI_UX_GUIDELINES.md`](docs/UI_UX_GUIDELINES.md): before changing UI, UX or a reusable Compose component; keep new code consistent with it.
- [`docs/development.md`](docs/development.md): to build, run the test suites, check the API contract, try the app against a local API, or for branch and pull request details.
- [`docs/FLOW_TESTING.md`](docs/FLOW_TESTING.md) and [`docs/BUDGET_TESTING.md`](docs/BUDGET_TESTING.md): before writing or changing tests.
- [`docs/ANDROID_RELEASES.md`](docs/ANDROID_RELEASES.md): only for CI or release work.

## This repository is public

- Never commit passwords, tokens, API keys, signing credentials, private certificates, session data, `.env` contents, local properties, or authenticated request headers with values.
- Never commit IDE chat history, assistant or Copilot runtime state, telemetry, machine-specific metadata, absolute paths, usernames or private environment values. Use repository-relative paths in docs and examples.
- Don't print secret values while investigating. Name the file and the kind of secret, then stop and ask before rotating credentials or rewriting history.
- Add a generated or IDE-owned file only if it is deterministic, portable and useful to every contributor.

## Rules that always apply

- Every feature follows Contract + ViewModel + Screen + Content (see the architecture doc). `Content` never calls repositories, use cases or navigation.
- One-shot work (navigation, snackbars, dialogs, transient errors) is an `Effect`, never a state flag.
- API DTOs stay in `data/`; contracts only see domain models.
- All navigation goes through the Navigation 3 setup in `MainActivity.kt` and `ui/common/nav/`. No standard `NavHost`, no second navigation system.
- Do only what was asked. No new dependencies, abstractions, code generation or broad refactors without a clear need. When asked for an investigation or a plan, don't change feature code.
- Leave uncommitted changes you didn't make alone (`git status --short --branch`).

## Check your work

Size the checks to the task. For a small fix, run the focused tests and say what you checked. For a feature, add tests where the behavior lives and run, from `android/`:

- `./gradlew :app:testDevDebugUnitTest`
- `./gradlew :app:assembleDevDebug` and `./gradlew :app:lintDevDebug` when the build or resources change
- `git diff --check`, then look over new and changed files for secrets, machine paths, IDE state and private data

## Keeping the docs current

- Before changing an area, read the doc listed above for it.
- In the same commit, update the doc or this file when your change makes it wrong (a command, path, workflow or rule) or adds a rule or decision that can't be seen in the code. When you add a reusable component, add its name, location and use to the component table in `docs/UI_UX_GUIDELINES.md`. Why: contributors and agents follow these files, so a stale line causes the next mistake.
- Skip doc updates for routine changes that follow existing patterns, such as a bug fix, a new field or a copy tweak, so the docs stay short.

## Commits

- Branch from `origin/main` without tracking it: `git switch --no-track -c <issue id>-slug origin/main`.
- Commit messages: `[#123] <type>: what changed`, with an optional issue prefix and the type `feature`, `fix`, `chore` or `doc`. Describe the change only, with no tool signatures or trailers.
