import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }

android { namespace = "com.esp32controlhub.app"; compileSdk = 35
    defaultConfig { applicationId = "com.esp32controlhub.app"; minSdk = 26; targetSdk = 35; versionCode = providers.gradleProperty("versionCode").orElse("1").get().toInt(); versionName = providers.gradleProperty("versionName").orElse("1.0.0").get(); testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
    signingConfigs { create("releaseOwner") { val storePath=System.getenv("ANDROID_KEYSTORE_PATH"); if(!storePath.isNullOrBlank()){storeFile=file(storePath);storePassword=System.getenv("ANDROID_KEYSTORE_PASSWORD");keyAlias=System.getenv("ANDROID_KEY_ALIAS");keyPassword=System.getenv("ANDROID_KEY_PASSWORD")} } }
    buildTypes { release { isMinifyEnabled = false; if(!System.getenv("ANDROID_KEYSTORE_PATH").isNullOrBlank()) signingConfig=signingConfigs.getByName("releaseOwner"); proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro") } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true; buildConfig = true }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation(platform("androidx.compose:compose-bom:2025.01.00"))
    implementation("androidx.compose.ui:ui"); implementation("androidx.compose.ui:ui-tooling-preview"); implementation("androidx.compose.material3:material3"); implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7"); implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0"); implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    testImplementation("junit:junit:4.13.2"); testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0"); testImplementation("org.json:json:20240303")
}

tasks.withType<KotlinCompile>().configureEach { kotlinOptions.jvmTarget = "17" }
