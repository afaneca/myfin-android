# Android security re-sweep

Date: 2026-10-31. Scope: the current working tree on `84-rebuild-android-app`, including the uncommitted origin/redirect/session fixes. This is a fresh review of current code rather than a repeat of the original findings. No application source, dependency declarations, or checked-in tests were changed during this sweep.

## Remediation completed

All six findings from this sweep are addressed in the current working tree:

| Finding | Implemented fix |
| --- | --- |
| R1 | Responses carry the originating session version through account publication. The singleton balance setter compares that version and updates under the same monitor used for session invalidation. Login-derived balances use the committed login's version too. |
| R2 | Login form state is memory-only; only the username is saved. Passwords were removed from Parcelable state, navigation keys, and navigation effects. Biometric setup consumes a session-bound memory handoff, keeps it only in the live ViewModel, and drops it on success, skip, or disposal. Missing handoff after process recreation returns to login. |
| R3 | Removed HTTP request/response logging from the API client in every build. A loopback regression verifies that passwords, response session tokens, and financial response bodies are absent from captured debug logs. |
| R4 | Excluded the existing settings DataStore from legacy backup, cloud backup, and device transfer. Existing on-device data stays in place. Decryption no longer creates a replacement key when the original key is missing; that condition requires password login and allows fresh enrollment. |
| R5 | Null, empty, or whitespace-only login session keys/usernames return a controlled format error before any authenticated session or remembered username is written. |
| R6 | Pinned Release Drafter to the verified commit behind the current v6 tag, `6a93d829887aa2e0748befe2e808c66c0ec6e4c7`. Disabled its unconfigured autolabeler and reduced pull-request permission to read. Added a guard requiring full SHA pins for external workflow actions. |

Validation: 305 Android tests passed across 63 suites, with zero failures/errors/skips. The dev APK build and dev/production lint passed; both lint variants reported 103 warnings and no errors. All 17 offline release/workflow guard tests passed. The offline API contract check passed. No dependencies or backend API schemas changed.

The checked-in regression for the original scheduling probe now rejects the old result and preserves the newer user's balance. Password tests cover saved-state recreation and the parameterless route. Biometric tests cover single-use handoff, cancellation/retry, skip, missing device keys, and enrollment after password fallback.

Backup policy intentionally keeps the entire current settings DataStore device-local, including theme and instance settings; a fresh restore requires configuration again. These changes are local and uncommitted. Physical-device backup/restore and a live GitHub workflow run were not performed.

The remaining sections preserve the audit's original evidence and source locations; they describe the state before this remediation.

## Outcome (audit snapshot)

The repaired credential-origin, redirect, queued-request, and navigation-disposal boundaries passed their focused regression tests. However, session isolation is not fully closed: a response that passed its network guard can still repopulate shared financial state after a session transition. A deterministic probe reproduced this remaining timing gap.

Four medium-priority security findings remain. Two additional low-priority hardening findings are listed separately. No critical unauthenticated remote exploit was demonstrated.

| ID | Priority | Finding | Evidence |
| --- | --- | --- | --- |
| R1 | Medium / P2 | Accepted responses can publish old financial data after a session transition | Reproduced using the real network data source, API wrapper, account repository, and in-memory store |
| R2 | Medium / P2 | Typed passwords are saved directly in SavedStateHandle; setup navigation also serializes them | Actual saved-state lookup, Parcelable round trip, and route serialization reproduced |
| R3 | Medium / P2 | Debug HTTP body logging exposes login passwords, session response tokens, and financial data | Current source trace |
| R4 | Medium / P2 | Default backup policy includes biometric ciphertext and instance/user metadata | Current source and merged production manifest |
| R5 | Low / P3 | A malformed successful login response creates an authenticated client session with an empty token | Reproduced through AuthRepository |
| R6 | Low / P3 | Release Drafter uses a movable action tag with repository write permissions | Workflow source; preventive supply-chain hardening |

## R1. Session checks stop before the shared-state publication boundary

Locations:

- `android/app/src/main/java/com/afaneca/myfin/data/common/SafeApiCall.kt:36-48`
- `android/app/src/main/java/com/afaneca/myfin/data/repository/AccountRepository.kt:41-46`
- `android/app/src/main/java/com/afaneca/myfin/data/repository/AccountRepository.kt:21-34`
- `android/app/src/main/java/com/afaneca/myfin/data/source/TransientDataSource.kt:45-46`

safeApiCall validates the captured session version on the IO dispatcher, then returns through withContext to the caller's dispatcher. There is no session-generation check at the later balance publication. AccountRepository maps the returned accounts and writes a BalanceDigest into the singleton store; the setter accepts it without an expected session version.

The probe used the real RetrofitNetworkDataSource with a synthetic API interface, a controllable caller dispatcher, and the real AccountRepository. It queued the caller continuation only after safeApiCall's final check, changed the in-memory session, then resumed that continuation. The newer user remained signed in, but the shared balance was overwritten with the previous user's account amount and labeled with the newer user's currency.

