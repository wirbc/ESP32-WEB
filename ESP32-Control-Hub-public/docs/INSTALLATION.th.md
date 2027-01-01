# วิธีติดตั้ง

## Android

สำหรับการพัฒนา ให้ติดตั้ง debug APK จาก `android/app/build/outputs/apk/debug/app-debug.apk` ส่วน release APK ที่ build โดยไม่มี owner keystore จะไม่มีลายเซ็น และไม่สามารถติดตั้งเป็น production update ตามปกติได้ สำหรับ production ให้สร้าง semantic Git tag และตั้งค่า signing secrets ตามที่อธิบายใน [OTA_UPDATE.md](OTA_UPDATE.th.md) โดย Android installer จะให้ผู้ใช้ยืนยันการติดตั้งในขั้นตอนสุดท้าย

## ESP32

ใช้บอร์ด classic ESP32 Dev Module ที่มี flash 4 MB ติดตั้ง PlatformIO แล้ว build ด้วย `pio run -d esp32/firmware` ในการติดตั้งครั้งแรกให้อัปโหลดผ่าน USB เพื่อแฟลช custom dual-OTA partition table ไปพร้อมกันด้วย ก่อนอื่นต้องตั้งค่าไฟล์ `esp32/firmware/secrets.h` ที่ถูก ignore โดยค่าที่จำเป็นระบุไว้ใน [ESP32_SETUP.md](ESP32_SETUP.th.md) ห้ามใช้ device secret ซ้ำกันระหว่างบอร์ด

## Cloudflare

Worker ที่ deploy แล้วอยู่ที่ `https://YOUR-WORKER.YOUR-SUBDOMAIN.workers.dev` การ deploy ใหม่ต้องใช้ D1 migrations, `AUTH_SECRET` และสิทธิ์ในการ deploy Worker ทำตาม [CLOUDFLARE_SETUP.md](CLOUDFLARE_SETUP.th.md) หากต้องการเผยแพร่ Release metadata เพิ่มเติม ต้องมี `RELEASE_TOKEN` บน Worker และ GitHub Actions secret/settings ที่ตรงกัน

[English](INSTALLATION.md)
