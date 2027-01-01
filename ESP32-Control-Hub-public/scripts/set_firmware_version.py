from pathlib import Path
import re
import sys

version = sys.argv[1]
if not re.fullmatch(r"\d+\.\d+\.\d+", version):
    raise SystemExit("Firmware version must be semantic MAJOR.MINOR.PATCH.")
path = Path(__file__).resolve().parents[1] / "esp32/firmware/src/firmware_version.h"
path.write_text(f'#pragma once\n#define HUB_FW_VERSION "{version}"\n')
