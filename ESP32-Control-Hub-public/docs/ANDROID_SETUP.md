# Android setup

Use JDK 17 and Android SDK platform/build tools 35. In `android/`, run `gradlew.bat assembleDebug assembleRelease testDebugUnitTest lint` on Windows or `bash gradlew assembleDebug assembleRelease testDebugUnitTest lint` on Linux/macOS.

The app asks for Bluetooth scan/connect permissions on Android 12+ and location permissions for older BLE scanning. Direct LAN mode uses the ESP32 IP and per-device token configured in Settings. Cloud mode uses the Worker account session and the user's registered devices. Firmware update requires Wi-Fi; BLE is not used to flash firmware.

APK updates are downloaded into private cache, SHA-256 checked and inspected for package/version/signature compatibility. The system installer shows the final consent screen. If Android asks to enable installs from this app, use the specific app settings page and return to the app to retry. A release update must be signed by the same owner key as the installed APK.

[ภาษาไทย](./ANDROID_SETUP.th.md)
