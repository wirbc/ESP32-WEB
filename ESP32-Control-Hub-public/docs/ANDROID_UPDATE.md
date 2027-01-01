# Android update status

The app checks `/api/app/latest`, downloads the configured GitHub Release APK, verifies checksum, package, newer version and installed signer, then opens Android's system installer. See [OTA_UPDATE.md](OTA_UPDATE.md) for signing requirements and installer behavior. The Worker release catalog stays empty until a version tag publishes metadata. Without the owner keystore, the Release APK remains unsigned and cannot update an existing app.

[ภาษาไทย](./ANDROID_UPDATE.th.md)
