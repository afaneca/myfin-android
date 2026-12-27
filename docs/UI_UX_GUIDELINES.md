# MyFin Android UI/UX guidelines

This is a living product and engineering reference for UI/UX decisions, reusable components, and implementation patterns. Update it when a decision is made that should remain consistent across screens.

## UI/UX principles

### Loading and refresh

- Use `MFLoadingOverlay` for blocking operations that should prevent interaction while preserving the current screen underneath.
- Keep already-loaded content in state during refreshes. Set the loading flag without replacing existing data with `null`.
- Budget Details reloads when its navigation entry resumes, so category planned-amount edits appear on return. Preserve the loaded budget while refreshing and after a failed refresh; coalesce repeated load requests while one is in progress.
- For an initial load with no content yet, use a screen shell or skeleton where practical; avoid an unexplained blank screen.
- Keep one loading indicator for a single operation. Do not add a second screen-level spinner when the global loading overlay is active.
- The loading overlay should cover the interactive content and consume touches. It should not be used to hide a successful result while a background refresh is happening.
- Use the compatibility name `GlobalLoadingOverlay` only for existing callers. New code should use `MFLoadingOverlay`.

### Interaction and feedback

- The dashboard leads with the current month's budget as its only highlighted card. It always uses `primaryContainer`; once spending passes the plan, the bar fills and the "Over budget by" label becomes a solid `primary`/`onPrimary` label. It shows what is left to spend (or the overrun), a progress bar, and the spent and planned totals. Totals cover expense amounts of categories that are not excluded from budgets.
- Net worth sits below the budget in a plain bordered `surfaceContainerLow` card that also holds operating funds, investing and debt, so each balance appears once. Tapping it opens Accounts. Let the three balances wrap instead of truncating them.
- The dashboard has no shortcut row. Its cards and View all lead to the related screens, and a `primary` add button opens the new transaction form. Keep enough bottom padding for the last row to scroll clear of that button. The button stays clear of the side navigation bar and display cutout in landscape.
- Tapping the dashboard budget card opens that month's budget, or the Budgets list when the budget cannot be identified. When nothing is planned for the month, the card says there is no budget and links to the Budgets list, even if there is already spending; over budget only applies when there is a plan to exceed. It loads independently of the rest of the dashboard: hold its place with an empty card during the first load, hide it if that load fails, and keep the last value during refreshes and after later failures.
- The dashboard reloads without hiding its content or blocking the screen after a transaction is saved from it, and each time it resumes, so changes made on other screens appear on return. Saving also shows the shared transaction-added message.
- Dashboard remains the signed-in landing destination. Stats is an all-account overview led by current net worth and budget-based projections, followed by global account and transaction counts and yearly spending evolution by category, entity, or tag. Keep current-month budget and category cards off this screen.
- Expanded Stats charts open edge-to-edge in the current orientation; users can rotate the device themselves. Tapping a data point shows its month and value in an anchored tooltip.
- Prefer full-card hit targets when the card represents one edit action. Smaller icons can remain visual affordances.
- Use rounded clipping on clickable tab surfaces so ripples follow the tab shape.
- Budget category tabs reset the category list to its first item; navigation from a budget category card preserves the selected tab and may target a specific category.
- Over budget and Under budget shortcuts open the existing budget categories screen using the selected Expenses or Income tab. Summary cards and list filters compare current amounts with planned amounts for that tab (greater than for Over budget, less than for Under budget); excluded and exactly-on-budget categories are omitted. Under budget displays the sum of positive planned-minus-current differences. The filter stays active during search, tab changes, and planned-amount edits; the ordinary Categories shortcut remains unfiltered.
- Budget category lists keep navigation-bar spacing in `LazyColumn` content padding so the last card remains scrollable above the system bar.
- Scrolling screens apply the navigation-bar spacing inside the scroll, so the last card can move fully clear of the system bar.
- Put a card's button on its own full-width row when it would squeeze the text next to it, and let a title and its tabs wrap onto two lines instead of breaking words. Check layouts in Portuguese, where labels are longer.
- Budget category card taps open a detail sheet; planned-amount changes use the compact edit dialog and save immediately, and transaction navigation is an explicit action inside that sheet.
- A category's planned amount can be split into named items, separately for expenses and income. The detail sheet lists them in a nested `surfaceContainer` block under the planned amount. Its pencil opens the breakdown editor when there are items and the compact amount dialog otherwise; a single amount is never editable while items exist. The dialog offers "Split into items" only when the instance supports them.
- The breakdown editor is its own screen: plain rows without cards, a `primaryContainer` card with the calculated total, and the actions pinned above the keyboard. Moving and removing an item live in the row's menu. Show a row's errors only after its field was visited. The last item can't be removed; "Use a single amount" replaces all items with their total after a confirmation.
- Closed budgets are read-only: the category sheet shows the planned amount and its items without the edit pencil.
- Returning to the budget categories from another screen keeps the selected Expenses or Income tab. Saving a breakdown returns there, refreshes the list and shows the shared planned-amount message.
- When planned totals no longer match the items on the server, reload the budget, say that it was changed somewhere else and keep any open breakdown edits.
- The budget-details Transactions card displays the budget transaction count and a View all CTA that opens the main Transactions screen. This navigation does not apply a budget-month filter.
- Budget category transaction screens load the selected month/category/type once and filter those returned transactions locally from the top search field.
- Transaction rows in both the main and budget-category lists open the shared transaction detail bottom sheet; edit and delete actions keep the same confirmation and feedback behavior.
- Budget category transaction lists keep navigation-bar spacing in the scrollable content padding and use the selected category icon when the transaction payload does not include one.
- Keep contextual actions visible only when they are valid for the current state. For example, an open budget shows Close budget and a closed budget shows Reopen budget.
- Clear input focus and hide the soft keyboard when the navigation drawer opens.
- Selecting a main screen in the navigation drawer (Dashboard, Transactions, Budgets, Accounts or Stats) opens it at its start, even if other screens were opened on top of it, such as Goals, Categories or Entities. A drawer screen that is already open is not opened a second time (`Navigator.navigateFromDrawer`).
- Automatically focus the name field when opening the single-field entity editor.
- Disable the initiating action while its request is in progress. Keep the current content visible and show the existing generic error snackbar if the request fails.
- Disable form submit actions until all required fields are valid, while keeping ViewModel validation as a final guard.
- After a successful mutation, stay on the current screen and refetch the affected details when derived values may have changed.

