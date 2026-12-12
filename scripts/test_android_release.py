"""Offline checks for release validation and exact-version promotion."""

import json
import re
import os
import sys
from pathlib import Path
import tempfile
import unittest
from unittest.mock import MagicMock, Mock, patch

import android_release as release


class ReleaseTests(unittest.TestCase):
    def setUp(self):
        self.env = patch.dict(os.environ, {"RELEASE_TAG": "3.0.0",
                                          "GH_REPO": "owner/repo", "PR_NUMBER": ""})
        self.env.start()
        self.addCleanup(self.env.stop)

    def test_federated_credentials_request_the_play_scope(self):
        auth = Mock()
        auth.default.return_value = ("federated-credentials", None)
        transport = Mock()
        with tempfile.TemporaryDirectory() as directory:
            config = Path(directory, "credentials.json")
            config.write_text(json.dumps({"type": "external_account",
                                          "service_account_impersonation_url": "https://example.invalid/impersonate"}))
            with patch.dict(os.environ, {"GOOGLE_APPLICATION_CREDENTIALS": str(config)}), patch.dict(
                sys.modules, {"google.auth": auth, "google.auth.transport.requests": transport}
            ):
                self.assertIs(release.play_session(), transport.AuthorizedSession.return_value)
        auth.default.assert_called_once_with(scopes=[release.PLAY_SCOPE])
        transport.AuthorizedSession.assert_called_once_with("federated-credentials")

    def test_credentials_require_federation_and_impersonation(self):
        auth = Mock()
        transport = Mock()
        with tempfile.TemporaryDirectory() as directory:
            config = Path(directory, "credentials.json")
            for value in ({"type": "service_account"}, {"type": "external_account"}):
                config.write_text(json.dumps(value))
                with patch.dict(os.environ, {"GOOGLE_APPLICATION_CREDENTIALS": str(config)}), patch.dict(
                    sys.modules, {"google.auth": auth, "google.auth.transport.requests": transport}
                ), self.assertRaises(ValueError):
                    release.play_session()
        auth.default.assert_not_called()

    def test_auth_check_only_reads_tracks_and_deletes_temporary_edit(self):
        session = MagicMock()
        session.__enter__.return_value = session
        session.post.return_value.json.return_value = {"id": "temporary-edit"}
        with patch.object(release, "play_session", return_value=session):
            release.verify_auth()
        session.post.assert_called_once_with(release.PLAY_EDITS, json={})
        session.get.assert_called_once_with(f"{release.PLAY_EDITS}/temporary-edit/tracks")
        session.delete.assert_called_once_with(f"{release.PLAY_EDITS}/temporary-edit")
        session.put.assert_not_called()

    def test_auth_check_cleans_up_when_track_access_fails(self):
        session = MagicMock()
        session.__enter__.return_value = session
        session.post.return_value.json.return_value = {"id": "temporary-edit"}
        session.get.return_value.raise_for_status.side_effect = RuntimeError("Track access denied")
        with patch.object(release, "play_session", return_value=session), self.assertRaises(RuntimeError):
            release.verify_auth()
        session.delete.assert_called_once_with(f"{release.PLAY_EDITS}/temporary-edit")
        session.post.assert_called_once_with(release.PLAY_EDITS, json={})

    def test_release_tag_rejects_invalid_values(self):
        for value in ("3.0", "3.0.0-beta", "1; echo bad", ""):
            with self.subTest(value=value), patch.dict(os.environ, {"RELEASE_TAG": value}):
                with self.assertRaises(ValueError):
                    release.release_tag()

    @patch.object(release, "gh")
    def test_release_uses_supported_cli_fields_and_numeric_rest_id(self, gh):
        gh.return_value = json.dumps({"apiUrl": "https://api.github.com/repos/owner/repo/releases/123",
                                      "isDraft": True, "assets": []})
        self.assertEqual(release.release("3.0.0")["databaseId"], 123)
        gh.assert_called_once_with("release", "view", "3.0.0", "--json",
                                   "apiUrl,isDraft,tagName,assets,targetCommitish")

    @patch.object(release, "api")
    def test_pr_can_use_head_checks_when_merge_checks_are_absent(self, api):
        api.side_effect = [{"check_runs": []}, {"check_runs": [
            {"name": name, "app": {"slug": "github-actions"}, "status": "completed", "conclusion": "success"}
            for name in release.CHECKS]}]
        release.checked_commit("merge-sha", fallback_sha="head-sha")
        self.assertEqual(api.call_args_list[1].args[0], "commits/head-sha/check-runs?per_page=100&filter=latest")

    @patch.object(release, "api")
    def test_failed_merge_check_cannot_be_bypassed_with_head_checks(self, api):
        api.return_value = {"check_runs": [
            {"name": "UI tests", "app": {"slug": "github-actions"}, "status": "completed", "conclusion": "failure"}]}
        with self.assertRaises(ValueError):
            release.checked_commit("merge-sha", fallback_sha="head-sha")
        api.assert_called_once()

    @patch.object(release, "api")
    def test_both_checks_must_succeed_from_github_actions(self, api):
        api.return_value = {"check_runs": [
            {"name": name, "app": {"slug": "github-actions"}, "status": "completed", "conclusion": "success"}
            for name in release.CHECKS]}
        release.checked_commit("sha")
        api.return_value["check_runs"][0]["conclusion"] = "skipped"
        with self.assertRaises(ValueError):
            release.checked_commit("sha")
        api.return_value["check_runs"][0].update(conclusion="success", app={"slug": "another-app"})
        with self.assertRaises(ValueError):
            release.checked_commit("sha")

    @patch.object(release, "release")
    @patch.object(release, "api")
    def test_fork_pr_cannot_reach_signing(self, api, draft):
        draft.return_value = {"isDraft": True, "assets": []}
        api.return_value = {"state": "open", "base": {"ref": "main"},
                            "head": {"repo": {"full_name": "fork/repo"}}}
        with patch.dict(os.environ, {"PR_NUMBER": "12"}), self.assertRaises(ValueError):
            release.resolve()

    @patch.object(release, "release")
    @patch.object(release, "api")
    def test_pr_waits_until_github_has_computed_mergeability(self, api, draft):
        draft.return_value = {"isDraft": True, "assets": []}
        api.side_effect = [{"state": "open", "base": {"ref": "main"},
                            "head": {"sha": "head-sha", "repo": {"full_name": "owner/repo"}},
                            "merge_commit_sha": "old-merge-sha", "mergeable": None}, {"behind_by": 0}]
        with patch.dict(os.environ, {"PR_NUMBER": "12"}), self.assertRaises(ValueError):
            release.resolve()
        self.assertEqual(api.call_count, 2)

    @patch.object(release, "release")
    def test_prepared_draft_cannot_be_overwritten(self, draft):
        draft.return_value = {"isDraft": True, "assets": [{"name": release.MANIFEST}]}
        with self.assertRaises(ValueError):
            release.resolve()

    def test_promote_uses_exact_internal_version_without_uploading(self):
        session = Mock()
        session.get.return_value.json.return_value = {"releases": [
            {"status": "completed", "versionCodes": ["30000", "30001"]}]}
        release.promote(session, "https://play/edits/1", 30001)
        session.put.assert_called_once_with("https://play/edits/1/tracks/production", json={"releases": [
            {"name": "3.0.0", "versionCodes": ["30001"], "status": "completed"}]})
        session.post.assert_not_called()

    def test_promote_refuses_missing_or_draft_internal_version(self):
        for releases in ([], [{"status": "draft", "versionCodes": ["30001"]}],
                         [{"status": "completed", "versionCodes": ["30000"]}]):
            session = Mock()
            session.get.return_value.json.return_value = {"releases": releases}
            with self.assertRaises(ValueError):
                release.promote(session, "https://play/edits/1", 30001)
            session.put.assert_not_called()

    def write_build_outputs(self, version_name="3.0.0", version_code=30001):
        apk_dir = Path("source/android/app/build/outputs/apk/prod/release")
        apk_dir.mkdir(parents=True)
        elements = []
        for abi in sorted(release.ABIS):
            name = f"app-{abi}.apk"
            (apk_dir / name).write_bytes(abi.encode())
            elements.append({"outputFile": name, "versionCode": version_code, "versionName": version_name,
                             "filters": [] if abi == "universal" else [{"filterType": "ABI", "value": abi}]})
        (apk_dir / "output-metadata.json").write_text(json.dumps({"elements": elements}))
        bundle = Path("source/android/app/build/outputs/bundle/prodRelease/app.aab")
        bundle.parent.mkdir(parents=True)
        bundle.write_bytes(b"bundle")
        return bundle

    def test_stage_records_all_abis_and_gradle_version_code(self):
        with tempfile.TemporaryDirectory() as directory:
            previous = Path.cwd()
            try:
                os.chdir(directory)
                bundle = self.write_build_outputs()
                with patch.dict(os.environ, {"SOURCE_SHA": "source", "GITHUB_RUN_ID": "123"}):
                    release.stage()
                manifest = json.loads(Path("release-assets", release.MANIFEST).read_text())
                self.assertEqual(manifest["sourceSha"], "source")
                self.assertEqual(manifest["versionCode"], 30001)
                self.assertEqual(release.prepared_code(), 30001)
                self.assertEqual(len(manifest["apks"]), 5)
                self.assertEqual(manifest["bundleSha256"], release.digest(bundle))
            finally:
                os.chdir(previous)

    def test_stage_refuses_tag_that_differs_from_gradle_version(self):
        with tempfile.TemporaryDirectory() as directory:
            previous = Path.cwd()
            try:
                os.chdir(directory)
                self.write_build_outputs(version_name="3.0.1")
                with patch.dict(os.environ, {"SOURCE_SHA": "source", "GITHUB_RUN_ID": "123"}), \
                        self.assertRaises(ValueError):
                    release.stage()
            finally:
                os.chdir(previous)

    @patch.object(release, "gh")
    @patch.object(release, "api")
    def test_production_refuses_unmerged_pr(self, api, gh):
        with tempfile.TemporaryDirectory() as directory:
            previous = Path.cwd()
            try:
                os.chdir(directory)
                Path("release-assets").mkdir()
                Path("release-assets", release.MANIFEST).write_text(json.dumps({
                    "packageName": release.PACKAGE, "tag": "3.0.0", "versionCode": 30001,
                    "sourceSha": "source", "prNumber": "12"}))
                api.side_effect = [{"sha": "source"}, {"status": "diverged"},
                                   {"merged": False}]
                with self.assertRaises(ValueError):
                    release.verify_production()
            finally:
                os.chdir(previous)


class WorkflowSecurityTests(unittest.TestCase):
    def test_external_actions_are_pinned_to_full_commit_ids(self):
        workflows = Path(__file__).resolve().parents[1] / ".github" / "workflows"
        found = 0
        for workflow in workflows.glob("*.yml"):
            for action in re.findall(r"(?m)^\s*(?:-\s*)?uses:\s*(\S+)", workflow.read_text()):
                if action.startswith("./"):
                    continue
                with self.subTest(workflow=workflow.name, action=action):
                    self.assertRegex(action, r"^[^@]+@[0-9a-f]{40}$")
                found += 1
        self.assertGreater(found, 0)


if __name__ == "__main__":
    unittest.main()
