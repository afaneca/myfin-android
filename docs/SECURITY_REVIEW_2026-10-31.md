# Android security and correctness review

Date: 2026-10-31. Reviewed local HEAD `8fb0bd4` on `84-rebuild-android-app`.

This original source review used targeted local reproductions. No application code, production state, credentials, or Git history were changed during that review. The findings below describe that original snapshot; subsequent remediation is recorded here. The pre-existing IDE settings change was preserved.

## Remediation update

The three high-priority findings (1-3) are addressed in the current working tree:

- Sessions, login requests, and biometric credentials are bound to an instance origin. Instance changes atomically remove stored user/biometric state, invalidate the in-memory session, and return to fresh login. An unchanged origin preserves the session. Login/prompt completion after logout or an instance change cannot restore old credentials.
- The API client rejects redirects, including login POST redirects. Request context is captured in the calling coroutine and carried through Retrofit call creation, so queued operations cannot borrow credentials from a newer session. Invalid configuration fails closed rather than falling back to the demo host.
- Logout, unauthorized responses, and instance changes reset all navigation stacks. Session-specific entry identities dispose old ViewModels and saved state; private content is gated by current authentication. A durable invalidation counter also resets cached login forms when the instance changes while the screen is stopped or already logged out.

The migration intentionally disables legacy biometric credentials without a recorded origin. Password login and biometric setup are required again. API instances must use their canonical HTTPS origin because API redirects are rejected.

Validation after these changes: 290 tests passed across 58 suites, with no failures, errors, or skips; `:app:assembleDevDebug`, `:app:lintDevDebug`, and `:app:lintProdRelease` passed. Both lint variants reported warnings but no errors. Regression tests exercise the real configured HTTP client with loopback redirect targets, instance changes and delayed logins, credential-persistence cancellation, stale responses, private-content gating, and actual Navigation 3 ViewModel disposal. The offline API contract check and changed-file secret/path scan passed. No backend API schema or dependencies changed.

Finding 9 was separately removed from this repository's local and published branch history. A fresh GitHub clone confirmed the historical file and its blob were absent. A public fork still retains the old history, and GitHub caches are outside this cleanup's scope. Subsequent remediation also fixed findings 4-6 and the additional issues discovered in the [security re-sweep](SECURITY_RESWEEP_2026-10-31.md), including the remaining shared-balance publication race. The original transaction-search and inactive-association correctness findings (7-8) remain separate follow-up work.

## Priority overview

| ID | Priority | Finding | Evidence |
| --- | --- | --- | --- |
| 1 | High | Changing instance retains credentials belonging to the old server | Source trace |
| 2 | High | Cross-origin redirects forward custom session headers | Reproduced with actual OkHttp 5.3.0 |
| 3 | High | Logout retains other users' private navigation stacks and ViewModels | Real Navigator probe plus source trace |
| 4 | Medium | Plaintext login password is serialized into navigation saved state | Actual route serialization reproduced |
| 5 | Medium | Debug HTTP body logging exposes passwords and sessions | Source trace |
| 6 | Medium | Default backups include device-bound biometric credential state | Source and Android backup rules |
| 7 | Medium | Concurrent transaction searches can display stale or mixed results | Source trace |
| 8 | Medium | Editing a transaction can silently drop inactive category/entity associations | Source trace; see qualification below |
| 9 | Medium | Removed IDE chat state remains available in Git history | Historical artifact verified without printing contents |

High findings should be addressed before a public production release. Medium findings should be scheduled before treating the rework as ready for sensitive everyday use. Priorities reflect impact and the triggering conditions below; they do not imply an unauthenticated remote attacker can trigger every issue.

## 1. Changing instance retains old-server credentials

Locations: `android/app/src/main/java/com/afaneca/myfin/data/repository/SettingsRepository.kt:21`, `di/NetworkModule.kt:59` and `:108`, `domain/usecase/BiometricLoginUseCase.kt:45` (the latter paths share the same Java package root).

