import json
import os
import urllib.request
from pathlib import Path

root = Path(__file__).resolve().parents[1]
meta = json.loads((root / "release-assets/release-metadata.json").read_text())
repository = os.environ["GITHUB_REPOSITORY"]
tag = os.environ.get("RELEASE_TAG", os.environ["GITHUB_REF_NAME"])
base = f"https://github.com/{repository}/releases/download/{tag}"
worker = os.environ["CLOUDFLARE_WORKER_URL"].rstrip("/")
token = os.environ["CLOUDFLARE_RELEASE_TOKEN"]
firmware = {"board": meta["firmware"]["board"], "version": meta["version"], "url": f"{base}/{meta['firmware']['file']}", "sha256": meta["firmware"]["sha256"], "size": meta["firmware"]["size"], "releaseNotes": f"ESP32 Control Hub {meta['version']}"}
payloads = [("/api/admin/firmware", firmware)]
if "android" in meta:
    app = {"version": meta["version"], "versionCode": meta["android"]["versionCode"], "url": f"{base}/ESP32ControlHub-release.apk", "sha256": meta["android"]["releaseSha256"], "releaseNotes": f"ESP32 Control Hub {meta['version']}"}
    payloads.append(("/api/admin/app", app))
for endpoint, payload in payloads:
    request = urllib.request.Request(worker + endpoint, data=json.dumps(payload).encode(), headers={"content-type": "application/json", "user-agent": "ESP32-Control-Hub-Release/1.0", "x-release-token": token}, method="POST")
    with urllib.request.urlopen(request, timeout=20) as response:
        if response.status not in (200, 201):
            raise SystemExit(f"Worker release metadata publish failed at {endpoint}: HTTP {response.status}")
print("Published app and ESP32 release metadata to the configured Worker.")
