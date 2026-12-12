import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.roborazzi)
}

// The app version comes from the git tag (vMAJOR.MINOR.PATCH); nothing to edit here.
// CI tag builds read it from GITHUB_REF_NAME; local builds use the nearest v* tag.
val versionTag: String = providers.environmentVariable("GITHUB_REF_NAME")
    .filter { it.startsWith("v") }
    .orElse(
        providers.exec {
            commandLine("git", "describe", "--tags", "--abbrev=0", "--match", "v*")
            isIgnoreExitValue = true
        }.standardOutput.asText.map { it.trim() }
    )
    .get()
val versionParts: List<Int>? = Regex("""v(\d+)\.(\d+)\.(\d+)""")
    .matchEntire(versionTag)?.destructured?.toList()?.map(String::toInt)
versionParts?.let { (_, minor, patch) ->
    require(minor < 100 && patch < 100) { "Minor and patch must be < 100 to fit versionCode: $versionTag" }
}
// e.g. v2.2.25 -> versionCode 20225. Untagged builds (e.g. branch CI) get a dev version.
val appVersionCode = versionParts?.let { (major, minor, patch) -> major * 10000 + minor * 100 + patch } ?: 1
val appVersionName = versionParts?.joinToString(".") ?: "0.0.0-dev"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

android {
    namespace = "com.wolfcola.equatecontinued"
    compileSdk = 37

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        viewBinding = true
    }

    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("KEYSTORE_FILE") ?: "${rootProject.projectDir}/release-key.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD") ?: ""
            keyAlias = System.getenv("KEY_ALIAS") ?: "equate"
            keyPassword = System.getenv("KEY_PASSWORD") ?: ""
        }
    }

    defaultConfig {
        applicationId = "com.wolfcola.equatecontinued"
        minSdk = 33
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName

    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isShrinkResources = true
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    testOptions {
        unitTests {
            // Robolectric UI tests need the merged resources, layouts and assets
            isIncludeAndroidResources = true
            all { it.maxHeapSize = "2g" }
        }
    }
}

// Golden images live in the repo so verifyRoborazziDebug can diff against them
roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
    }
}

dependencies {
    implementation(libs.material)
    implementation(libs.androidx.preference)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.livedata)
    implementation(libs.androidx.viewpager2)
    implementation(libs.androidx.constraintlayout)
    // only the debug SimpleIdlingResource talks to Espresso; release gets a no-op
    debugImplementation(libs.espresso.idling.resource)

    testImplementation(libs.junit)
    testImplementation(libs.mockito.core)
    testImplementation(libs.json)

    // Robolectric UI tests: behavior (Espresso) and screenshots (Roborazzi)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.espresso.core)
    testImplementation(libs.espresso.contrib)
}