### Copy

- Never use a middle dot or bullet character as a separator in any text, in any language, including text joined in code. Use a comma, words or separate sentences instead. `NoMiddleDotTest` checks this.

### Session and instance changes

- Keep passwords in memory-only form state. Restore only non-secret input such as the username after process recreation; never restore a password or place one in navigation keys/effects.
- Biometric setup uses a single-consumption, session-bound memory handoff and a parameterless route. A restored setup without that handoff returns to login. Within the live setup screen, cancellation may be retried; success, skip, or ViewModel disposal drops its password reference.
- Keep the credential-bearing settings DataStore device-local: exclude it from legacy backup, cloud backup, and device transfer. This also means theme and instance settings are configured again after a fresh restore. A missing Keystore key requires password login and fresh biometric enrollment.
- Publish shared financial balances only when the response's session generation still matches; compare and update atomically. Reject malformed login responses before showing signed-in UI.

- Changing the API instance uses the same HTTPS-origin validation as onboarding. Saving a different origin clears the session, remembered user, and biometric credentials and returns to a fresh login; saving the same origin preserves the current session.
- Sessions and biometric credentials belong to one instance origin. Previously stored biometric credentials without an origin require password login and setup again.
- Logout and session loss clear every navigation stack and its saved UI/ViewModel state. A new login must never reuse another session's financial screens or pending forms; restored private destinations are hidden until authentication is valid.
- API requests reject redirects, including login redirects, so credentials and financial request bodies cannot be forwarded to another server. Configure the instance's canonical HTTPS origin.

### Private certificate authorities

- Trust Android's system and user-installed CA stores in every build. Keep certificate-chain and hostname validation enabled; production requires HTTPS.
- For password and biometric login, report TLS handshake and peer-verification failures with the localized secure-connection message, including private CA installation guidance. Keep these errors separate from invalid credentials.
- Document certificate installation and removal in the README; Android Settings owns certificate management.

### Settings

