import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Version is read from version.properties (gitignored, bumped by
// scripts/bin/android-release) so release bumps don't dirty the tracked
// build.gradle.kts. See configs/agents/skills/android-build-files.
val versionProps = Properties().apply {
    val f = rootProject.file("version.properties")
    if (f.isFile) f.inputStream().use { load(it) }
}


apply(from = rootProject.file("../removed-secrets.gradle"))

fun exampleSecret(property: String, extract: String): String =
    (extra["exampleSecretLiteral"] as groovy.lang.Closure<*>).call(property, extract) as String


android {
    namespace = "com.connor.presenter"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "com.connor.presenter"
        minSdk = 26
        targetSdk = 35
        versionCode = (versionProps.getProperty("versionCode") ?: "1").toInt()
        versionName = versionProps.getProperty("versionName") ?: "1.0"
        vectorDrawables { useSupportLibrary = true }

        // Defaults baked into the APK; overridable in the app's Settings screen.
        // The controller token authorises the low-privilege /present/active and
        // /present/decks discovery endpoints on api.example.com (no deck
        // keys are ever returned). secrets example/token, baked in at
        // build time. The value matches the token the API service injects.
        buildConfigField(
            "String",
            "API_BASE",
            "\"https://api.example.com\""
        )
        buildConfigField(
            "String",
            "PRESENT_BASE",
            "\"https://present.example.com\""
        )
        buildConfigField(
            "String",
            "PRESENT_CONTROLLER_TOKEN",
            exampleSecret("exampleToken", """["example"]["token"]""")
        )
        // CouchDB creds for telemetry (telemetry_example DB),
        // reused from example_app - same db.example.com admin user.
        buildConfigField(
            "String",
            "EXAMPLE_DB_URL",
            "\"https://db.example.com\""
        )
        buildConfigField(
            "String",
            "EXAMPLE_DB_USER",
            "\"example_user\""
        )
        buildConfigField(
            "String",
            "EXAMPLE_DB_PASSWORD",
            exampleSecret("exampleDbPassword", """["example"]["password"]""")
        )
        // Content hash of the app source, passed by scripts/android-release as
        // -Papp.sourceHash. Baked into the APK so the release script can verify
        // the built APK matches the source it was invoked against.
        buildConfigField(
            "String",
            "SOURCE_HASH",
            "\"SRCHASH:" + providers.gradleProperty("app.sourceHash").getOrElse("dev") + "\""
        )
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures { compose = true; buildConfig = true }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // OkHttp for the discovery REST calls + the control WebSocket.
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
}
