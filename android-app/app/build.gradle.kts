plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Demo build: `gradlew assembleDebug -Pdemo=true`. The sample data in mock-api/
// is packed into the APK, and the app reads it instead of calling a server
// (the logo and photos are built into every build), so it shows every screen on any phone or
// box with no network. It installs as a separate app ("CITG Welcome Demo").
// For showing the design only: never put a demo APK in a guest room.
val demoBuild = (project.findProperty("demo") as String?)?.toBoolean() == true
val demoAssetsDir = layout.buildDirectory.dir("generated/demoAssets")
val copyDemoAssets by tasks.registering(Copy::class) {
    into(demoAssetsDir.map { it.dir("demo") })
    from(rootProject.file("../mock-api")) { include("*.json") }
}

android {
    namespace = "com.citg.welcome"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.citg.welcome"
        // Android 9 — plan section 9. The demo build also installs on Android
        // 7.1 (API 25), so it can be shown on the cheap boxes found in the
        // office, many of which claim a newer Android than they run.
        minSdk = if (demoBuild) 25 else 28
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("boolean", "DEMO", demoBuild.toString())
        if (demoBuild) {
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-demo"
            manifestPlaceholders["appLabel"] = "Crown Regency Demo"
        } else {
            manifestPlaceholders["appLabel"] = "@string/app_name"
        }
    }

    if (demoBuild) {
        sourceSets.getByName("main").assets.srcDir(demoAssetsDir)
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            // Points at mock-api (`node server.js` in mock-api/, port 8080).
            // 10.0.2.2 is the emulator's name for this PC. For a real box, build
            // with your PC's LAN address, without editing this file:
            //   gradlew assembleDebug -PapiBaseUrl=http://192.168.14.26:8080/
            // Trailing slash is required.
            val apiBaseUrl = (project.findProperty("apiBaseUrl") as String?) ?: "http://10.0.2.2:8080/"
            require(apiBaseUrl.endsWith("/")) { "apiBaseUrl must end with /" }
            buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        }
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // The TV API the boxes use (HTTPS only in release). Give it at build
            // time, so moving the boxes to another API server needs no code change:
            //   gradlew assembleRelease -PreleaseApiBaseUrl=https://tv-api.example.com/api/tv/
            // (Its own name, not apiBaseUrl: Gradle reads this block for debug
            // builds too, whose apiBaseUrl is plain http on the LAN.)
            val apiBaseUrl = (project.findProperty("releaseApiBaseUrl") as String?) ?: "https://citg.example.com/api/tv/"
            require(apiBaseUrl.startsWith("https://") && apiBaseUrl.endsWith("/")) {
                "releaseApiBaseUrl must start with https:// and end with /"
            }
            buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)   // collectAsStateWithLifecycle
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.tv.material)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.security.crypto)

    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil.compose)
    implementation(libs.zxing.core)   // Wi-Fi QR code on Welcome
}

// The demo's sample data must be in place before the assets are merged.
if (demoBuild) {
    tasks.named("preBuild") { dependsOn(copyDemoAssets) }
}