- Offer System default, English, and Português in the app language picker. Share the preference with Android's app language settings on Android 13 and later, and refresh the current screen in place when it changes.
- Settings opens the privacy policy in the browser and shows third-party notices in the in-app Open source licenses activity.
- The Year planner switch shows only when signed in to an instance that reports the flag. Its longer explanation stays behind a show/hide action so the card stays compact.

### First-run setup

- Keep onboarding minimal: no step counter or progress bar, a vertically centered, logo-led welcome, compact theme choices with a subtle selected surface, and plain inline setup help. Subsequent screens use a back button and small wordmark above aligned headings and inputs.
- The welcome step reveals the wordmark, then its headline and supporting copy, and finally the primary action with short fade, rise, and scale motion. Reserve layout space during the reveal so content does not jump, and show the settled state in previews.

- First launch shows Welcome → color theme → API instance. Persist completion only after the public instance metadata request succeeds and the URL is saved; future launches and logout return to login without repeating setup.
- Theme selection previews phone colors and MyFin colors and saves immediately. Android versions below 12 use the MyFin palette, with an explanation on the selection screen.
- Instance setup accepts HTTPS origins with optional ports, defaults missing schemes to HTTPS, and rejects credentials, paths, queries, and fragments because current API routing uses the instance origin.
- Probe the candidate address without authentication headers or saved-host rewriting. Require MyFin API metadata, preserve the entered URL on failure, and provide the setup guide both beside the input and in the connection-error dialog.
- Offer a one-tap demo shortcut on instance setup that fills the public demo instance address. It only selects the address; the user still reviews it and confirms with the primary connect action.
- Keep setup content scrollable with a constrained reading width and system/keyboard insets; pin the primary action below it and reset scrolling when changing steps. Restore the current step and URL across recreation; an interrupted probe can be retried.

### Inputs

- Use `mfOutlinedTextFieldColors()` for every `OutlinedTextField` so text inputs share the filled `surfaceContainer` background and `outlineVariant` border used by selection fields. Focus and error states keep their contextual border colors.
- Selection fields use `labelMedium` for field labels and `bodyLarge` for values. Labels and placeholders use a muted color.

### App color theme

- Base the built-in MyFin palettes on the web app's standard themes. Use blue for primary actions, green and teal for supporting accents, white cards on a cool light canvas, and layered slate surfaces in dark mode.
- Use the Material color roles for shared components so they also respond to Android's wallpaper-derived colors when users choose Phone colors. Pair each role with its matching `on` role, and do not place `error` colors on a tinted container such as `primaryContainer`: they do not follow the wallpaper, so they clash or fade depending on the phone. Check tinted components with the wallpaper previews, as in `MonthBudgetCard`.

### Categories and color

- Category icons use the category's persisted frontend color selection. Do not derive a new color from the category name, position, or transaction data.
- Reuse the shared color-gradient mapping and `ColorGradientIcon` when displaying category colors.
- When adding category-color editing, present the existing color list rather than introducing a second color picker or color vocabulary.
- Account and category editors use the shared, card-backed `MFColorGradientPicker`; its horizontal swatches bleed to the screen edges while keeping their initial content aligned with the form fields.
- Transaction rows use a neutral `CategoryIconBadge` with a primary-tinted icon because transaction-list responses provide the category icon key but not category color data. Missing or unknown keys use the generic category icon.
- Budget-details category rows use the server-provided icon key with the existing persisted color gradient; missing or unknown keys use the generic category icon.

### Year to date and the Year planner

