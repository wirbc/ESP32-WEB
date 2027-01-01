# โปรโตคอล ESP32 v1

ใช้ JSON แบบ UTF-8 หนึ่ง object ต่อการเขียน/แจ้งเตือน BLE characteristic หรือ HTTP body โดย GATT service UUID คือ `7b4e0001-9c1a-4e83-a801-312a1770aa01`, RX write คือ `...0002...` และ TX read/notify คือ `...0003...` เฟิร์มแวร์กำหนดให้ต้องมี header `X-Device-Token` สำหรับคำขอ local status/telemetry/command

## คำสั่ง

- LED/relay: `{"commandId":"uuid","command":"led|relay","value":true}`
- GPIO: `{"commandId":"uuid","command":"gpio","pin":13,"mode":"output","value":1}` ขาที่อนุญาตคือ 2,4,13,14,16,17,18,19,21,22,23,25,26,27,32,33 โดยขา 2 คือ LED และขา 4 คือ relay
- PWM: `{"commandId":"uuid","command":"pwm","pin":13,"frequency":1000,"duty":127}` ค่า duty อยู่ระหว่าง 0–255 ขา output ต้องอยู่ใน whitelist เดียวกัน โดยยกเว้นขาที่สงวนไว้สำหรับ LED/relay
- Servo: `{"commandId":"uuid","command":"servo","pin":13,"angle":90}`

การตอบกลับประกอบด้วย `success`, command ID และค่า output หรือข้อความ error โดย Worker จะตรวจสอบรูปแบบคำสั่งด้วย เฟิร์มแวร์เก็บ ID ของคำสั่งที่สำเร็จล่าสุด 16 รายการไว้ใน RAM เพื่อป้องกันการประมวลผลซ้ำ การ reboot จะล้าง cache นี้ ควรใช้คำสั่งกำหนดค่า (set) แทน toggle เมื่อมีการ retry ผ่าน Cloud

## HTTP

Local endpoints: `GET /health` (สถานะขั้นต่ำที่เปิดสาธารณะ), `GET /status`, `GET /telemetry`, `POST /command` โดย status/telemetry/command ต้องใช้ local device token และยังคงรองรับ alias รุ่นเก่า `/api/device/status` และ `/api/device/command`

Cloud gateway: `POST /api/device/heartbeat`, `GET /api/device/commands`, `POST /api/device/commands/:id/result`, `POST /api/device/telemetry` ทุก endpoint ต้องมีทั้ง `X-Device-ID` และ `X-Device-Token` ของอุปกรณ์นั้น เฟิร์มแวร์จะ polling โดยเพิ่มช่วงเวลารอแบบมีขอบเขต ส่วน Cloudflare จะ lease คำสั่งที่ส่งมอบไว้หนึ่งนาทีก่อน retry

ปัจจุบัน telemetry ส่ง device ID, firmware version, uptime เป็นวินาที, Wi-Fi RSSI, free heap และสถานะ LED/relay ส่วนอุณหภูมิ/ความชื้นต้องใช้เซนเซอร์ภายนอก เฟิร์มแวร์จะไม่สร้างค่าขึ้นมาเอง

[English](ESP32_PROTOCOL.md)
