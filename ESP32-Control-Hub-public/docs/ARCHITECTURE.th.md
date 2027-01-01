# สถาปัตยกรรมระบบ

```mermaid
graph TD
  A[Android app] --> B[Esp32Transport contract]
  B --> L[BLE GATT]
  B --> W[Local Wi-Fi HTTP]
  B --> C[Cloudflare user API]
  B --> M[Mock transport]
  L --> E[ESP32 firmware]
  W --> E
  E -->|HTTPS polling + per-device token| G[Cloudflare Worker gateway API]
  C --> G
  G --> D[(D1)]
```

Worker ประกอบด้วยระบบสมัครสมาชิก/เข้าสู่ระบบ การสร้าง HMAC bearer session ที่มีวันหมดอายุ การกำหนดสิทธิ์อุปกรณ์แยกตามผู้ใช้ การสร้าง/หมุนเวียน device secret แบบใช้ครั้งเดียว การยืนยันตัวตน heartbeat ของอุปกรณ์ การดึงคำสั่งและส่งผลลัพธ์ การรับ telemetry โดยจำกัดข้อมูลล่าสุดไม่เกิน 500 แถวต่ออุปกรณ์ รวมถึง endpoint สำหรับ metadata ของเฟิร์มแวร์/แอป เกตเวย์อุปกรณ์ใช้ HTTPS polling โดยเฟิร์มแวร์ต้องตั้งค่า CA bundle ก่อนส่งคำขอไปยัง Cloud ส่วน LAN Wi-Fi และ BLE ไม่จำเป็นต้องพึ่งบริการ Cloud

UI Android ปัจจุบันยังเป็นโครงต้นแบบ สามารถสแกน/เชื่อมต่อ BLE และควบคุมได้ รวมถึงมี telemetry จำลอง มี `Esp32Transport`, `WifiDeviceTransport` และ `CloudDeviceTransport` แล้ว แต่ขณะนี้ยังไม่มี flow สำหรับเข้าสู่ระบบ/เซสชัน/ตั้งค่าอุปกรณ์บน UI เพื่อเลือกใช้งานสอง transport หลัง

[English](ARCHITECTURE.md)