- Year to date opens from the calendar action in the Budgets toolbar, the yearly card on the budgets list and the year section of a budget category. It has no charts: favourite categories as tiles, then the categories with a yearly margin, then those without one, and the activity log.
- The top is one card in a surface container tone with everything centred: the year switcher, one big figure and two lines under it (what the figure is, then over how many categories with a margin), and with margins the counts below and above plan as badges. With yearly margins the figure is what is left until December over those categories (to spend, for a year to come; never red when over). Without margins it is how far the year's spending is below or above its budgets so far ("1 340 € under budget this year"), with no badges. A year to come without budgets says so and offers to create one, inside the same card.
- Favourites are full-width cards in the goal tile look (`FavoriteCategoryCard`), one per row, with no chevron (the whole card opens the category). Row one is the icon and the name (two lines at most); then this month's figure with its caption on the same baseline; then the year as plain text: what is left of what it has ("180 € left of 1 680 € in 2026", budgets plus margin when there is one) or how far it went over ("252 € over the 1 680 € for 2026"), never a negative amount left. Without a margin the year is measured against its budgets so far, and before December says so ("180 € left of 1 680 € so far"), also when the year leads a card without a budget this month ("180 € left so far"). Last, only in the current month from its eighth day, while it is within budget and less than 95% of it is spent, a pace badge: "On track" while the share spent stays within five points of the share of the month gone, "Spending fast" beyond; without a badge the card is shorter. The darker tint fills from the start with the share of this month's budget spent. A month without a budget, a past year and a year that hasn't started lead with yearly figures.
- Cards are tonal: `surfaceContainerLow` with 28 dp corners and no outline. Don't add colored side stripes to cards; show status with a short tonal pill (`AnnualChip`) next to the name instead.
- Keep text short: no explanatory sentences or legends under figures. A category's state is a pill plus one figure.
- Only favourites are cards; every other category is a row in a grouped list. Rows with a yearly margin show one note (where the surplus goes, where money comes from, or the amount per month left) and the year line ("300 € until December, with margin"), what is left of this month's budget on the right and a thin bar of this month's share spent in the category colour; without a budget this month they show what is left until December and the year's share. Rows without one show this month's spending of its budget and a pill with what is left or over ("15 € left", "22 € over", "On budget"); without a budget this month, the year's spending and status. Without any margins that group is called "Other categories".
- Tapping a category opens its own full screen (`YearCategoryScreen`, Nav3 route `YearCategory`), with a header in a solid tint of the category colour (no fill rising behind it): back, the favourite star and, with the Year planner on, the plan editor opened on that category. Below it, "Spent so far": one grouped card with bars for this week, this month and the year, each with its percentage and a dark mark for today (legend "Today" by the title). The bar is the category colour, full and amber when over (never red). The week runs Monday to Sunday but counts only its days in this month: its budget is what was left of the month's budget when the week began, spread over the days left from then, for the week's days ("62 € of 19 €"); it shows its amounts and no percentage when over or when nothing was left. It loads apart from the rest of the screen and only the week hides if it fails. Without a margin the year bar reads "2026 so far" and uses the budgets so far. A past year shows only the year bar, without a mark; a year to come, or one with nothing budgeted, hides the card; a month without a budget hides the week and the month. Then the months as a plain list, each with the month, what was spent of its budget and a figure (past months what they left or overspent, the current one on `primaryContainer`, with only its name and what is left or over ("260 € left", "230 € over"), future ones their budget) and, for categories with a margin, how the figure until December adds up. An overspent year reads as an amount over ("How we went 50 € over"), never as a negative amount left. Each month opens its budget; a month without one offers to create it, empty, after a confirmation. The year's budgets list gives each month's budget id.
- Favourites are starred only on the category screen.
- The home screen shows a "Year Plan" card (`YearPlanCard`) under the month budget: this month's favourites as tiles that scroll sideways (each about 72% of the card wide, so the next one peeks in), with what is left or over in that month, or an invitation to pick favourites. It reuses the month budget data, hides with the Year planner off, without a budget this month and while loading or after an error.
- Spending against plan uses five statuses: under plan (success), on plan within 2% (primary), over plan (warning), more than 25% over (error) and nothing planned or spent (muted). On Year to date, over plan is always amber. Yearly pace uses green, amber and red with the same roles.
- Never wrap a component that contains `BoxWithConstraints`, a lazy list or another subcomposing layout in an intrinsic size (`IntrinsicSize.Min`/`Max`); it crashes at runtime. Draw decorations with `drawBehind` instead.
- Favorite categories are stored per device, per instance and user, and are not cleared on logout.
- Mobile replaces hover tooltips with tap-to-open dialogs: month cells, alert badges and stat tiles open a `DetailDialog` with one value per line.
- Year planner information is optional on budget screens. When the Year planner is off, or the instance doesn't support it, budget screens show nothing extra and no error, and the Year to date button is hidden too. The feature is called "Year planner" (pt "Planeador anual") in every user-facing text.
- Monthly budgets never change from yearly margins or leftover destinations; editors say so and save only the yearly configuration. A version conflict reloads the latest configuration and keeps the editor open with an explanation.
- Yearly margins, what happens to each month's surplus and manual balance moves are edited in the "Plan the year" screen (`YearPlanScreen`, its own Nav3 route so it gets the app transitions and predictive back), mirroring the web dialog: a list of the categories in the plan (with totals on top and the other categories as add chips) and the detail of one category at a time. The detail has two numbered steps: the margin for the year, shown as an account that adds up to what is available, and what happens to the surplus (stays, leaves the budget, or part is sent elsewhere). Going from the list to a category detail slides in, and back (button or predictive gesture) slides it out to the list before leaving the screen.
- The margin row shows the amount with an edit pencil on its left, so amounts stay right-aligned. The pencil opens a menu with "Change amount" and "Move to another category"; moves are listed in the account until saved and can be undone.
- Negative amounts are written with a minus sign joined to the number (−765,59 €) and shown in the error colour, with words that say what happened ("Over by 765,59 €") where a positive amount would read "available".
- Category pickers use `MFSelectionField` (the searchable bottom sheet) with the category icon at full size, not a dropdown menu.
- With annual planning on, Year to date ends with an Activity card, collapsed by default: what the rules sent between categories, what left the budget and what was moved by hand, newest first, built in the app from the yearly plan (no extra endpoint). Type, category and month filters use the searchable selection sheet, and entries show 10 at a time with previous and next buttons. A field that opens to change an amount (such as the yearly margin) is focused with its value selected, so typing replaces it.
- In Portuguese, money a month did not spend is "excedente", never "sobras".