Saving a new API URL changes only a preference. It does not clear the current session, biometric password, saved username, or financial screen state. The next API request rewrites its destination to the new server and then attaches the old username and session key. Biometric login also decrypts the old server's password and submits it through the newly configured destination.

Trigger: sign into instance A, enable biometrics, then use Settings to switch to B. Ordinary requests disclose A's session token to B; a subsequent biometric login can disclose A's reusable password to B. A user-directed server change should not silently grant the new operator credentials for another server.

Fix: bind sessions and biometric credentials to the exact instance origin. On an origin change, cancel old work, clear account state and navigation, and require fresh authentication and explicit biometric setup for the new instance. Make destination/session selection consistent for requests already in flight.

Settings also accepts HTTP URLs, embedded userinfo, and path prefixes that onboarding rejects. The production network policy blocks HTTP, but settings still saves unusable URLs; dev builds permit plaintext. Network routing ignores the supplied path prefix. Reuse the existing onboarding origin validation and candidate probe, with any development HTTP exception explicitly scoped.

## 2. Redirects leak the custom session headers

Locations: `android/app/src/main/java/com/afaneca/myfin/di/NetworkModule.kt:52-83` and `:108-120`.

The client follows redirects by default. Authentication is attached in an application interceptor using `sessionkey` and `authusername`. OkHttp strips standard `Authorization` when redirecting across origins, but it does not strip these application-specific names. The application interceptor is not rerun to validate each redirect destination.

Trigger: an authenticated endpoint or reverse proxy returns a redirect to another origin. The redirect recipient receives the session headers. A compromised endpoint or an open redirect would make this exploitable; an ordinary network observer cannot inject it through valid HTTPS alone. A 307/308 redirect of the login POST can also preserve its password-containing body.

Confirmed locally using the app's actual OkHttp dependency and two loopback HTTP servers with synthetic credentials: `sessionkey` arrived at the second origin while standard `Authorization` did not.

Fix: reject redirects for authenticated/login calls, or explicitly allow only redirects within the selected origin and prevent cross-origin credential/body forwarding. A network interceptor that merely strips session headers is insufficient to protect a redirected login body.

