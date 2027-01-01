from pathlib import Path
import csv

path = Path(__file__).resolve().parents[1] / "esp32" / "firmware" / "partitions_ota.csv"
rows = []
for row in csv.reader(line for line in path.read_text().splitlines() if line.strip() and not line.lstrip().startswith("#")):
    name, kind, subtype, offset, size, *_ = [item.strip() for item in row]
    rows.append((name, kind, subtype, int(offset, 0), int(size, 0)))

assert [row[0] for row in rows if row[1] == "app"] == ["ota_0", "ota_1"], "Two OTA app slots are required."
assert all(row[1] == "app" and row[2] in {"ota_0", "ota_1"} for row in rows if row[0].startswith("ota_"))
assert rows[0][3] >= 0x9000 and rows[0][0] == "nvs"
assert rows[-1][3] + rows[-1][4] <= 0x400000, "Partition table exceeds the configured 4 MB flash."
for name, kind, subtype, offset, size in rows:
    assert size > 0 and offset + size <= 0x400000, f"Invalid partition {name}."
    if kind == "app":
        assert size >= 0x100000, f"OTA slot {name} is too small for this firmware."
ordered = sorted(rows, key=lambda row: row[3])
for current, following in zip(ordered, ordered[1:]):
    assert current[3] + current[4] <= following[3], f"Partitions {current[0]} and {following[0]} overlap."
print("ESP32 4 MB dual-OTA partition layout is valid.")
