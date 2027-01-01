# สถานะการอัปเดต Android

แอปจะตรวจสอบ `/api/app/latest` ดาวน์โหลด APK จาก GitHub Release ที่กำหนดไว้ ตรวจสอบ checksum, package, เวอร์ชันที่ใหม่กว่า และลายเซ็นของแอปที่ติดตั้งอยู่ จากนั้นจึงเปิดตัวติดตั้งของ Android ดูข้อกำหนดการลงนามและพฤติกรรมของตัวติดตั้งได้ที่ [OTA_UPDATE.md](OTA_UPDATE.th.md)

แค็ตตาล็อก Release ของ Worker จะยังว่างอยู่จนกว่าจะมีการเผยแพร่ metadata ด้วย version tag หากไม่มี owner keystore ไฟล์ Release APK จะไม่มีลายเซ็น และไม่สามารถใช้เป็นไฟล์อัปเดตให้แอปที่ติดตั้งอยู่ได้

[English](ANDROID_UPDATE.md)