Reference: [OkHttp 5.3.0 redirect implementation](https://github.com/square/okhttp/blob/parent-5.3.0/okhttp/src/commonJvmAndroid/kotlin/okhttp3/internal/http/RetryAndFollowUpInterceptor.kt).

## 3. Logout does not destroy all private screen state

Locations: `android/app/src/main/java/com/afaneca/myfin/ui/main/MainActivity.kt:248-253`, `ui/common/nav/Navigator.kt:16-26`, `ui/common/nav/NavigationState.kt:89-98`, and `ui/accounts/AccountsViewModel.kt:88-91`.

Logout removes just the current entry before switching to the Login top-level stack. Other stacks remain populated. NavigationState retains their decorated entries and ViewModel stores, and screens such as Accounts skip loading once initialized.

Trigger: user A visits Accounts and Transactions, logs out from another stack or from Settings, and user B signs in without process termination. The old stacks can display A's cached accounts, transactions, budgets, and pending forms. Edit/delete UI can also target stale IDs under B's session; actual server-side authorization determines whether a mutation succeeds.

A probe against the real Navigator confirmed that the logout navigation sequence retains private entries in other stacks. The cross-user visual behavior follows from the retained ViewModel state and initialization guards; it was not exercised on a physical device.

Fix: reset every private stack, its ViewModel store, pending requests, and account-scoped data on logout, unauthorized transition, and instance change. Scope the private navigation graph to a session identity so a new login cannot reuse it.

Related: `data/common/SafeApiCall.kt:34-36` only flips authentication false; it leaves session data available to the header interceptor. Private rendering is controlled by navigation effects rather than an authentication state gate. Ensure unauthorized transitions clear credentials and remain effective while the UI is stopped.

## 4. Plaintext password enters persisted navigation state

Locations: `android/app/src/main/java/com/afaneca/myfin/ui/main/MainActivity.kt:92-93` and `:409-412`; `ui/common/nav/NavigationState.kt:44`.

BiometricSetup contains a plaintext password and is a serializable NavKey placed in rememberNavBackStack. Navigation 3 saves these keys across process recreation. This moves the password outside the intended in-memory login/crypto flow into framework saved state, independently of the encrypted DataStore credential.

A local probe serialized the real BiometricSetup route and verified the synthetic plaintext password was present. This is sensitive-state exposure, not a claim that ordinary third-party apps can read another app's saved state.

Fix: use a parameterless setup route and a short-lived, memory-only credential handoff. Clear the credential on success, skip, cancellation, and logout. If the process dies, return to password login rather than restore the password.

Reference: [Navigation 3 saved state](https://developer.android.com/guide/navigation/navigation-3/save-state).

## 5. Debug body logging records credentials and financial responses

Locations: `android/app/src/main/java/com/afaneca/myfin/di/NetworkModule.kt:48-53`; `data/network/MyFinAPIServices.kt:29-35`; `data/model/AttemptLoginResponseDto.kt:11-12`.

Every debug HTTP call uses BODY logging. Login sends a form password and receives a session key in its JSON response. Both bodies are logged, alongside financial responses. Putting the logger before the auth interceptor means it will not normally print the later-added session header, but that does not protect request/response bodies.

Impact is limited to debug builds and people/tools that can access their logs; release builds correctly set logging to NONE. Developers using real accounts or sharing Android Studio logs can nevertheless expose reusable credentials.

Fix: avoid body logging on authentication and financial routes. Header redaction alone cannot hide form fields or JSON tokens. Use safe metadata or explicitly sanitized debug logging.

## 6. Backups include biometric state tied to an unbacked device key

Locations: `android/app/src/main/AndroidManifest.xml:11-13`; `res/xml/backup_rules.xml:8`; `res/xml/data_extraction_rules.xml:6-18`; `data/source/DataStorePersistentDataSource.kt:19` and `:33-41`.

Backups are enabled, and both rule files remain default templates without exclusions. The settings DataStore contains the biometric username, encrypted password, IV, enabled flag, saved username, and instance URL. DataStore files are included in Auto Backup/device transfer by default. Its Android Keystore key is device-bound, so restoring the preferences elsewhere can restore an enabled biometric configuration without a usable decrypting key.

This does not make the AES-GCM ciphertext a plaintext password leak. It unnecessarily transfers sensitive metadata/ciphertext and can break biometric sign-in after restore.

Fix: separate portable preferences from credential state; exclude credential state from both legacy backup and Android 12+ cloud/device-transfer rules. Recover gracefully when encrypted credentials exist but the original key does not.

References: [DataStore backup behavior](https://developer.android.com/topic/libraries/architecture/datastore), [Auto Backup rules](https://developer.android.com/identity/data/autobackup).

## 7. Out-of-order searches can show the wrong transactions

Location: `android/app/src/main/java/com/afaneca/myfin/ui/transactions/list/TransactionListViewModel.kt:144-153` and `:166-209`.

Each debounced query launches a separate request. Previous jobs are not canceled, and responses carry no query/generation guard before mutating shared state. Pagination can run concurrently with a query refresh. A slower old query can replace a newer result, or an old additional page can be appended to the new query's list.

Trigger: search A on a slow connection, change to B, and let B finish before A. The search box can display B while the rows belong to A. Search changes during pagination can produce mixed lists and incorrect page counters.

Fix: use latest-query cancellation plus a request-generation check for state writes; reset pagination per query and discard old-page responses. Cover response ordering with a controllable fake gateway test.

## 8. Editing can drop associations that are no longer selectable

Location: `android/app/src/main/java/com/afaneca/myfin/ui/transactions/add/AddTransactionViewModel.kt:274-301` and `:198-210`.

The editor filters available categories to active entries and then resolves the existing transaction's category only against that filtered list. An inactive original category becomes null. Missing original entities similarly become null. Saving an unrelated description/date change sends the now-null association rather than the transaction's original ID.

The client-side loss of the original association is confirmed in source. Whether omission clears the stored association depends on the backend update semantics; this review did not make a production write to prove that effect. Original inactive accounts also disappear from lookup and can prevent otherwise valid edits until a replacement account is selected.

Fix: retain existing associations even when they are inactive or absent from the list of choices for new transactions. Distinguish 'unchanged' from 'explicitly removed'; test editing only a description when the original category is inactive.

## 9. Historical IDE chat state remains public in Git history

Artifact: `android/.idea/ChatHistory_schema_v4.xml`, introduced in `86a11d8`, removed in `066603a`.

The historical file is approximately 1.76 MB, contains IDE chat state and personal machine-path material, and is retrievable from local Git history. Deleting it from the current tree and adding ignore rules does not remove old versions. Other historical Copilot runtime-state filenames were also present.

No conversation contents or private values were printed or copied into this report. Credential-pattern scans did not identify an obvious live secret in that artifact, but pattern scans cannot establish that every conversation or private detail is safe to publish.

Action: privately inspect the historical artifact before further publication. If sensitive contents warrant removal, decide on coordinated history cleanup and hosting-side cache handling separately. No rotation or history rewrite was attempted. No signing key, local/keystore properties, or .env filename was found in the corresponding historical filename search.

## Controls that are already in place

- Production denies cleartext traffic. TLS uses platform trust rather than a trust-all certificate manager or hostname verifier.
- User-installed CAs are trusted intentionally for self-hosted instances. This broadens trust to device-owner-installed CAs; it is a documented product choice, not a missing-certificate-validation bug.
- Biometric password encryption uses Android Keystore, AES-GCM, an automatically generated IV, and strong biometric authentication for each operation. The algorithm and key alias being public do not expose the key.
- Session keys are held in memory rather than persisted in DataStore.
- The source manifest exports only the launcher activity, which does not parse inbound intents. No app-defined exported service/provider, WebView bridge, mutable PendingIntent, or arbitrary intent-forwarding path was found.
- Release logging is disabled. Signing values come from ignored local configuration or CI secrets. GitHub Actions are pinned to commit SHAs; fork PRs are rejected by release tooling; Google authentication uses federation.

## Verification and limitations

- Existing `:app:testDevDebugUnitTest`: 261 tests passed, 0 failures/errors/skips, across 53 suites.
- `:app:lintProdRelease`: passed with no errors and 103 warnings, primarily resources, dependency freshness, and UI/style notices. Passing lint does not cover the runtime findings above.
- Release guard tests: 16 passed using mocks; this did not contact Play or verify actual repository environment protections.
- Three isolated audit probes passed: cross-origin custom-header forwarding, retained private stacks through the actual Navigator, and plaintext route serialization. These probes assert the observed vulnerable behavior; they are evidence, not regression tests proving the app is fixed. Sources and logs are under ignored `android/app/build/security-audit/`, enabled only through a temporary Gradle init script.
- Scanned 350 tracked text files and 253 locally available commits / 179,367 diff lines for common credential signatures, private-key headers, credential assignments, and machine paths. The current credential-assignment match was an intentional synthetic test fixture. Additional historical scans covered JWT-like strings, embedded URL credentials, Google API keys, and credential-like XML attributes. The only additional match was an embedded-userinfo URL in the onboarding validation test fixture; no obvious live credential was identified.
- This was not a penetration test, dedicated entropy-based secret scan, full dependency-CVE audit, or backend authorization review. Remote-only/unfetched history, hosting settings, screenshots, release binaries, device backup/restore, and physical-device lifecycle behavior were not exhaustively verified.

For public source, treat the client as fully inspectable and modifiable: API URLs, header names, crypto algorithms, and public identifiers are not secrets. Every backend operation still needs server-side session validation and object-level authorization. Obfuscation cannot supply that boundary.