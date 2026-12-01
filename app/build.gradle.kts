plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "pt.ubi.pdm.lembrete"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "pt.ubi.pdm.lembrete"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        viewBinding = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    testImplementation(libs.junit)
}
