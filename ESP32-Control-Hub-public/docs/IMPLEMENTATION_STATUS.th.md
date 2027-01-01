# สถานะการพัฒนา

สถานะนี้อัปเดตจาก source และผลการตรวจสอบปัจจุบัน คำว่า `Implemented` หมายถึงมีโค้ดแล้ว ไม่ได้หมายความว่าได้ทดสอบกับฮาร์ดแวร์ที่ยังไม่ได้เชื่อมต่อแล้ว

## สิ่งที่พัฒนาแล้ว

- แอป Android มีหน้าจอเข้าสู่ระบบ/สมัครสมาชิก จัดเก็บ session แบบเข้ารหัส ค้นหา/เชื่อมต่อ BLE, direct LAN และ cloud transports รวมถึงหน้าควบคุม/มอนิเตอร์/ตั้งค่า และหน้าจออัปเดตเฟิร์มแวร์กับแอป
- ตัวอัปเดต Android APK ดาวน์โหลด asset จาก GitHub release ผ่าน HTTPS ลงในแคชส่วนตัวของแอป ตรวจสอบขนาด SHA-256 package ID version code ที่ใหม่กว่า และ signing certificate ก่อนส่งต่อให้ Android package installer โดยจะเปิดหน้าตั้งค่า unknown-source ของ Android เมื่อจำเป็น
- Source เฟิร์มแวร์ประกอบด้วย BLE GATT, LAN HTTP ที่ป้องกันด้วย token, การเชื่อมต่อ Wi-Fi ใหม่, cloud heartbeat, command queue/ack, telemetry และการตรวจสอบ GPIO/PWM/servo
- ESP32 OTA ใช้ app slot ที่ไม่ได้ใช้งาน ตรวจสอบ board และป้องกัน downgrade ตรวจสอบขนาด/ข้อมูล image คำนวณ SHA-256 แบบ streaming มีประวัติการอัปเดต และ hooks สำหรับ ESP-IDF boot validation/rollback
- PlatformIO กำหนด partition layout แบบ dual-OTA สำหรับ flash 4 MB บนเป้าหมาย classic ESP32 `esp32dev` โดย `scripts/check_partition.py` ตรวจสอบขอบเขต การทับซ้อน และขนาด slot
- Release version ถูกกำหนดให้ตรงกันที่ `1.0.0` ใน firmware source, Android default, Worker fallback และ semantic release metadata ส่วน release tags จะกำหนดเวอร์ชันของ binary ที่ build จาก tag
- Worker มีระบบยืนยันตัวตนผู้ใช้และอุปกรณ์ การจัดการ/ควบคุมอุปกรณ์ตามบัญชี telemetry, command queue, ประวัติ update แยกอุปกรณ์ และ protected release metadata routes สำหรับแอปและเฟิร์มแวร์ โดย D1 migrations `0003_releases_ota.sql` และ `0004_release_status.sql` ถูก apply บน remote โดยไม่ลบข้อมูลเดิม
- GitHub CI build Android debug/release, รัน unit tests/lint/dependency report, ทดสอบ/typecheck/build/audit Worker, compile firmware, ตรวจ partition, สแกน secret ในไฟล์และ Git history และอัปโหลด build artifacts จริง ส่วน semantic version tags จะเรียก Release workflow, checksum metadata และ release assets
- ตั้งค่าระบบอัตโนมัติสำหรับ Release metadata แล้ว: Cloudflare `RELEASE_TOKEN` และ GitHub `CLOUDFLARE_RELEASE_TOKEN` ถูกซิงก์กัน และ repository variable `CLOUDFLARE_WORKER_URL` ชี้ไปยัง Worker ที่ deploy แล้ว
- มี GitHub Release `v1.0.0` แล้ว และ release workflow ได้ build PlatformIO firmware เขียน checksum/metadata แนบ build outputs จริง และเผยแพร่ firmware catalog entry

## ผลตรวจสอบใน workspace นี้

