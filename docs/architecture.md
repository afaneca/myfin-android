# Architecture

How the app is put together, how to add a feature, and the decisions behind the structure. UI rules and reusable components are in [`UI_UX_GUIDELINES.md`](UI_UX_GUIDELINES.md); tests are described in [`FLOW_TESTING.md`](FLOW_TESTING.md) and [`BUDGET_TESTING.md`](BUDGET_TESTING.md).

## Layers

The Android project is under `android/`, as a single `:app` module (Kotlin, Jetpack Compose, Hilt, Retrofit with Moshi, DataStore, Jetpack Navigation 3). Code lives in `android/app/src/main/java/com/afaneca/myfin/`:

| Folder | Holds |
| --- | --- |
| `ui/` | One folder per feature with its presentation code, plus `ui/common/` (shared components, `EffectMutableSharedFlow`, navigation in `ui/common/nav/`) and `ui/theme/`. |
| `domain/` | Use cases (`domain/usecase/*UseCase.kt`), gateway interfaces (`domain/repository/*Gateway.kt`), domain models, `Result` and `DomainError`. |
| `data/` | DTOs and their mapping to domain models (`data/model/`), Retrofit services (`data/network/`), data sources (`data/source/`), repositories that implement the gateways (`data/repository/`) and shared helpers such as `safeApiCall`. |
| `di/` | Hilt modules that bind gateways to repositories and provide data sources and networking. |

Data flows one way: Retrofit service → data source → repository → gateway → use case → ViewModel → screen. Every call returns `Result<Success, DomainError>`, so errors reach the ViewModel as values, not exceptions.

## How a feature is split

Each feature uses a hybrid MVVM/MVI pattern with four parts. Follow it rather than a generic Android architecture. Entities (`ui/entities/`) is a short, complete example.

- **`EntitiesContract`** declares `MainState`, `Event`, `Effect` and the `ViewModel` interface (`mainState: StateFlow<MainState>`, `effect: SharedFlow<Effect>`, `triggerEvent(event)`).
  - `MainState` is the persistent UI state, exposed as an immutable `StateFlow`: loading flags, the query, the list, the open editor.
  - `Event` is every input: screen start (`Init`), user actions (`SaveClicked`, `QueryUpdated`).
  - `Effect` is every one-shot output: navigation (`GoToSettings`), errors and confirmations (`ShowEntitySaved`). Navigation, snackbars, dialogs and transient errors are effects, never state flags. Effects use `EffectMutableSharedFlow` and are exposed only as `SharedFlow`.
- **`EntitiesViewModel`** handles events, changes state and calls use cases (`GetEntitiesUseCase`, `CreateEntityUseCase`, …). It holds no composables and no navigation code.
- **`EntitiesScreen`** gets the ViewModel with `hiltViewModel()`, collects state with `collectAsStateWithLifecycle()` and effects in a `LaunchedEffect`, and turns navigation effects into the callbacks the app shell passes in.
- **`EntitiesContent`** draws the UI from state and callbacks. It never calls repositories, use cases or navigation.

Below the UI: `GetEntitiesUseCase` calls `EntityGateway`, which `EntityRepository` implements and `di/RepositoryModule.kt` binds. `EntityDto.toDomain()` in `data/model/EntityDto.kt` maps the API response, so DTOs never reach a contract.

## Navigation

`MainActivity.kt` declares every destination as an `AppRoute` and registers it with `entry<AppRoute.X> { … }`. `ui/common/nav/` holds the `Navigator`, the `NavigationState` and `MFNavDisplay`, which shows sheet destinations through `BottomSheetScene`. New destinations go through this setup. The app uses the Navigation 3 library, whose screen container is `NavDisplay` (wrapped by `MFNavDisplay`); `NavHost` belongs to the older Navigation Compose library, so adding one would mean running two navigation systems. Sheet destinations use the existing bottom-sheet scene.

## Adding a feature

1. Read a similar feature end to end (Contract, ViewModel, Screen, Content, use case, gateway, repository) and follow it.
2. Check the API operation in the OpenAPI contract (see [`development.md`](development.md#api-contract)) before writing DTOs or services.
3. Before editing, say in a few lines which pattern you follow, which files change and how you will check it.
4. Write the API models by hand, layer by layer. That is how all of them are written today, rather than generated from the OpenAPI document: the DTO and its `toDomain()` in `data/model/`, the call in the Retrofit service and data source, the repository method, the gateway method and a use case. Bind any new gateway in `di/RepositoryModule.kt`.
5. Add the contract, ViewModel, screen and content under `ui/<feature>/`, and the route in `MainActivity.kt`.
6. Reuse the existing loading, authentication, persistence, networking and error handling before adding another path.
7. Test the ViewModel and use-case behavior with fake gateways and the real use cases and ViewModels, and add a `*UiTest` (Robolectric) for a new screen flow. Tests never call a real API or use real credentials.

## Decisions

- **Every feature uses the same Contract + ViewModel + Screen + Content split,** the maintainer's chosen architecture, so every feature looks the same and is easy to test: a test drives the ViewModel through events and checks state and effects.
- **Tests use fakes, not a mocking library:** fake gateways with the real use cases and ViewModels, and Robolectric for Compose UI, so no account, credentials, API server or device is needed.
