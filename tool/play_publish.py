#!/usr/bin/env python3
"""Upload an AAB to Google Play and roll it out on a track.

Usage:
  python3 tool/play_publish.py \
      --package com.solo.aicolorizer --aab build/app/outputs/bundle/release/app-release.aab \
      [--track production] [--fraction 1.0] [--notes "Bug fixes"] [--dry-run]

Requires: pip install google-auth requests
"""
import argparse
import os
import sys

import requests
from google.auth.transport.requests import Request
from google.oauth2 import service_account

API = "https://androidpublisher.googleapis.com"
# Play Console service account (revenuecattest@ai-watermark-remover-464307). Kept in one
# place outside the repos; override with --key or the PLAY_KEY environment variable.
DEFAULT_KEY = os.environ.get("PLAY_KEY", os.path.expanduser(
    "~/Desktop/code/ai-watermark-remover-464307-6a266a773b65.json"))


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--key", default=DEFAULT_KEY)
    p.add_argument("--package", required=True)
    p.add_argument("--aab", required=True)
    p.add_argument("--track", default="production")
    p.add_argument("--fraction", type=float, default=1.0, help="<1.0 for a staged rollout")
    p.add_argument("--notes", default="Bug fixes and stability improvements.")
    p.add_argument("--lang", default="en-US")
    p.add_argument("--dry-run", action="store_true", help="validate the edit without committing")
    a = p.parse_args()

    creds = service_account.Credentials.from_service_account_file(
        a.key, scopes=["https://www.googleapis.com/auth/androidpublisher"])
    creds.refresh(Request())
    s = requests.Session()
    s.headers["Authorization"] = f"Bearer {creds.token}"
    edits = f"{API}/androidpublisher/v3/applications/{a.package}/edits"

    def check(r):
        if not r.ok:
            sys.exit(f"{r.request.method} {r.url} -> {r.status_code}\n{r.text}")
        return r.json()

    edit = check(s.post(edits))["id"]
    print(f"edit {edit}")

    with open(a.aab, "rb") as f:
        bundle = check(s.post(
            f"{API}/upload/androidpublisher/v3/applications/{a.package}/edits/{edit}/bundles",
            params={"uploadType": "media"},
            headers={"Content-Type": "application/octet-stream"},
            data=f, timeout=600))
    code = bundle["versionCode"]
    print(f"uploaded versionCode {code}")

    release = {
        "versionCodes": [str(code)],
        "status": "completed" if a.fraction >= 1.0 else "inProgress",
        "releaseNotes": [{"language": a.lang, "text": a.notes}],
    }
    if a.fraction < 1.0:
        release["userFraction"] = a.fraction
    check(s.put(f"{edits}/{edit}/tracks/{a.track}", json={"track": a.track, "releases": [release]}))
    print(f"track {a.track}: {release['status']}")

    if a.dry_run:
        check(s.post(f"{edits}/{edit}:validate"))
        s.delete(f"{edits}/{edit}")
        print("dry run OK, edit discarded")
        return
    check(s.post(f"{edits}/{edit}:commit"))
    print(f"committed: {a.package} {code} -> {a.track}")


if __name__ == "__main__":
    main()
