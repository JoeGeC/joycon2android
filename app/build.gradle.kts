import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.joegec.joycon2android"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.joegec.joycon2android"
        minSdk = 24
        targetSdk = 36
        versionCode = 19
        versionName = "3.4.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    ndkVersion = "28.2.13676358"

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }

    androidResources {
        generateLocaleConfig = true
    }

    testOptions {
        // android.util.Log no-ops on the JVM instead of throwing (DsuServer logs in its loops)
        unitTests.isReturnDefaultValues = true
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

// Same as the compose convention plugin's: docs/architecture.md#live-input
composeCompiler {
    stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("compose-stability.conf"))
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:session"))
    implementation(project(":core:emulatorconfig"))
    implementation(project(":core:buttonmapping:domain"))
    implementation(project(":core:buttonmapping:data"))
    implementation(project(":core:buttonmapping:presentation"))
    implementation(project(":feature:dsu:domain"))
    implementation(project(":feature:dsu:data"))
    implementation(project(":feature:dsu:presentation"))
    implementation(project(":feature:assignment:domain"))
    implementation(project(":feature:assignment:data"))
    implementation(project(":feature:assignment:presentation"))
    implementation(project(":feature:gamepad:domain"))
    implementation(project(":feature:gamepad:data"))
    implementation(project(":feature:gamepad:presentation"))
    implementation(project(":feature:connection:domain"))
    implementation(project(":feature:connection:data"))
    implementation(project(":feature:connection:presentation"))
    implementation(project(":feature:update:domain"))
    implementation(project(":feature:update:data"))
    implementation(project(":feature:update:presentation"))
    implementation(project(":feature:settings:domain"))
    implementation(project(":feature:settings:data"))
    implementation(project(":feature:settings:presentation"))
    implementation(project(":feature:output:domain"))
    implementation(project(":feature:output:data"))
    implementation(project(":feature:output:presentation"))
    implementation(project(":feature:diagnostics:domain"))
    implementation(project(":feature:diagnostics:data"))
    implementation(project(":feature:diagnostics:presentation"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.glance.appwidget)
    // Overrides Glance's WorkManager 2.7.1, whose Room R8 rule lets full mode strip WorkDatabase_Impl's constructor.
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
