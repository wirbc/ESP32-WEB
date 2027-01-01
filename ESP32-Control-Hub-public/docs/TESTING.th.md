# การทดสอบ

## คำสั่งที่ใช้ในเครื่อง

- Android: `gradlew.bat assembleDebug assembleRelease testDebugUnitTest lint` (Windows); ตรวจสอบ Android dependencies ได้ด้วย `gradlew.bat :app:dependencies`
- Worker: `npm ci`, `npm audit --audit-level=moderate`, `npm test`, `npm run typecheck`, `npm run build`
- Firmware layout: `python scripts/check_partition.py`
- Firmware compilation: `pio run -d esp32/firmware`
- Secret/history scan: `python scripts/secret_audit.py`

GitHub Actions จะรัน Android debug/release build, unit tests, lint และ dependency report; Worker test, typecheck, dry-run และ npm audit; firmware compile และ partition validation; รวมถึงการสแกน secret ในไฟล์ที่ติดตามและ Git history

Firmware CI artifacts ประกอบด้วยไฟล์ `.bin`, bootloader, partition table, ELF และ flash arguments ของจริง พร้อม SHA256SUMS ส่วน semantic version tags จะเรียกการสร้าง GitHub Release

Worker tests ครอบคลุม authentication, input handling, update metadata gating, protected device-update writes และโครงสร้าง D1 migration แบบเพิ่มข้อมูล การตรวจสอบ unit/static เหล่านี้ไม่สามารถใช้แทนการทดสอบ D1 staging จริงได้ ขณะนี้ไม่มีอุปกรณ์ Android หรือ ESP32 เชื่อมต่ออยู่ จึงยังต้องทดสอบ BLE, Wi-Fi, พฤติกรรม GPIO ที่ปลอดภัย, OTA download/rollback และ Android package-installer กับอุปกรณ์จริง

[English](TESTING.md)
