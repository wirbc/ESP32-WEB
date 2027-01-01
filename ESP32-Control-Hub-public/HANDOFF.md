# ESP32 Control Hub - บันทึกส่งต่องาน

## ประวัติเวอร์ชัน (เวลาไทย)
กติกา: ทุกครั้งที่แก้ใหม่ ให้เพิ่มเลข v3, v4, ... พร้อมวันเวลา อัปเดต VERSION.txt และชื่อ ZIP

### v3 - 2027-01-01 11:28
- หน้าเว็บแบ่งซ้าย-ขวา, รายการบอร์ดพร้อมเวลาเพิ่มและป้ายใหม่/เก่า
- เปิด Bluetooth กลับมาด้วย NimBLE + Web Bluetooth (ยังไม่ได้ทดสอบบนบอร์ดจริง)

### v2 - 2027-01-01 11:20
- หน้าเว็บ: ผังขา ESP32 พร้อมสถานะสด, ชื่อ Wi-Fi/IP/MAC, ปุ่มแสดงรหัส Wi-Fi (เฉพาะเจ้าของที่ล็อกอิน)
- เฟิร์มแวร์ส่ง telemetry ทันทีหลังรับคำสั่ง; ตาราง D1 ใหม่ device_wifi (migration 0005)
- ต้องรัน SETUP.bat เพื่อใช้งาน v2 (ยังไม่ได้ทดสอบบนบอร์ดจริง)

### v1 - ก่อน 2027-01-01 11:20 (บอร์ดต่อเว็บได้)
- แก้: ตำแหน่ง secrets.h, ใบรับรอง HTTPS, Wi-Fi reconnect, PWM, คำสั่ง GPIO input
- framework = arduino; ปิด BLE (ENABLE_BLE=0) เพราะแรมไม่พอสำหรับ HTTPS; ใช้ HTTPS แบบ keep-alive
- เพิ่มหน้าเว็บ, SETUP.bat (scripts/setup.ps1), CHECK.bat

## โครงสร้าง
- esp32/firmware/src/main.cpp : เฟิร์มแวร์ (secrets.h อยู่เฉพาะในเครื่องผู้ใช้ ไม่อยู่ใน ZIP)
- cloudflare/worker/src/index.ts : API, page.ts : หน้าเว็บ
- cloudflare/migrations : ฐานข้อมูล D1

## เริ่มใช้งาน
รัน SETUP.bat บน Windows: สคริปต์จะสร้าง Worker และ D1 ในบัญชี Cloudflare ของคุณเอง แล้วถาม Wi-Fi และบัญชีเว็บ
แอป Android ต้องเปลี่ยน URL ใน MainActivity.kt เป็นของคุณ

## ข้อควรรู้
- รหัส Wi-Fi เก็บใน D1 แบบไม่เข้ารหัส
- เว็บยังเปิดให้ใครก็สมัครสมาชิกได้ (เห็นเฉพาะอุปกรณ์ของตัวเอง)
- Bluetooth: NimBLE, ต้องจับคู่ด้วย PIN 6 หลัก (ดูในเว็บหรือ Serial); แอป Android เดิมยังไม่ได้ทดสอบ
