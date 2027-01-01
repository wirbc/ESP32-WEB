# การตั้งค่า Android

ใช้ JDK 17 และ Android SDK platform/build tools 35 ภายในโฟลเดอร์ `android/` ให้รันคำสั่ง `gradlew.bat assembleDebug assembleRelease testDebugUnitTest lint` บน Windows หรือ `bash gradlew assembleDebug assembleRelease testDebugUnitTest lint` บน Linux/macOS

แอปจะขอสิทธิ์สแกน/เชื่อมต่อ Bluetooth บน Android 12 ขึ้นไป และขอสิทธิ์ตำแหน่งที่ตั้งสำหรับการสแกน BLE บน Android รุ่นเก่า โหมด LAN โดยตรงจะใช้ IP ของ ESP32 และโทเคนประจำอุปกรณ์ที่ตั้งค่าไว้ใน Settings ส่วนโหมด Cloud จะใช้เซสชันบัญชี Worker และอุปกรณ์ที่ผู้ใช้ลงทะเบียนไว้ การอัปเดตเฟิร์มแวร์ต้องใช้ Wi-Fi โดยไม่ได้ใช้ BLE ในการแฟลชเฟิร์มแวร์

ไฟล์ APK ที่อัปเดตจะถูกดาวน์โหลดไว้ในแคชส่วนตัวของแอป จากนั้นตรวจสอบ SHA-256 รวมถึงความเข้ากันได้ของ package/version/signature ก่อนส่งต่อให้ตัวติดตั้งของระบบ หาก Android ขอให้เปิดสิทธิ์ติดตั้งแอปจากแหล่งนี้ ให้เปิดหน้าการตั้งค่าเฉพาะของแอปนั้น แล้วกลับมาที่แอปเพื่อลองอีกครั้ง APK รุ่นใหม่ต้องลงนามด้วยกุญแจเจ้าของเดียวกับ APK ที่ติดตั้งอยู่

[English](ANDROID_SETUP.md)