This confirms a shared-state isolation defect under that controlled scheduling. It does not demonstrate a full physical-device account-switch exploit or a backend authorization bypass. Ordinary ViewModel cancellation may prevent some schedules, but it is not an atomic publication guard, and the singleton writer itself remains unprotected.

Recommended fix: carry the response's originating generation to publication and atomically compare it with the current generation while updating shared state. Cover logout and account/instance changes between IO completion and caller resumption. Review login-derived digest publication and other account-scoped shared writers for the same boundary.

This qualifies the earlier remediation claim: request binding, early stale-response rejection, and navigation disposal work, but stale-result publication needs an additional guard.

## R2. Plaintext password persistence extends beyond the setup route

Locations:

- `android/app/src/main/java/com/afaneca/myfin/ui/login/LoginContract.kt:20-29`
- `android/app/src/main/java/com/afaneca/myfin/ui/login/LoginViewModel.kt:35-38`
- `android/app/src/main/java/com/afaneca/myfin/ui/login/LoginViewModel.kt:67-75`
- `android/app/src/main/java/com/afaneca/myfin/ui/main/MainActivity.kt:94-95`

Login MainState is Parcelable, contains passwordInput, and is backed by SavedStateHandle.getMutableStateFlow. Typing a password therefore puts it into Android saved state even before login succeeds or biometric setup is opened. Separately, BiometricSetup still has a serializable plaintext password argument, and navigation state preserves it across recreation.

The probes verified that PasswordUpdated places the synthetic password in the actual SavedStateHandle, that the MainState Parcelable round trip retains it, and that the setup route JSON contains it.

Recommended fix: keep passwords in memory-only state, persist only non-secret form state, and remove passwords from serializable navigation keys. Use a short-lived memory-only handoff for biometric setup; require password login again after process death rather than restoring a password.

The risk is unnecessary persistence outside the biometric encryption boundary. No claim is made that an ordinary unrelated Android app can directly read another app's saved state.

