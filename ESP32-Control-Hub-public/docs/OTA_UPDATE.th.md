# การอัปเดตเฟิร์มแวร์และ Android แบบ OTA

## การอัปเดตเฟิร์มแวร์ ESP32

ขณะนี้รองรับเฉพาะ PlatformIO environment `esp32dev` ซึ่งใช้ classic ESP32 ที่มี flash 4 MB และ partition map ของ repository ที่ `esp32/firmware/partitions_ota.csv` ประกอบด้วย NVS, OTA metadata, OTA slots สองช่องขนาดช่องละ 1.75 MiB และ SPIFFS อุปกรณ์ที่ติดตั้งครั้งแรกต้องแฟลชด้วย partition table นี้ก่อน อุปกรณ์เดิมที่ใช้ factory/default partition map ต้องแฟลชผ่าน USB หนึ่งครั้งก่อนใช้ OTA เพราะ OTA image ไม่สามารถเปลี่ยน partition offsets ได้อย่างปลอดภัย

ตัวอัปเดตจะดึง release manifest จาก D1 catalog ที่เชื่อมกับ Worker แล้วดาวน์โหลด GitHub Release asset ผ่าน HTTPS โดยตรวจสอบ board, semantic version (ปฏิเสธ downgrade), HTTPS URL, ขนาดที่ระบุ, ความจุของ OTA partition ถัดไป, ESP image magic และ streaming SHA-256 ก่อนเรียก `Update.end(true)` เพื่อเลือก slot ใหม่ ระบบจะรายงานการเริ่มต้น ความคืบหน้าการดาวน์โหลดทุก 10%, การตรวจสอบ, สถานะรอตรวจสอบหลังติดตั้ง และประวัติ validation/failure ผ่าน Worker routes ที่ยืนยันตัวตนอุปกรณ์แล้ว เมื่อบูต เฟิร์มแวร์จะตั้งค่า output ให้อยู่ในสถานะปลอดภัยและเริ่ม BLE ก่อนขอให้ ESP-IDF ทำเครื่องหมายว่า image ใช้งานได้ Automatic rollback จะทำงานได้เฉพาะเมื่อ bootloader ที่ compile มีการเปิด application rollback ไว้ โดย build config จะร้องขอ `CONFIG_BOOTLOADER_APP_ROLLBACK_ENABLE` และเฟิร์มแวร์ตรวจสอบ pending-verify state ระหว่าง runtime

เริ่มอัปเดตได้จากหน้า Firmware ใน Android โดยใช้การเชื่อมต่อ LAN โดยตรงหรือ cloud command ที่เข้าคิวไว้ ESP32 ต้องมี Wi-Fi, `DEVICE_ID`, `DEVICE_TOKEN`, `SERVER_URL` และ `CLOUD_ROOT_CA` ที่ถูกต้องเพื่อยืนยัน TLS chain ของ Worker และ GitHub Release หาก CA configuration ว่างเปล่า คำขอ HTTPS สำหรับ Cloud และ OTA จะถูกปิดใช้งาน ห้ามใช้โหมด TLS ที่ไม่ตรวจสอบใบรับรอง

ค่า SHA-256 ใช้ตรวจจับไฟล์ดาวน์โหลดที่เสียหายหรือไม่ตรงกัน ส่วน release metadata ได้รับการป้องกันด้วย Cloudflare Worker release token และส่งผ่าน HTTPS แต่ยังไม่ได้ตั้งค่า firmware image signing/secure boot ให้ปกป้อง release credentials และสิทธิ์เผยแพร่ release ใน repository ต้องทดสอบกับ ESP32 จริงก่อนพึ่งพา OTA rollback ในการใช้งานจริง

## การอัปเดต Android APK

แอปตรวจสอบ `/api/app/latest` ดาวน์โหลดไฟล์จาก GitHub Releases ผ่าน HTTPS เท่านั้น จำกัดขนาดไว้ที่ 120 MB ตรวจสอบ metadata SHA-256, APK package ID, version code ที่ต้องใหม่กว่าอย่างเคร่งครัด และ signing certificate ที่ตรงกับแอปติดตั้งอยู่ จากนั้นจึงเปิด Android system package installer โดย Android ยังคงเป็นผู้รับผิดชอบการยืนยันและติดตั้ง หากปิดการติดตั้งแอปจากแหล่งนี้ไว้ แอปจะเปิดหน้า Android “Install unknown apps” สำหรับแอปนั้น และอธิบายขั้นตอนถัดไปในแอป

APK ที่ลงนามด้วย key คนละชุดจะถูกแอปและ Android ปฏิเสธ เจ้าของ repository ต้องตั้งค่า `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` และ `ANDROID_KEY_PASSWORD` ใน GitHub Actions ก่อนเผยแพร่ update ที่ติดตั้งได้ หากไม่มี secrets เหล่านี้ Release workflow จะสร้าง unsigned release APK สำหรับตรวจสอบเท่านั้น

## การเผยแพร่

Push semantic version tag เช่น `v1.2.3` แล้ว Release workflow จะ compile ESP32 image ด้วยเวอร์ชันดังกล่าว build Android debug/release variants ตรวจสอบ firmware partition/image สร้าง SHA256SUMS และ release metadata จากนั้นเผยแพร่ไฟล์จริงไปยัง GitHub Releases หากต้องการเผยแพร่ Worker metadata โดยอัตโนมัติ ให้ตั้ง repository variable `CLOUDFLARE_WORKER_URL` และ secret `CLOUDFLARE_RELEASE_TOKEN` โดย token ต้องตรงกับ Worker secret `RELEASE_TOKEN` หากไม่ได้ตั้งค่าเหล่านี้ GitHub Release ยังทำงานได้ แต่ Worker catalog จะไม่เปลี่ยนแปลง

## การกู้คืนและข้อจำกัด

หาก OTA ล้มเหลวก่อนเลือก slot ใหม่ แอปพลิเคชันปัจจุบันจะทำงานต่อไป หาก image ใหม่ crash ก่อน mark ว่า valid และเปิด rollback support ไว้ ESP-IDF bootloader จะกลับไปใช้ slot ก่อนหน้า หาก bootloader จริงไม่ได้เปิด rollback การกู้คืนต้องทำผ่าน USB การทำ OTA ไม่สามารถแก้ partition table ที่ผิด, NVS ที่ถูกลบ, device credential ที่ไม่ถูกต้อง หรือ CA สำหรับ TLS ที่หายไปได้

[English](OTA_UPDATE.md)
