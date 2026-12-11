# Core flow tests

The transaction, account, category, entity, and authentication suites use JUnit, coroutine-test, and local Compose UI tests with Robolectric. They share the budget testing infrastructure documented in [BUDGET_TESTING.md](BUDGET_TESTING.md).

Tests construct real ViewModels and use cases with synthetic gateways. They never contact an API, use real credentials, or write user data. The authentication repository tests also exercise the real in-memory session source. Persistence tests execute the real preference encoding and cleanup against an in-memory `DataStore<Preferences>`; this avoids Android file-rename behavior on Windows. Production still uses its existing Context-backed DataStore through Hilt.

| Flow | Coverage |
| --- | --- |
| Accounts | Load/refresh/error/retry, search and account-type filtering, create/edit validation, preserved editor fields, cancel, save failures/retry, delete confirmation/cancel/failure, duplicate submissions, toolbar destinations |
| Categories | Load/refresh/error/retry, search, create/edit validation and metadata forwarding, cancel, save failures/retry, delete confirmation/cancel/failure, duplicate submissions, toolbar destinations |
| Entities | Load/refresh/error/retry, search, create/edit validation, cancel, save failures/retry, delete confirmation/cancel/failure, duplicate submissions, toolbar destinations |
| Transactions | Debounced search/clear, paging and stopping, refresh failures, details/edit/add destinations, deletion confirmation/cancel/failure, active form options, amount/account validation, expense/income/transfer creation, edit ID preservation, field forwarding, auto-categorization, failed saves/retry, duplicate submits, discard confirmation |
| Authentication | Saved username, invalid/blank credentials, network failures, duplicate login prevention, successful login/account digest, biometric availability/login/cancellation/failure, first-login setup destination, session loss, explicit logout without unauthorized feedback, session/balance/credential cleanup, preserved settings, login after logout |
| Dashboard | The budget and net worth cards, View all and the add button each invoke their own destination callback |

UI tests use the actual screens, sheet editors, selection sheets, confirmation dialogs, and lifecycle-aware effect collectors. The logout journey uses a small test navigation host around the real login and main ViewModels. It does not claim to exercise the production activity/drawer or biometric hardware. Network serialization, live backend integration, physical devices, and pixel screenshot comparisons remain outside these local suites.

From `android/` (use `gradlew.bat` on Windows):

```shell
./gradlew :app:testDevDebugUnitTest
./gradlew :app:testDevDebugUnitTest --tests '*FlowViewModelTest'
./gradlew :app:testDevDebugUnitTest --tests 'com.afaneca.myfin.ui.flows.*'
./gradlew :app:flowCoverageReport
./gradlew :app:assembleDevDebug :app:lintDevDebug
```

UI suites live in `app/src/test/java/com/afaneca/myfin/ui/flows`. They inherit the Robolectric Compose harness and run without an emulator. Unit suites sit alongside their feature packages; authentication storage tests live under `data/repository`. Coroutine unit tests control virtual time. Compose search tests advance Robolectric's Android handler clock for the debounce, independently of the Compose frame clock.

The full suite passes 246 tests, including 63 local Compose UI tests. This request added 120 tests (38 UI tests). `assembleDevDebug` and `lintDevDebug` also pass.

HTML results: `app/build/reports/tests/testDevDebugUnitTest/index.html`.
Scoped coverage: `app/build/reports/jacoco/flowCoverageReport/html/index.html` (XML alongside it). The coverage task includes the requested ViewModels, related use cases, authentication repository, and session/preference sources; it excludes the biometric setup screen and generated factories. The measured result is 96.1% line coverage (1,280/1,332) and 78.6% branch coverage (536/682). Coverage is scoped, not a whole-app metric.

The tests reproduced duplicate save/delete/login requests, duplicate transaction initialization, and unauthorized feedback during deliberate logout. Small ViewModel guards and state fixes accompany those regression tests.