References: [SavedStateHandle persistence and mutable flows](https://developer.android.com/topic/libraries/architecture/viewmodel/viewmodel-savedstate), [Navigation 3 saved back stacks](https://developer.android.com/guide/navigation/navigation-3/save-state).

## R3. Debug builds log credential-bearing bodies

Locations:

- `android/app/src/main/java/com/afaneca/myfin/di/NetworkModule.kt:49-56`
- `android/app/src/main/java/com/afaneca/myfin/data/network/MyFinAPIServices.kt:29-37`
- `android/app/src/main/java/com/afaneca/myfin/data/model/AttemptLoginResponseDto.kt:11-12`

BODY logging remains enabled for every debug API request. Login sends a form password and returns the session key in JSON. The logger precedes instance validation, so even a login rejected locally for an origin mismatch can have its password body logged before that rejection.

Release builds correctly disable this logger. The exposure concerns real accounts used in debug builds, Android Studio/logcat access, and shared diagnostic logs. The application's later-added session header is not normally visible to this earlier interceptor, but both authentication bodies are.

Recommended fix: avoid body logging for authentication and financial routes. Prefer safe request metadata. Header redaction alone does not redact form fields or response JSON.

## R4. Backup rules still include device-bound credential state

Locations:

- `android/app/src/main/AndroidManifest.xml:11-13`
- `android/app/src/main/res/xml/backup_rules.xml:8-13`
- `android/app/src/main/res/xml/data_extraction_rules.xml:6-18`
- `android/app/src/main/java/com/afaneca/myfin/data/source/DataStorePersistentDataSource.kt:21` and `:35-44`

The merged production manifest enables backup. The two rule files have no active exclusions. The settings DataStore contains biometric username/ciphertext/IV, its instance-origin binding, the enabled flag, remembered username, and instance URL. DataStore is included in Android backups and device transfer by default.

The recent origin binding prevents cross-instance use, but does not make its Android Keystore key portable. Restoring these preferences to another installation/device can restore biometric-enabled state without the key needed to decrypt the password. Metadata and encrypted credential material also leave the device unnecessarily.

This is not a claim that the ciphertext is a plaintext password or can be decrypted without its protected key.

Recommended fix: separate portable settings from credential state; explicitly exclude credential state from both legacy backup and Android 12+ cloud/device-transfer rules; handle missing/nonportable keys by requiring fresh login and enrollment.

Reference: [DataStore backup behavior](https://developer.android.com/topic/libraries/architecture/datastore).

## R5. Malformed successful login responses fail open in the client

Locations:

- `android/app/src/main/java/com/afaneca/myfin/data/model/AttemptLoginResponseDto.kt:23-28`
- `android/app/src/main/java/com/afaneca/myfin/data/repository/AuthRepository.kt:48-57`

Null session key and username are converted to empty strings. AuthRepository treats that mapped response as a successful authenticated session. A probe returning a synthetic successful DTO with every field null confirmed that the client becomes authenticated with an empty token.

This does not bypass server authorization: protected requests should still fail. It is a client trust/contract problem that can show signed-in UI after a malformed response, cause login/logout loops, and offer biometric enrollment for an unsuccessful authentication.

Recommended fix: validate required login fields before saving a session or marking authentication successful; map incomplete responses to a controlled domain error.

## R6. One write-capable workflow action is not pinned

Location: `.github/workflows/release-drafter.yml:23-28` and `:50`.

Release Drafter runs as `release-drafter/release-drafter@v6`, a movable tag, in a job granted contents/write and pull-requests/write. The Android build/release actions are pinned, but this remaining third-party action is not. The previous broad statement that all actions were pinned was inaccurate.

There is no evidence here that this action is compromised. This is a preventive supply-chain gap: a moved or compromised tag could change code executing with those write permissions.

Recommended fix: pin the verified upstream action to a full commit SHA and retain only the permissions needed by the job.

Reference: [GitHub Actions secure-use guidance](https://docs.github.com/en/actions/reference/security/secure-use).

## Checks that passed

- 31 selected tests passed: 27 existing security regressions and 4 isolated observational probes. The observational probes intentionally assert the remaining behaviors; passing them confirms the findings, not that those findings are fixed.
- Redirect regressions still reject authenticated redirects and login redirects, including 307/308 body forwarding.
- Existing origin-isolation, delayed-login, persistence-transition, queued-request, private-content gating, and ViewModel-disposal checks passed.
- Resolved 164 production runtime Maven module coordinates and queried the current OSV batch API. It returned no listed advisories for these exact package/version queries. This is a database-coverage result, not proof of absence of vulnerabilities; build plugins, Python release tooling, and native binaries were not exhaustively covered. [OSV batch API](https://google.github.io/osv.dev/post-v1-querybatch/).
- Scanned 359 tracked/untracked public text files for common provider-token signatures, private-key headers, JWT-shaped strings, machine paths, and credential assignments. The sole match was the known synthetic test password fixture. No actual secret values were printed.
- The removed IDE chat-history file is absent from history reachable through current local refs. The previously identified public fork and GitHub cached views remain outside this local cleanup's guarantees.
- The merged production manifest contains the expected launcher activity, a non-exported AndroidX initializer provider, and the AndroidX profile receiver guarded by android.permission.DUMP. No unguarded app-defined exported service/provider, WebView bridge, or arbitrary inbound-intent forwarding path was found.
- Production still denies cleartext traffic and uses platform TLS validation. User-installed CA trust remains an intentional self-hosting choice. Biometric encryption still uses authenticated AES-GCM with per-use strong biometric access to the Keystore key.

## Scope and artifacts

The new probes and dependency-resolution task were supplied through a temporary Gradle init script under ignored `android/app/build/security-resweep/`. They were not added to checked-in tests or production source. That folder contains the probe source, audit log, dependency list, OSV result summary, and redacted public-file scan.

This sweep did not rewrite history, publish changes, contact production APIs, exercise device backup/restore on hardware, or audit server-side object authorization. It did not revalidate every pre-existing UI correctness issue; the original transaction-search and inactive-association findings remain separate follow-up work.
## Post-remediation fresh sweep

A further review of the current working tree after all six remediations found no new confirmed security vulnerability. Reviewed request origin/session binding, redirects, response publication, logout/navigation disposal, password saved state, biometric handoff and key policy, backup exclusions, exported components, production transport configuration, and release workflow source/permission boundaries. No application source or checked-in test files were changed during this review.

Verification:

- Gradle validated `:app:testDevDebugUnitTest` against the current inputs (up-to-date): 305 tests across 63 suites, zero failures/errors. `:app:lintProdRelease` passed with no errors.
- All 17 offline release/workflow guard tests passed.
- Scanned 368 tracked and untracked public text files for high-confidence private-key/provider-token and machine-path patterns: no matches. This is a pattern scan, not proof that arbitrary secrets cannot exist.
- Requeried OSV for the unchanged resolved production runtime list of 164 Maven components: no matching advisories. Build tooling, Python transitives, and device/vendor implementations are outside that Maven result.
- `git diff --check` passed.

One low-priority reliability follow-up remains in `android/app/src/main/java/com/afaneca/myfin/data/biometric/BiometricAuthManager.kt`: both authentication methods time out after 15 seconds, catch cancellation as an ordinary failure, and close their result channel without calling `BiometricPrompt.cancelAuthentication()`. The code therefore stops waiting without explicitly ending the system prompt. A late success can perform its crypto operation and attempt delivery to the closed channel; the login/enrollment caller has already returned a failure. No authentication bypass or credential disclosure was demonstrated. Explicitly cancel abandoned prompts and propagate external coroutine cancellation while mapping the method's own timeout to an appropriate result. This was established by source inspection and the Android API contract, not a physical-device reproduction. Android documents prompt cancellation and lifecycle behavior at https://developer.android.com/reference/androidx/biometric/BiometricPrompt#cancelAuthentication().

Limits: this was an Android client and repository review, not a fresh backend authorization audit, physical-device penetration test, backup/restore exercise, or live signing/release workflow execution. Previously noted transaction search ordering and inactive-association editing remain separate correctness follow-ups in the original review.
