# Budget flow tests

## Setup review

The app uses Compose, Navigation 3, Hilt constructor injection, JUnit 4, and coroutine-test. Before this work, budget coverage consisted mostly of state/DTO tests and four Budget Details reload tests; the Android test source set contained only the generated example. There were no budget UI interaction suites.

Budget tests now use fake domain gateways and the real use cases/ViewModels. No account, credentials, API server, or device is needed. UI tests run real Compose screens and dialogs locally with Robolectric, using the existing Navigation 3 destinations for the edit-and-return journey. ViewModels are constructed with fakes, so the test harness does not start the production Hilt application or networking.

## Coverage map

| Boundary | Scenarios |
| --- | --- |
| Budget list ViewModel | Initial load, cached initialization, errors/retry, pagination, duplicate in-flight paging, refresh preservation, debounced search/clear, navigation effects |
| Budget Details ViewModel | Reload on return, changed expense/income plans, in-flight deduplication, failed reload preservation, description edit/cancel/save/retry, close/reopen/error, transaction shortcut |
| Budget categories ViewModel/state | Search, exclusions, sorting, over/under and income/expense filters, exact boundaries, amount validation, expense/income updates, cancellation, failed saves/retries, pending-save protection |
| Category transactions ViewModel | Requested month/category/type, cached initialization, load errors/retry, local search, refresh preservation, edit navigation, delete confirmation/cancel/success/failure and duplicate-write protection |
| Budget repository/use cases/DTOs | Argument forwarding, error propagation, income/expense isolation, preserving other categories and observations, numeric and nullable response mapping |
| Compose UI | Budget list empty/search/paging/clicks, summary destinations, saved tab restoration, category filtering/search, amount dialog validation/cancel/save/failure, description/status actions, transaction search/edit/delete, loading/error presentation |
| Navigation journey | Budget Details → filtered categories → category sheet → change planned amount → back → refreshed Budget Details |
| Display configurations | Phone, tablet, and landscape dimensions with large text; light/dark themes |

Existing navigation logic tests cover the app's back-stack operations. Budget routes do not currently expose a dedicated external deep-link contract. These local tests do not exercise live API deployment, authentication, or physical-device system behavior.

## Running tests

From `android/` (use `gradlew.bat` on Windows):

```shell
./gradlew :app:testDevDebugUnitTest
./gradlew :app:testDevDebugUnitTest --tests '*Budget*'
./gradlew :app:testDevDebugUnitTest --tests '*Budget*UiTest'
./gradlew :app:budgetCoverageReport
./gradlew :app:assembleDevDebug :app:lintDevDebug
```

Test execution uses a Java 21 toolchain because modern Robolectric Android runtimes need Java 17+. App compilation and bytecode targets stay at Java 11. The UI runner uses SDK 35 and native graphics. Gradle downloads the SDK 35 framework jar (`robolectricAndroidAll` in `gradle/libs.versions.toml`) and Robolectric runs offline from it, so a test run never fetches it from Maven itself. Changing the SDK in `@Config` or the Robolectric version means updating that version too. Tests use synthetic data, virtual coroutine time, and UI idling; they contain no network calls or sleeps.

Window-size variations use Compose `DeviceConfigurationOverride`, not Robolectric width qualifiers. Width qualifiers with dialog text fields can trigger an upstream rendering/idling loop ([Robolectric issue 8460](https://github.com/robolectric/robolectric/issues/8460)).

Test HTML: `app/build/reports/tests/testDevDebugUnitTest/index.html`.
Coverage HTML: `app/build/reports/jacoco/budgetCoverageReport/html/index.html`.
Coverage XML: `app/build/reports/jacoco/budgetCoverageReport/budgetCoverageReport.xml`.
The coverage report includes budget ViewModels, budget use cases, and the budget repository, including coroutine branches. It does not claim whole-app or screenshot coverage. Generated reports remain untracked.

## Verified baseline

The completed run passes all 126 local tests, including 25 Compose UI tests, plus `assembleDevDebug` and `lintDevDebug`. The scoped coverage report measures 99.3% line coverage (443/446 lines) and 85.8% branch coverage (182/212 branches) across budget ViewModels, budget use cases, and `BudgetRepository`. These are measured test results, not whole-app coverage figures.

The new suites reproduced two duplicate-write cases. Description saves and transaction deletion now reject a second request while the first is pending; the regression tests exercise both guards.
