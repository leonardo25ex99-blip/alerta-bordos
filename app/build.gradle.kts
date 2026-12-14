plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.leonardo.bordos"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.leonardo.bordos"
        minSdk = 24
        targetSdk = 34
        // Cada compilación en GitHub sube la versión para poder actualizar encima
        val run = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionCode = run
        versionName = "1.$run"
    }
    // Llave fija (secretos KEYSTORE_B64 y KEYSTORE_PASS en GitHub) para que
    // cada APK nuevo se instale encima del anterior sin desinstalar.
    val ksFile = file("${rootDir}/release.jks")
    val ksPass = System.getenv("KEYSTORE_PASS")
    signingConfigs {
        if (ksFile.exists() && !ksPass.isNullOrEmpty()) {
            create("fija") {
                storeFile = ksFile
                storePassword = ksPass
                keyAlias = "bordos"
                keyPassword = ksPass
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("fija") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.webkit:webkit:1.11.0")
}
