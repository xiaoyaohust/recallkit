plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.recallkit.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.recallkit.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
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

    flavorDimensions += "vertical"
    productFlavors {
        create("starter") {
            dimension = "vertical"
            applicationIdSuffix = ".starter"
            resValue("string", "app_name", "RecallKit")
        }
        create("driving") {
            dimension = "vertical"
            applicationIdSuffix = ".driving"
            resValue("string", "app_name", "RecallKit Driving")
        }
        create("toefl") {
            dimension = "vertical"
            applicationIdSuffix = ".toefl"
            resValue("string", "app_name", "RecallKit TOEFL")
        }
        create("securities") {
            dimension = "vertical"
            applicationIdSuffix = ".securities"
            resValue("string", "app_name", "RecallKit Securities")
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
    }

    composeOptions {
        kotlinCompilerExtensionVersion = libs.versions.composeCompiler.get()
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:content"))
    implementation(project(":core:database"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:preferences"))
    implementation(project(":feature-home"))
    implementation(project(":feature-decks"))
    implementation(project(":feature-search"))
    implementation(project(":feature-study"))
    implementation(project(":feature-review"))
    implementation(project(":feature-progress"))
    implementation(project(":feature-settings"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.kotlinx.serialization.json)

    debugImplementation(libs.androidx.ui.tooling)
}
