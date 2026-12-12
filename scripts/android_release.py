"""Trusted release orchestration using GitHub OIDC and Google federation."""

import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys

PACKAGE = "com.afaneca.myfin"
MANIFEST = "android-release.json"
CHECKS = {"Unit tests", "UI tests"}
ABIS = {"armeabi-v7a", "arm64-v8a", "x86", "x86_64", "universal"}
PLAY_SCOPE = "https://www.googleapis.com/auth/androidpublisher"
PLAY_EDITS = f"https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PACKAGE}/edits"


def require(condition, message):
    if not condition:
        raise ValueError(message)


def gh(*args):
    return subprocess.check_output(["gh", *args], text=True)


def api(endpoint, *args):
    return json.loads(gh("api", f"repos/{os.environ['GH_REPO']}/{endpoint}", *args))


def release_tag():
    tag = os.environ["RELEASE_TAG"]
    require(re.fullmatch(r"v?\d+\.\d+\.\d+", tag), "Release tag must be X.Y.Z or vX.Y.Z")
    return tag


def prepared_code():
    """Version code recorded by stage (or downloaded by verify-production)."""
    return json.loads((Path("release-assets") / MANIFEST).read_text())["versionCode"]


def release(tag):
    data = json.loads(gh("release", "view", tag, "--json",
                         "apiUrl,isDraft,tagName,assets,targetCommitish"))
    # CLI `id` is a GraphQL ID; REST mutations need the numeric ID in apiUrl.
    data["databaseId"] = int(data["apiUrl"].rsplit("/", 1)[-1])
    return data


def checked_commit(sha, fallback_sha=None):
    runs = api(f"commits/{sha}/check-runs?per_page=100&filter=latest")["check_runs"]
    # GitHub prefers merge-commit checks when present, otherwise PR head checks.
    if fallback_sha and not any(run["name"] in CHECKS and run["app"]["slug"] == "github-actions" for run in runs):
        runs = api(f"commits/{fallback_sha}/check-runs?per_page=100&filter=latest")["check_runs"]
    passed = {run["name"] for run in runs
              if run["app"]["slug"] == "github-actions"
              and run["status"] == "completed" and run["conclusion"] == "success"}
    require(CHECKS <= passed, "Both Unit tests and UI tests must pass on the selected source")


def resolve():
    tag = release_tag()
    draft = release(tag)
    require(draft["isDraft"], "Internal builds require an existing draft release")
    require(not any(a["name"] == MANIFEST or a["name"].endswith(".apk") for a in draft["assets"]),
            "Draft already has Android artifacts; use a new draft/version instead of replacing a tested build")
    number = os.environ.get("PR_NUMBER", "")
    if number:
        require(number.isdigit(), "PR number must be numeric")
        pr = api(f"pulls/{number}")
        require(pr["state"] == "open" and pr["base"]["ref"] == "main", "PR must be open and target main")
        require(pr["head"]["repo"]["full_name"] == os.environ["GH_REPO"], "Fork PRs cannot access signing credentials")
        sha = pr["head"]["sha"]
        require(api(f"compare/main...{sha}")["behind_by"] == 0, "Update the PR with main before preparing a release")
        require(pr.get("merge_commit_sha") and pr.get("mergeable") is True,
                "PR must be mergeable; wait for GitHub to finish computing the merge commit")
        checked_commit(pr["merge_commit_sha"], fallback_sha=sha)
    else:
        sha = os.environ["GITHUB_SHA"]
    # A previous attempt may have pinned the draft and tag before attaching its assets.
    refs = api("git/matching-refs/tags/" + tag)
    if any(ref["ref"] == f"refs/tags/{tag}" for ref in refs):
        tagged_sha = api(f"commits/{tag}")["sha"]
        if not number and tagged_sha != sha and draft["targetCommitish"] == tagged_sha:
            require(is_on_main(tagged_sha), "Pinned release source is not on main")
            sha = tagged_sha
        require(tagged_sha == sha, "Existing release tag points to a different commit")
    if not number:
        checked_commit(sha)
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
        output.write(f"sha={sha}\n")
    print(f"Validated source {sha} for draft {tag}")


def digest(file):
    return hashlib.sha256(Path(file).read_bytes()).hexdigest()


