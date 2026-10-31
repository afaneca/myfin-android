# Android CI and releases

## Tests and merge requirements

`Android tests` runs on every PR (all destination branches), on pushes to `main`,
and through **Actions → Android tests → Run workflow**. It exposes two checks:

- **Unit tests**: `:app:testDevDebugUnitTest -PciTestSuite=unit` excludes `*UiTest`.
- **UI tests**: the same task with `-PciTestSuite=ui` includes only `*UiTest`.

UI tests are the existing Compose/Robolectric suite, including budget and CRUD
flows. They do not require an emulator, backend credentials, or Play credentials.
Name new Compose UI test classes `*UiTest` to keep them in the UI check. Running
the Gradle task without `ciTestSuite` still runs both suites locally. Reports are
kept for seven days. A failed or empty UI suite fails the check.

The **Android required tests** repository ruleset requires both check names for
`main` and `develop`, with no bypass actors. Run the workflow at least once if configuring
these checks through GitHub's selector. Workflows must be pushed before these
checks can run; existing branches also need the new workflow and Gradle options.

## One-time credentials

Create these in **Settings → Secrets and variables → Actions → Repository secrets**.
Do not put credentials in tracked files or paste them into issues or chat.

| Secret | Value and source |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64 of the existing Play upload keystore (`.jks` or `.keystore`). Use the key already accepted for this app in Play Console. |
| `ANDROID_KEYSTORE_PASSWORD` | That keystore's store password. |
| `ANDROID_KEY_ALIAS` | The upload key's alias inside the keystore. |
| `ANDROID_KEY_PASSWORD` | The private key password (sometimes the same as the store password). |
| `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` | Entire downloaded Google Cloud service-account JSON key, including its braces. |

To encode a keystore on Windows, use this in PowerShell and paste the clipboard
directly into the secret field; replace the placeholder with your existing file:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path '<existing-keystore.jks>'))) | Set-Clipboard
```

On Linux: `base64 -w 0 <existing-keystore.jks>` (copy directly into GitHub).
Find the alias in your existing Android Studio signing configuration or use
`keytool -list -keystore <existing-keystore.jks>`; it prompts for the password.
Existing local `android/keystore.properties` continues to work. Do not generate
a replacement key just to set up CI. The Play Console **App integrity** page
shows the accepted upload and app-signing certificate fingerprints, not private keys.

If your Play upload key differs from the key used for existing GitHub/IzzyOnDroid
APKs, also create these four secrets for the **existing APK signing key**:
`ANDROID_APK_KEYSTORE_BASE64`, `ANDROID_APK_KEYSTORE_PASSWORD`,
`ANDROID_APK_KEY_ALIAS`, and `ANDROID_APK_KEY_PASSWORD`. Set all four together.
Without overrides, APKs use the Play upload keystore. An APK signed with a
different certificate cannot update an existing installation; Play App Signing
may use a different certificate from the upload key.

For the Play JSON key:

1. In Google Cloud Console, select/create a project and enable **Google Play Android Developer API**.
2. Under **IAM & Admin → Service Accounts**, create a service account for releases.
   No broad Google Cloud project role is needed for Play publishing.
3. Open the service account's **Keys → Add key → Create new key → JSON**.
   Store the downloaded JSON in `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON`.
4. In Play Console **Users and permissions**, invite the service account email.
   Grant access to **MyFin** with permissions to view app information,
   release to testing tracks, and release to production/use Play App Signing.
   Complete any outstanding app declarations in Play Console.
5. Enable **managed publishing** in Play Console's Publishing overview if you
   want to manually publish after Google's production approval. Without it,
   approved production changes may go live automatically.

The app must already exist in Play Console. These workflows use application ID
`com.afaneca.myfin`. No GitHub personal access token secret is needed; Actions
provides `GITHUB_TOKEN` automatically.

Environments **play-internal** and **play-production** restrict release operations
to workflows dispatched from `main`. Add required reviewers if desired; a sole
maintainer must leave self-review enabled. Repository secrets work for both.
If using environment secrets instead, put signing secrets in `play-internal`
and the Play JSON key in both environments.

## Prepare an internal release and draft APK assets

Merge the workflow setup into `main` first. For **Actions → Android release → Run workflow**:

1. Select branch **main** and operation **internal**.
2. Enter the exact draft release tag created by Release Drafter, e.g. `3.0.0`.
   Rename the draft tag first if its suggested version differs from the app release.
3. Enter a version code greater than every code already uploaded to Google Play.
   The workflow sets the AAB/APK version name from the tag and version code from
   this input without editing the committed Gradle defaults.
4. Optionally enter an open PR number targeting `main`. Only trusted PRs from
   this repository are accepted; inspect all changes before dispatching because
   that code executes while signing credentials are available. Update the PR
   with `main` and wait for both checks to pass. With no PR, the workflow builds
   the `main` commit selected by the dispatch and requires its tests to have passed.

The workflow builds a signed Play AAB and signed `armeabi-v7a`, `arm64-v8a`,
`x86`, `x86_64`, and universal APKs. It uploads the AAB to internal testing,
pins the GitHub tag to the source commit, and attaches APKs plus
`android-release.json` (source commit, version, run ID, checksums) to the existing
draft. It leaves the draft unpublished and preserves Release Drafter's notes.
The APK size depends on the current app's native dependencies; no fixed size
reduction is guaranteed. The Play AAB remains independent of standalone APK splits.

Treat a prepared draft/tag as frozen. Release Drafter pauses updates while a draft
has `android-release.json`, preserving its version and notes until publication.
It resumes on its next normal event after publication. Further code changes require a new
draft/tag and Play version code. If upload succeeds but attaching assets fails,
rerun the failed job against the same source; an existing Play bundle is reused
only when its SHA-256 matches. A partially attached draft needs its incomplete
Android assets removed before retrying. Never change an already published tag.

## Submit the tested build for production review

Test the internal release, merge the exact PR, then dispatch from **main** with
operation **production-review**, the same release tag and the same version code.
Leave the PR number empty. Production promotion downloads the build manifest,
verifies the tag and merged content, confirms that exact version is active in
internal testing, and submits it to production without rebuilding or reuploading.
Squash/rebase merges are accepted only when the merged tree matches the tested
source; otherwise prepare a new version from `main` and test it first.

This requests a full production release after review. Use managed publishing
to hold it for a final manual publish. Publishing the GitHub draft remains a
separate manual action. Both Play stages refuse to cancel an existing Google
review; finish or resolve that review in Play Console first. Play API commits
can also submit other pending app changes, so inspect Publishing overview.

Standard hosted runners are free for this public repository. Keep Actions
artifact retention short and use GitHub Release assets for permanent downloads.

References: [Play API setup](https://developers.google.com/android-publisher/getting_started),
[managed publishing](https://support.google.com/googleplay/android-developer/answer/9859654),
[ABI splits](https://developer.android.com/build/configure-apk-splits).
