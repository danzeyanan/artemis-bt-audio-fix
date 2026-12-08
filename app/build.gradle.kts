plugins {
    id("com.android.application")
}

android {
    namespace = "io.lanzao.artemisaudiofix"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.lanzao.artemisaudiofix"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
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
}

dependencies {
    compileOnly(project(":xposed-stub"))
}
