"""Offline checks for release validation and exact-version promotion."""

import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import Mock, patch

import android_release as release


class ReleaseTests(unittest.TestCase):
    def setUp(self):
        self.env = patch.dict(os.environ, {"RELEASE_TAG": "3.0.0", "VERSION_CODE": "30001",
                                          "GH_REPO": "owner/repo", "PR_NUMBER": ""})
        self.env.start()
        self.addCleanup(self.env.stop)

    def test_inputs_reject_invalid_versions(self):
        for value in ("0", "-1", "1; echo bad", "2100000001", "01"):
            with self.subTest(value=value), patch.dict(os.environ, {"VERSION_CODE": value}):
                with self.assertRaises(ValueError):
                    release.inputs()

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

    def test_stage_records_all_abis_and_exact_build_provenance(self):
        with tempfile.TemporaryDirectory() as directory:
            previous = Path.cwd()
            try:
                os.chdir(directory)
                apk_dir = Path("source/android/app/build/outputs/apk/prod/release")
                apk_dir.mkdir(parents=True)
                elements = []
                for abi in sorted(release.ABIS):
                    name = f"app-{abi}.apk"
                    (apk_dir / name).write_bytes(abi.encode())
                    elements.append({"outputFile": name, "versionCode": 30001, "versionName": "3.0.0",
                                     "filters": [] if abi == "universal" else [{"filterType": "ABI", "value": abi}]})
                (apk_dir / "output-metadata.json").write_text(json.dumps({"elements": elements}))
                bundle = Path("source/android/app/build/outputs/bundle/prodRelease/app.aab")
                bundle.parent.mkdir(parents=True)
                bundle.write_bytes(b"bundle")
                with patch.dict(os.environ, {"SOURCE_SHA": "source", "GITHUB_RUN_ID": "123"}):
                    release.stage()
                manifest = json.loads(Path("release-assets", release.MANIFEST).read_text())
                self.assertEqual(manifest["sourceSha"], "source")
                self.assertEqual(manifest["versionCode"], 30001)
                self.assertEqual(len(manifest["apks"]), 5)
                self.assertEqual(manifest["bundleSha256"], release.digest(bundle))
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


if __name__ == "__main__":
    unittest.main()
