# เอกสารอ้างอิง API

Base URL: `https://YOUR-WORKER.YOUR-SUBDOMAIN.workers.dev`

## เซสชันผู้ใช้

- `POST /api/auth/register` และ `POST /api/auth/login`: รับอีเมล/รหัสผ่าน และส่งคืน bearer token ที่มีอายุสั้น
- `GET /api/auth/me`: ตรวจสอบ bearer token
- `GET/POST /api/devices`: แสดงรายการ/ลงทะเบียนอุปกรณ์ของบัญชี โดยจะแสดง device secret ใหม่เพียงครั้งเดียว
- `GET /api/devices/{id}/status`, `/telemetry`, `/updates`: ดูสถานะอุปกรณ์ที่เป็นเจ้าของ ข้อมูล telemetry ล่าสุด และประวัติการอัปเดต
- `POST /api/devices/{id}/command`: เข้าคิวคำสั่ง GPIO/PWM/servo/LED/relay หรือคำสั่งอัปเดตเฟิร์มแวร์ที่ผ่านการตรวจสอบแล้ว
- `PATCH/DELETE /api/devices/{id}` และ `POST /api/devices/{id}/token`: เปลี่ยนชื่อ ลบ หรือหมุนเวียน device secret
- `GET /api/app/latest`: เวอร์ชันแอปสาธารณะ URL ของ GitHub Release ค่า SHA-256 และบันทึกการเปลี่ยนแปลง
- `GET /api/firmware/latest?board=esp32dev`: manifest เฟิร์มแวร์สาธารณะ ซึ่งประกอบด้วยเวอร์ชัน บอร์ด URL ค่า SHA-256 ขนาดไฟล์เป็นไบต์ และบันทึกการเปลี่ยนแปลง

## เกตเวย์อุปกรณ์

คำขอผ่าน Gateway ต้องมี `X-Device-ID` และ `X-Device-Token` โดยมี endpoint ได้แก่ `POST /api/device/heartbeat`, `GET /api/device/commands`, `POST /api/device/commands/{id}/result`, `POST /api/device/telemetry` และ `POST /api/device/updates`

สถานะการอัปเดตที่รองรับ ได้แก่ `started`, `downloading`, `downloaded`, `installed_pending_validation`, `validated` และ `failed`

## การจัดการ Release

`POST /api/admin/firmware` และ `POST /api/admin/app` ต้องใช้ `X-Release-Token` ซึ่งมาจาก Worker secret ชื่อ `RELEASE_TOKEN` เท่านั้น เฟิร์มแวร์จะจำกัดเป้าหมายไว้ที่ `esp32dev` และขนาดต้องไม่เกินความจุของ OTA slot ส่วน metadata ของ APK จะมีการตรวจสอบ package/version โดย Android ด้วย

หากไม่ได้ตั้งค่า `RELEASE_TOKEN` route ทั้งสองจะไม่เปิดใช้งาน ข้อผิดพลาดจะไม่ส่งคืนข้อมูลรับรองสำหรับ Release

[English](API_REFERENCE.md)
