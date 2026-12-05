import java.util.Properties
import java.io.FileInputStream

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.jadwalstudio.app"
    compileSdk = 34

    val secretKey: String = rootProject.file("local.properties").let { file ->
        if (file.exists()) {
            val props = Properties()
            file.inputStream().use { stream -> props.load(stream) }
            props.getProperty("studioSecretKey", "")
        } else ""
    }

    defaultConfig {
        applicationId = "com.jadwalstudio.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 16
        versionName = "1.2.8"
        buildConfigField("String", "SUPABASE_URL", "\"https://ppdsgwcdbdhplokzzkxu.supabase.co\"")
        buildConfigField("String", "SUPABASE_KEY", "\"sb_publishable_VWQYA3ijvPGTv2HOnpWUbA_vbOQdWbi\"")
        buildConfigField("String", "SUPABASE_SECRET_KEY", "\"$secretKey\"")
        buildConfigField("String", "API_BASE_URL", "\"${providers.gradleProperty("studioApiUrl").getOrElse("https://ppdsgwcdbdhplokzzkxu.supabase.co")}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.1")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material:material-icons-extended")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
