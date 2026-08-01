#!/usr/bin/env python3
"""Safely validate or refresh the committed MyFin OpenAPI snapshot."""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Any
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen


DEFAULT_URL = "http://localhost:3001/docs.json"
DEFAULT_SNAPSHOT = Path("android/app/src/main/java/com/afaneca/myfin/docs/openapi-spec.json")
HTTP_METHODS = {"get", "post", "put", "patch", "delete", "options", "head", "trace"}


def load_json(path: Path) -> dict[str, Any]:
    with path.open("r", encoding="utf-8") as stream:
        document = json.load(stream)
    if not isinstance(document, dict):
        raise ValueError(f"Expected an object in {path}")
    return document


def fetch_json(url: str, timeout: float) -> dict[str, Any]:
    request = Request(url, headers={"Accept": "application/json"})
    with urlopen(request, timeout=timeout) as response:
        document = json.load(response)
    if not isinstance(document, dict):
        raise ValueError("The live OpenAPI response is not a JSON object")
    return document


def metadata(document: dict[str, Any]) -> dict[str, Any]:
    paths = document.get("paths", {})
    if not isinstance(paths, dict):
        paths = {}
    operation_count = sum(
        1
        for path_item in paths.values()
        if isinstance(path_item, dict)
        for method in path_item
        if method.lower() in HTTP_METHODS
    )
    info = document.get("info", {})
    version = info.get("version", "unknown") if isinstance(info, dict) else "unknown"
    return {"version": version, "paths": len(paths), "operations": operation_count}


def print_metadata(label: str, document: dict[str, Any]) -> None:
    details = metadata(document)
    print(
        f"{label}: version={details['version']} "
        f"paths={details['paths']} operations={details['operations']}"
    )


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("command", choices=("check", "sync"))
    parser.add_argument("--url", default=DEFAULT_URL)
    parser.add_argument("--snapshot", type=Path, default=DEFAULT_SNAPSHOT)
    parser.add_argument("--timeout", type=float, default=5.0)
    parser.add_argument("--require-live", action="store_true")
    args = parser.parse_args()

    try:
        snapshot = load_json(args.snapshot)
    except (OSError, json.JSONDecodeError, ValueError) as error:
        print(f"ERROR: cannot read OpenAPI snapshot: {error}", file=sys.stderr)
        return 2
    print_metadata("snapshot", snapshot)

    try:
        live = fetch_json(args.url, args.timeout)
    except (HTTPError, URLError, TimeoutError, OSError, json.JSONDecodeError, ValueError) as error:
        if args.command == "sync" or args.require_live:
            print(f"ERROR: live OpenAPI document unavailable: {error}", file=sys.stderr)
            return 2
        print("live: unavailable; snapshot validation completed")
        return 0
    print_metadata("live", live)

    if args.command == "sync":
        args.snapshot.parent.mkdir(parents=True, exist_ok=True)
        with args.snapshot.open("w", encoding="utf-8", newline="\n") as stream:
            json.dump(live, stream, indent=4)
            stream.write("\n")
        print(f"synced: {args.snapshot}")
        return 0

    if live != snapshot:
        print("DRIFT: live and committed OpenAPI documents differ", file=sys.stderr)
        return 1
    print("OK: live and committed OpenAPI documents match")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