def stage():
    tag = release_tag()
    output = Path("release-assets")
    output.mkdir(exist_ok=True)
    metadata = json.loads(Path("source/android/app/build/outputs/apk/prod/release/output-metadata.json").read_text())
    # The version comes from build.gradle.kts, so anyone can rebuild the tag reproducibly.
    code = metadata["elements"][0]["versionCode"]
    found = set()
    for element in metadata["elements"]:
        require(element["versionName"] == tag.removeprefix("v"),
                f"Release tag {tag} does not match versionName {element['versionName']} in build.gradle.kts")
        require(element["versionCode"] == code, "Built APKs have different version codes")
        filters = element["filters"]
        abi = next((f["value"] for f in filters if f["filterType"] == "ABI"), "universal")
        require(abi in ABIS and abi not in found, "Unexpected or duplicate APK ABI")
        found.add(abi)
        shutil.copyfile(Path("source/android/app/build/outputs/apk/prod/release") / element["outputFile"],
                        output / f"myfin-{tag}-{abi}.apk")
    require(found == ABIS, "Expected four ABI APKs and a universal APK")
    bundles = list(Path("source/android/app/build/outputs/bundle/prodRelease").glob("*.aab"))
    require(len(bundles) == 1, "Expected exactly one Play bundle")
    shutil.copyfile(bundles[0], "release.aab")
    manifest = {"packageName": PACKAGE, "tag": tag, "versionCode": code,
                "sourceSha": os.environ["SOURCE_SHA"], "prNumber": os.environ.get("PR_NUMBER", ""),
                "runId": os.environ["GITHUB_RUN_ID"], "bundleSha256": digest("release.aab"),
                "apks": {p.name: digest(p) for p in sorted(output.glob("*.apk"))}}
    (output / MANIFEST).write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")


def attach():
    tag = release_tag()
    draft = release(tag)
    require(draft["isDraft"], "Release was published during the build; refusing to modify it")
    manifest = json.loads((Path("release-assets") / MANIFEST).read_text())
    refs = api("git/matching-refs/tags/" + tag)
    if any(ref["ref"] == f"refs/tags/{tag}" for ref in refs):
        require(api(f"commits/{tag}")["sha"] == manifest["sourceSha"], "Release tag moved during the build")
    else:
        api("git/refs", "--method", "POST", "-f", f"ref=refs/tags/{tag}",
            "-f", f"sha={manifest['sourceSha']}")
    # GitHub assigns a placeholder tag when this update omits tag_name.
    updated = api(f"releases/{draft['databaseId']}", "--method", "PATCH",
                  "-f", f"tag_name={tag}", "-f", f"target_commitish={manifest['sourceSha']}")
    require(updated["draft"] and updated["tag_name"] == tag, "GitHub did not preserve the draft release tag")
    # No --clobber: a tested release is never silently replaced.
    gh("release", "upload", tag, *(str(p) for p in sorted(Path("release-assets").iterdir())))
    print(f"Attached signed APKs and provenance to draft {tag}")


def is_on_main(sha):
    return api(f"compare/{sha}...main")["status"] in {"ahead", "identical"}


def verify_production():
    tag = release_tag()
    Path("release-assets").mkdir(exist_ok=True)
    try:
        gh("release", "download", tag, "--pattern", MANIFEST, "--dir", "release-assets")
    except subprocess.CalledProcessError as error:
        raise ValueError(f"Could not download {MANIFEST} for release {tag}. "
                         f"Check the exact tag and confirm the internal stage succeeded.") from error
    manifest = json.loads((Path("release-assets") / MANIFEST).read_text())
    code = manifest["versionCode"]
    require(manifest["packageName"] == PACKAGE and manifest["tag"] == tag,
            "Requested tag must match the prepared internal release")
    sha = manifest["sourceSha"]
    require(api(f"commits/{tag}")["sha"] == sha, "Release tag must identify the prepared source commit")
    if not is_on_main(sha):
        number = manifest.get("prNumber")
        require(number and str(number).isdigit(), "Release source has not been merged into main")
        pr = api(f"pulls/{number}")
        require(pr["merged"] and pr["base"]["ref"] == "main" and pr["head"]["sha"] == sha,
                "The exact tested PR head must have been merged into main")
        merged = pr["merge_commit_sha"]
        require(is_on_main(merged), "PR merge commit is not on main")
        require(api(f"commits/{merged}")["commit"]["tree"]["sha"] == api(f"commits/{sha}")["commit"]["tree"]["sha"],
                "Merged content differs from the tested build; prepare a new release from main")
    print(f"Verified version {code} from {sha} is merged into main")


