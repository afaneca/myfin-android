# Android CI and releases

## Branches

The repository uses GitHub flow. `main` is the only long-lived branch: branch off
it, open a PR back to it, and merge once the checks pass. Merging to `main` does
not release anything. Releases are started manually from `main`, as described below.

PRs are labelled from their branch name or title, and Release Drafter uses those
labels to group the draft notes and suggest the next version. Add `skip-changelog`
to leave a PR out of the notes.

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
`main`, with no bypass actors. PR branches must be up to date with `main` before
merging. Run the workflow at least once if configuring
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

For Google Play authentication, use GitHub OIDC and Workload Identity Federation
through a service account. Do not create a service-account JSON private key.

1. In Google Cloud Console, select/create a project. Enable **Google Play Android
   Developer API**, **IAM API**, **IAM Service Account Credentials API**, and
   **Security Token Service API**.
2. Under **IAM & Admin → Service Accounts**, create a service account for releases.
   No broad Google Cloud project role is needed for Play publishing.
3. In Play Console **Users and permissions**, invite the service account email.
   Grant access to **MyFin** with permissions to view app information,
   release to testing tracks, and release to production/use Play App Signing.
   Complete any outstanding app declarations in Play Console.
4. Under **IAM & Admin → Workload Identity Federation**, create a workload pool
   (for example `github-actions`) and an OpenID Connect provider (`github`).
   Use issuer `https://token.actions.githubusercontent.com` and the default audience.
5. Map `google.subject` to `assertion.sub` and `attribute.repository_id` to
   `assertion.repository_id`. Restrict the provider with an attribute condition
   matching the numeric GitHub repository owner ID, numeric repository ID,
   `assertion.ref == 'refs/heads/main'`,
   `assertion.event_name == 'workflow_dispatch'`, and
   `assertion.workflow_ref == 'OWNER/REPOSITORY/.github/workflows/android-release.yml@refs/heads/main'`.
   Substitute the actual owner/repository. Numeric IDs prevent a renamed or
   recreated repository from acquiring the original trust.
6. Grant the pool access using **Service Account impersonation** for the release
   service account. Restrict matching identities to `attribute.repository_id`
   equal to the repository's numeric ID. The required service-account role is
   **Workload Identity User** (`roles/iam.workloadIdentityUser`).
7. Under GitHub **Settings → Secrets and variables → Actions → Variables**,
   create the two repository variables below. These identifiers are not secrets.
8. Enable **managed publishing** in Play Console's Publishing overview if you
   want to manually publish after Google's production approval. Without it,
   approved production changes may go live automatically.

| Variable | Value |
| --- | --- |
| `GCP_WORKLOAD_IDENTITY_PROVIDER` | Full provider resource name: `projects/PROJECT_NUMBER/locations/global/workloadIdentityPools/POOL_ID/providers/PROVIDER_ID`. Use the numeric project number, not its project ID. |
| `GCP_SERVICE_ACCOUNT` | Release service-account email. |

The release jobs grant `id-token: write` and use the pinned
`google-github-actions/auth` action immediately before Play access, after the
build finishes. The Python client loads its generated external-account credential
file and requests the `androidpublisher` OAuth scope. Long-lived private-key
credentials are not accepted. The auth action cleans up its temporary credentials
file; `gha-creds-*.json` is also ignored by Git.

The app must already exist in Play Console. These workflows use application ID
`com.afaneca.myfin`. No GitHub personal access token secret is needed; Actions
provides `GITHUB_TOKEN` automatically.

Environments **play-internal** and **play-production** restrict release operations
to workflows dispatched from `main`. Configure a required reviewer on
**play-production** so promotion waits for approval. Leave **Prevent self-review**
off if the same maintainer starts and approves the run. Repository secrets work for both.
If using environment secrets instead, put signing secrets in `play-internal`.
If using environment variables instead of repository variables, put both Google
variables in both environments. Environment values override repository values.

## Verify federated access without publishing

Once this workflow is merged into `main`, open **Actions → Android release →
Run workflow**, choose branch **main** and operation **verify-auth**. Leave the
release tag and PR number empty. The workflow checks both release
environments sequentially. The production environment check also waits for approval.
It authenticates, opens a temporary Play edit, reads
tracks, and deletes the edit without committing. It does not upload a build or
change release assignments. Opening an edit invalidates another active edit for
the same service account, so avoid other Play automation using that account while
running the check. The shared workflow concurrency group serializes these jobs
against normal release operations.

This verifies federation and Play track access, but cannot prove production-release
permissions or other publishing prerequisites without a real release. Inspect
the failed auth or Play step if setup is incomplete. Google IAM changes can take
several minutes to propagate.

## Prepare an internal release and draft APK assets

Merge the workflow setup into `main` first. For **Actions → Android release → Run workflow**:

1. Select branch **main** and operation **release**. Choose **internal** to upload
   a test build without queuing a production job.
2. Enter the exact draft release tag created by Release Drafter, e.g. `3.0.0`.
   Rename the draft tag first if its suggested version differs from the app release.
3. The version name and code come from `android/app/build.gradle.kts`
   (`versionMajor`, `versionMinor`, `versionPatch`, `versionBuild`), so the
   published APKs can be rebuilt reproducibly from the tag (IzzyOnDroid checks
   this). The workflow refuses to release if the tag differs from that
   `versionName`. Bump the version in a PR before preparing the release.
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

Treat a pinned draft/tag as frozen. Release Drafter pauses updates when a draft
targets an exact commit or has `android-release.json`, preserving its version and
notes until publication.
It resumes on its next normal event after publication. Further code changes require a new
draft/tag and version (bump `versionPatch`, or `versionBuild` for a rebuild of
the same version). If upload succeeds but attaching assets fails, retry using
the same draft tag. The workflow can reuse a pinned
draft source that is on main, even if main has advanced. It reuses an existing
Play bundle only when its SHA-256 matches. A partially attached draft needs its incomplete
Android assets removed before retrying. Never change an already published tag.

## Submit the tested build for production review

The **release** run waits for approval after the internal upload and draft assets
succeed. Test the build and merge the exact PR if you supplied one. In the same
GitHub Actions run, click **Review deployments**, select **play-production**, and
click **Approve and deploy**. The waiting run holds the Play release concurrency
group. Cancel or reject it if you need to prepare a different version.

For a build prepared with **internal**, or if the original run is no longer waiting,
dispatch **production-review** from **main** with the same tag.
Leave the PR number empty and approve the production job in that run.

Production downloads the build manifest, verifies the tag and merged content,
confirms that exact version is active in internal testing, and submits it to
production without rebuilding or reuploading.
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
[GitHub federation authentication](https://github.com/google-github-actions/auth),
[Google federation setup](https://docs.cloud.google.com/iam/docs/workload-identity-federation-with-deployment-pipelines),
[managed publishing](https://support.google.com/googleplay/android-developer/answer/9859654),
[ABI splits](https://developer.android.com/build/configure-apk-splits).