### Goals

- Goals open from the drawer, right after Budgets. The list is a two-column grid of tiles; the details screen has a tinted header; and the editor is a full screen.
- On a goal tile the name is the main text (18sp bold, up to 3 lines) at the bottom, with the caption under it. The percentage is a small pill top right; a funded goal has no percentage, and a "Done" pill with a trophy sits above its name instead.
- A goal's colour tints its tile and header: `goalColors` mixes it into `surfaceContainerLow`, and `goalFill` draws the funded share as a second, stronger tint rising from the bottom. Text, icons and badges on a tint use the goal's `content` colour, which is checked for 4.5:1 contrast (even at the caption alpha) on the tint, the fill and the neutral badge surface; very light colours get a weaker tint instead of unreadable text. Badges and pills sit on the neutral `iconBackground`, never on a colour taken from the goal. Never use `error` on a tint.
- Icons and colours are only shown as choices when the server stores them: its `Api-Version` is at least `MIN_GOAL_APPEARANCE_API_VERSION` (`data/repository/GoalRepository.kt`), or the goals it returns carry `icon_key`. On older servers the editor hides the picker and leaves both fields out of the request. Every goal then shows the "goal" icon, and its colour is taken from its id.
- The goal details header shows progress as one track with points at 25, 50, 75 and 100%. The fill stops just before the next point (`milestoneFillPosition`), so a point only looks reached once it is. One line under the track says what is left to the next milestone.
- The "goal" icon (`TrackChanges`) is only for goals. The category icon picker doesn't offer it.
- Priority is a number with −/+ buttons and one short line under it ("2nd of 5, higher goes first"). The full explanation, including the rule that the older goal goes first on the same number, opens from the info button in the field.
- The editor groups Target (amount, due date, priority) and Paid from (accounts and coverage) each in an `ElevatedCard` with its title inside, like Settings.
- The server funds every goal it returns, archived ones included, so the app loads archived goals only when it shows them (the list's "Show archived" view, or an archived goal opened from it).
- Updates always send `is_archived`, because a request without it unarchives the goal.

## Reusable Compose components

| Component | Location | Use for |
| --- | --- | --- |
| `MFLoadingOverlay` | `ui/common/GlobalLoadingOverlay.kt` | Blocking, non-destructive loading over an existing layout |
| `MFScaffoldWithBackNav` | `ui/common/MFScaffold.kt` | Screens with a consistent toolbar and back navigation, with an optional one-line subtitle for what the screen refers to |
| `MFBottomSheet` | `ui/common/MFBottomSheet.kt` | Bottom-sheet title, dismissal, and standard spacing structure |
| `TransactionDetailsBottomSheet` | `ui/transactions/details/TransactionDetailsBottomSheet.kt` | Transaction details with shared edit and delete actions |
| `MFPrimaryButton` | `ui/common/MFButton.kt` | Primary submit/save actions |
| `mfOutlinedTextFieldColors` | `ui/common/MFTextInput.kt` | Consistent container and border colors for outlined text inputs |
| `MFColorGradientPicker` | `ui/common/ColorGradientComponents.kt` | Shared card-backed, edge-to-edge gradient selection for account and category editors |
| `MFSelectionField` | `ui/common/MFSelectionField.kt` | Searchable bottom-sheet selection with optional item-leading content |
| `ColorGradientIcon` | `ui/common/ColorGradientComponents.kt` | Category/account color-gradient icon treatment |
| `CategoryIconBadge` | `ui/common/CategoryIconComponents.kt` | Category icon treatment for transaction and category rows |
| `LocalSpacing` | `ui/theme` | Consistent spacing values instead of new hard-coded spacing scales |
| `LocalLoadingState` | `ui/main/MainContract.kt` | Reporting screen loading state to the app-level blocking overlay |
| `AnnualColors`, `statusColor`, `paceColor` | `ui/budgets/year/AnnualPlanComponents.kt` | Spend status and yearly pace colors shared by every yearly view |
| `DetailDialog` | `ui/budgets/year/AnnualPlanComponents.kt` | Tap-to-open breakdown of label/value lines, used instead of hover tooltips |
| `MonthStripScroller`, `MonthTileModel` | `ui/budgets/year/AnnualPlanComponents.kt` | Sideways, edge-to-edge strip of month tiles opened on the current month |
| `MonthResults`, `YearProgressBar`, `PaceChip`, `AnnualChip` | `ui/budgets/year/AnnualPlanComponents.kt` | A category's yearly margin on budget screens: what is available until December, pace and month results; `AnnualChip` is the tonal status pill |
| `CategoryTile`, `categoryHeadline`, `FigureBadge`, `CategoryIconCircle`, `CategoryProgressBar`, `StatusChip` | `ui/budgets/year/YearCategoryComponents.kt` | Year to date: a favourite category's tinted tile and header figures, the badges at the top, and the parts of the category rows |
| `LeftBudgetSection` | `ui/budgets/year/AnnualPlanComponents.kt` | Money that left the budget in each closed month, as a month strip |
| `BudgetAnnualCard` | `ui/budgets/year/BudgetAnnualCard.kt` | Yearly plan summary tiles at the top of the budgets list |
| `AnnualRowBadge`, `AnnualRowDetails` | `ui/budgets/year/BudgetRowAnnualComponents.kt` | Alert badge on a budget category row and the year section of a budget category |
| `YearPlanContent` | `ui/budgets/year/YearPlanContent.kt` | The full-screen "Plan the year" editor: margins, surplus destinations and balance moves of a year |
| `goalColors`, `Modifier.goalFill`, `GoalIconCircle`, `GoalPill` | `ui/goals/GoalComponents.kt` | A goal's tinted surfaces, the progress fill drawn behind a tile or header, its icon on a light circle and small labels (percentage, Done, Archived) on the same neutral surface |
| `goalIconForKey`, `supportedGoalIconKeys` | `ui/common/CategoryIconComponents.kt` | Goal icons: the category icon set plus the goal-only "goal" icon |

Before creating a new component, check this list and the `ui/common` package for an existing pattern. Extend a shared component when the behavior is genuinely common; keep feature-specific layout in the feature's Content composable.

## Screen architecture

Use the existing feature structure:

1. Contract defines immutable state, events, and one-off effects.
2. ViewModel handles events, invokes use cases, and exposes state/effects.
3. Screen connects lifecycle, navigation, snackbar handling, and reusable sheets.
4. Content renders state and receives explicit callbacks for user actions.
5. Use cases call domain gateways; repositories and network data sources own API details.

For mutations, model saving state explicitly, preserve the editor on failure, and refresh the current entity after success when the screen displays computed values.

## Maintenance

- Add new reusable components to the table with their location and intended use.
- Record durable UI/UX decisions here instead of relying on a single implementation or conversation.
- Remove or revise notes when the product decision changes.
- Keep this document focused on behavior and patterns that future screens should follow.