def promote(session, base, code):
    track = session.get(f"{base}/tracks/internal")
    track.raise_for_status()
    versions = {v for r in track.json().get("releases", []) if r["status"] == "completed"
                for v in r.get("versionCodes", [])}
    require(str(code) in versions, "Requested version is not a completed internal-testing release")
    response = session.put(f"{base}/tracks/production", json={"releases": [
        {"name": os.environ["RELEASE_TAG"], "versionCodes": [str(code)], "status": "completed"}]})
    response.raise_for_status()


def play_session():
    from google.auth import default
    from google.auth.transport.requests import AuthorizedSession

    credential_file = os.environ.get("GOOGLE_APPLICATION_CREDENTIALS")
    require(credential_file, "Run the Google federation authentication step first")
    config = json.loads(Path(credential_file).read_text(encoding="utf-8"))
    require(config.get("type") == "external_account" and config.get("service_account_impersonation_url"),
            "Google Play requires federated credentials with service-account impersonation")
    credentials, _ = default(scopes=[PLAY_SCOPE])
    return AuthorizedSession(credentials)


def verify_auth():
    with play_session() as session:
        # Tracks can only be read through an edit. Delete this temporary edit;
        # never commit it or change track assignments during authentication checks.
        response = session.post(PLAY_EDITS, json={})
        response.raise_for_status()
        base = f"{PLAY_EDITS}/{response.json()['id']}"
        try:
            response = session.get(f"{base}/tracks")
            response.raise_for_status()
            print(f"Federated authentication and Play track access verified for {PACKAGE}")
        finally:
            response = session.delete(base)
            response.raise_for_status()


def play(operation):
    code = prepared_code()
    with play_session() as session:
        response = session.post(PLAY_EDITS, json={})
        response.raise_for_status()
        base = f"{PLAY_EDITS}/{response.json()['id']}"
        if operation == "internal":
            response = session.get(f"{base}/bundles")
            response.raise_for_status()
            existing = next((b for b in response.json().get("bundles", []) if b["versionCode"] == code), None)
            if existing:
                require(existing["sha256"] == digest("release.aab"), "Version code already belongs to a different bundle")
            else:
                upload = base.replace("googleapis.com/", "googleapis.com/upload/", 1)
                with open("release.aab", "rb") as bundle:
                    response = session.post(f"{upload}/bundles?uploadType=media", data=bundle,
                                            headers={"Content-Type": "application/octet-stream"}, timeout=600)
                response.raise_for_status()
                require(response.json()["versionCode"] == code, "Uploaded bundle has an unexpected version code")
            response = session.put(f"{base}/tracks/internal", json={"releases": [
                {"name": os.environ["RELEASE_TAG"], "versionCodes": [str(code)], "status": "completed"}]})
            response.raise_for_status()
        else:
            promote(session, base, code)
        response = session.post(f"{base}:commit", params={"changesInReviewBehavior": "ERROR_IF_IN_REVIEW"})
        response.raise_for_status()
    print(f"Submitted version {code} to {operation}")


if __name__ == "__main__":
    commands = {"resolve": resolve, "stage": stage, "attach": attach,
                "verify-auth": verify_auth,
                "verify-production": verify_production,
                "internal": lambda: play("internal"), "production": lambda: play("production")}
    try:
        commands[sys.argv[1]]()
    except Exception as error:
        # Do not log HTTP responses or service-account data in this public repository.
        if isinstance(error, ValueError):
            print(f"Release refused: {error}", file=sys.stderr)
        else:
            status = getattr(getattr(error, "response", None), "status_code", "unavailable")
            print(f"Release failed ({type(error).__name__}, HTTP {status}); inspect the relevant console for details", file=sys.stderr)
        sys.exit(1)
