import hashlib
import json
import shutil
import sys
from pathlib import Path

root = Path(__file__).resolve().parents[1]
version = sys.argv[1]
major, minor, patch = map(int, version.split("."))
version_code = major * 1_000_000 + minor * 1_000 + patch
target = root / "release-assets"
firmware = root / "esp32/firmware/.pio/build/esp32dev"
files = {
    "esp32dev-firmware.bin": firmware / "firmware.bin",
    "esp32dev-bootloader.bin": firmware / "bootloader.bin",
    "esp32dev-partitions.bin": firmware / "partitions.bin",
    "esp32dev-firmware.elf": firmware / "firmware.elf",
}
signed_apk = root / "android/app/build/outputs/apk/release/app-release.apk"
target.mkdir(exist_ok=True)
sdk_root = Path.home() / ".platformio/packages/framework-arduinoespressif32/tools/partitions"
boot_app = next(iter(sdk_root.glob("boot_app0.bin")), None)
if boot_app is None:
    raise SystemExit("PlatformIO Arduino boot_app0.bin was not found after compiling firmware.")
shutil.copy2(boot_app, target / "boot_app0.bin")
(target / "esp32dev-flash_args.txt").write_text("0x1000 esp32dev-bootloader.bin\n0x8000 esp32dev-partitions.bin\n0xe000 boot_app0.bin\n0x10000 esp32dev-firmware.bin\n")
for name, source in files.items():
    if not source.is_file() or source.stat().st_size == 0:
        raise SystemExit(f"Required build output is missing or empty: {source}")
    shutil.copy2(source, target / name)
image = (target / "esp32dev-firmware.bin").read_bytes()
if image[0] != 0xE9 or len(image) > 0x1C0000:
    raise SystemExit("ESP32 firmware image header or OTA partition size is invalid.")
hashes = {}
for path in sorted(target.iterdir()):
    if path.is_file() and path.name not in {"release-metadata.json", "SHA256SUMS.txt"}:
        hashes[path.name] = hashlib.sha256(path.read_bytes()).hexdigest()
(target / "SHA256SUMS.txt").write_text("".join(f"{value}  {name}\n" for name, value in hashes.items()))
metadata = {
    "version": version,
    "firmware": {"board": "esp32dev", "file": "esp32dev-firmware.bin", "size": (target / "esp32dev-firmware.bin").stat().st_size, "sha256": hashes["esp32dev-firmware.bin"]},
}
if signed_apk.is_file() and signed_apk.stat().st_size > 0:
    shutil.copy2(signed_apk, target / "ESP32ControlHub-release.apk")
    hashes["ESP32ControlHub-release.apk"] = hashlib.sha256(signed_apk.read_bytes()).hexdigest()
    metadata["android"] = {"packageName": "com.esp32controlhub.app", "versionName": version, "versionCode": version_code, "releaseSha256": hashes["ESP32ControlHub-release.apk"]}
(target / "SHA256SUMS.txt").write_text("".join(f"{value}  {name}\n" for name, value in sorted(hashes.items())))
(target / "release-metadata.json").write_text(json.dumps(metadata, indent=2) + "\n")
print(f"Packaged {len(hashes)} real build outputs in {target}")