- Android `assembleDebug assembleRelease testDebugUnitTest lint`: ผ่านหลังการเปลี่ยนแปลงหน้าจออัปเดตแอปและเฟิร์มแวร์ล่าสุด
- Worker: `npm audit --audit-level=moderate` พบช่องโหว่เป็นศูนย์; unit/static tests 9 รายการ, TypeScript check และ Wrangler dry-run ผ่าน
- ESP32 partition checker และ tracked/history secret scan ผ่าน
- GitHub Actions CI run `52425543608` สำหรับ commit `d03d71f808376fbce8a0acf6321405b9d6486352` ผ่านทั้ง Android build/unit tests/lint/dependency report, PlatformIO build/artifact collection, Worker audit/tests/typecheck/build และ security scan ส่วน Release workflow dispatch `52425557454` ก็ผ่านทุกขั้นตอน รวมถึงการเผยแพร่ metadata
- GitHub Release `v1.0.0` มี firmware ที่ build จาก PlatformIO output ของ release workflow, bootloader, partition table, `boot_app0.bin`, flash arguments, ELF, `SHA256SUMS.txt` และ release metadata ขนาด firmware image คือ 1,035,040 bytes; SHA-256 คือ `59146f31f2ba76281b5faed73b297ca57600436dd354f2c55539b00c3257e0f6` ซึ่งตรงกับทั้ง release checksum file และ Worker catalog
- Live Worker health ส่งคืน version `1.0.0`; firmware catalog รายงาน version `1.0.0`, board `esp32dev`, download URL, checksum, file size และสถานะ `published` ส่วน app endpoint ส่งคืน `releaseStatus: no_release` และไม่มี download URL เนื่องจากยังไม่มี APK ที่ลงนามโดยเจ้าของ D1 remote migration list ไม่มี migration ที่รอดำเนินการ
- Firmware OTA ใช้ manifest ที่เผยแพร่ ตรวจสอบ board/version/size/image header และ streamed SHA-256 ก่อนเขียนลง inactive slot จากนั้น reboot และรายงาน boot validation ทั้งหมดนี้เป็นการตรวจสอบ build/API เท่านั้น ยังไม่ได้ทดลองบน ESP32 จริง

## สิ่งที่ต้องให้เจ้าของกำหนดค่า หรือรอการเผยแพร่ Release

- การลงนาม Android release ต้องใช้ keystore secrets ที่เจ้าของจัดเตรียม หากไม่มี CI จะสร้าง release APK ที่ไม่มีลายเซ็น และไม่สามารถใช้แทนอัปเดตแอปที่ติดตั้งอยู่ได้
- Android release signing ยังต้องใช้ keystore ของเจ้าของ ไม่มี unsigned APK แนบอยู่ใน production release หรือเผยแพร่ใน Worker app catalog ระบบอัปเดต Android พร้อมใช้งานเมื่อมี APK ที่เจ้าของลงนามแล้ว

## ต้องตรวจสอบกับฮาร์ดแวร์จริง

- เจ้าของแจ้งว่าเชื่อมต่อ Wi-Fi ได้ แต่ไม่มี session จาก ESP32 หรืออุปกรณ์ Android ให้ตรวจสอบ BLE scan, Wi-Fi cloud commands, LAN commands, GPIO/PWM/servo จริง, telemetry, Android installer/update, OTA installation, boot confirmation และ rollback จึงยังต้องทดสอบกับฮาร์ดแวร์
- บอร์ดที่ใช้งานครั้งแรกต้องแฟลชผ่าน USB ด้วย `partitions_ota.csv`; ไม่สามารถเปลี่ยน partition map เดิม/default ผ่าน OTA ได้
- Firmware OTA และ cloud polling ต้องใช้ `WIFI_SSID`, `WIFI_PASSWORD`, `DEVICE_ID`, `DEVICE_TOKEN` แบบใช้ครั้งเดียว, `SERVER_URL` และ `CLOUD_ROOT_CA` ที่ถูกต้องใน `secrets.h` ซึ่งถูก ignore ไม่มีฮาร์ดแวร์เซนเซอร์อยู่ใน repository นี้ จึงไม่มีการรายงานค่าอุณหภูมิ/ความชื้นเป็นค่าจริง
- Rollback ขึ้นอยู่กับ bootloader ที่ build โดยเปิด `CONFIG_BOOTLOADER_APP_ROLLBACK_ENABLE` จริงหรือไม่ source ขอเปิดค่านี้และจะ mark image ว่าถูกต้องหลัง startup self-check แต่ต้องยืนยันด้วย toolchain/ฮาร์ดแวร์
- ยังไม่มี firmware signing/secure boot, BLE pairing encryption, device-provisioning automation, account recovery แบบเต็มรูปแบบ, ระบบป้องกัน command replay แบบ persistent ที่แข็งแรง และ full UI automation tests

[English](IMPLEMENTATION_STATUS.md)
