# ความปลอดภัย

- รหัสผ่านใช้ PBKDF2-HMAC-SHA256 พร้อม salt แบบสุ่มแยกแต่ละบัญชี ส่วน Worker sessions ลงนามด้วย HMAC-SHA256 และหมดอายุภายใน 24 ชั่วโมง โดย `AUTH_SECRET` เป็น Wrangler secret ระบบยังไม่มีการยืนยันอีเมล การกู้คืนรหัสผ่าน MFA หรือการเพิกถอน stateless sessions ทันที
- อุปกรณ์ที่ลงทะเบียนแต่ละเครื่องจะได้รับ secret แบบสุ่มขนาด 256-bit เพียงครั้งเดียว โดย D1 จัดเก็บเฉพาะ SHA-256 hash เท่านั้น endpoint ของอุปกรณ์ต้องใช้ทั้ง device ID และ token ส่วน routes ของผู้ใช้จะจำกัด device IDs ให้อยู่ในบัญชีที่ยืนยันตัวตนแล้ว
- Release metadata routes ต้องใช้ `X-Release-Token` ที่ตรงกับ Worker secret `RELEASE_TOKEN` URL ของเฟิร์มแวร์และ APK ต้องเป็น GitHub Release URLs, checksum ต้องเป็น SHA-256 แบบ hexadecimal 64 ตัวอักษร และขนาดเฟิร์มแวร์ถูกจำกัดตาม OTA partition ที่กำหนด
- ตัวอัปเดตเฟิร์มแวร์ต้องใช้ HTTPS พร้อม CA ที่ตั้งค่าไว้อย่างชัดเจน ตรวจสอบ board/version ป้องกัน downgrade ตรวจสอบ image length และ ESP image magic คำนวณ streaming SHA-256 ระหว่างเขียนลง inactive OTA partition เท่านั้น แล้วอาศัย ESP image validator ก่อนเลือก image นั้น SHA-256 เป็นการตรวจสอบความถูกต้องของข้อมูล ไม่ใช่การลงนามเฟิร์มแวร์ และยังไม่ได้ตั้งค่า firmware signing/secure boot ให้ปกป้อง release credentials และ GitHub repository
- มีการร้องขอ ESP-IDF application rollback ใน bootloader configuration แต่ rollback จริงยังขึ้นอยู่กับการ build dual-framework ESP-IDF สำเร็จและ bootloader ของอุปกรณ์ ต้องตรวจสอบ runtime pending-verify path และทดสอบบนฮาร์ดแวร์ก่อนใช้งาน production
- การอัปเดต Android app จำกัดให้ดาวน์โหลด asset ผ่าน HTTPS GitHub Release และตรวจสอบ SHA-256, package ID, version code ที่เพิ่มขึ้น และ signing certificate ที่ตรงกับแอปติดตั้งอยู่ โดย Android Package Installer ยังคงให้ผู้ใช้ยืนยัน APK ที่ไม่มีลายเซ็นหรือใช้ signing key คนละชุดจะไม่สามารถอัปเดตการติดตั้งเดิมได้
- SQL ใช้ parameterized queries, API bodies จำกัดขนาด และคำสั่ง GPIO/PWM/servo ผ่านการตรวจสอบทั้งใน Worker และ firmware การลองยืนยันตัวตนถูกจำกัดไว้ที่สิบครั้งต่ออีเมลต่อสิบนาที telemetry เก็บข้อมูลสูงสุด 500 samples ต่ออุปกรณ์
- CORS ตั้งต้นเป็น `null` การรับส่งข้อมูล Cloud ของเฟิร์มแวร์ใช้ HTTPS ส่วน direct LAN HTTP ยังคงเป็น cleartext ที่ป้องกันด้วย device token และควรใช้เฉพาะบนเครือข่ายที่เชื่อถือได้ BLE ยังไม่มี pairing/encryption
- การป้องกันคำสั่ง GPIO ซ้ำใช้หน้าต่าง RAM จำนวน 16 รายการ และจะหายไปเมื่อ reboot ไม่มีการติดตาม device secrets, signing keys หรือไฟล์ `.env` ใน Git โดย `scripts/secret_audit.py` ใช้สแกนไฟล์ที่ติดตามและ Git history

[English](SECURITY.md)
