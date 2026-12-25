import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.eyadmkv.pantryloop"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.eyadmkv.pantryloop"
        minSdk = 26
        targetSdk = 34
        // DEC-050: the versionCode is a monotonic integer that never resets, and it
        // goes up on every APK that leaves the owner's hands. major*10000 + minor*100
        // + patch leaves room for 99 minors and 99 patches per major, and puts the
        // first hand-out at 900 while every build before it stays below.
        versionCode = 904
        versionName = "0.9.4"
        vectorDrawables { useSupportLibrary = true }
        resourceConfigurations += listOf("en", "ar")
    }

    // One debug key for every machine (DEC-041). Without this, AGP creates a key
    // per machine in ~/.android, and an update signed by a new one cannot install
    // over the old: Android refuses it and the only way in is an uninstall, which
    // takes the database with it.
    // Release signing (DEC-048). The release key is not in this repository and never
    // will be: a published build signed with a key anyone can download is a build
    // anyone can forge an update for. The key's path and passwords come from the
    // environment, or from keystore.properties when a person builds by hand.
    // keystore.properties is gitignored; docs/release.md says what goes in it.
    val releaseSigning = Properties().apply {
        val fromFile = rootProject.file("keystore.properties")
        if (fromFile.exists()) fromFile.inputStream().use { load(it) }
        mapOf(
            "storeFile" to System.getenv("PANTRY_LOOP_KEYSTORE"),
            "storePassword" to System.getenv("PANTRY_LOOP_KEYSTORE_PASSWORD"),
            "keyAlias" to System.getenv("PANTRY_LOOP_KEY_ALIAS"),
            "keyPassword" to System.getenv("PANTRY_LOOP_KEY_PASSWORD"),
        ).forEach { (key, value) -> if (!value.isNullOrBlank()) setProperty(key, value) }
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("../signing/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (!releaseSigning.getProperty("storeFile").isNullOrBlank()) {
            create("release") {
                storeFile = file(releaseSigning.getProperty("storeFile"))
                storePassword = releaseSigning.getProperty("storePassword")
                keyAlias = releaseSigning.getProperty("keyAlias")
                keyPassword = releaseSigning.getProperty("keyPassword")
                storeType = "PKCS12"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Null when the key is not configured, which the guard below turns into
            // a failed build rather than an unsigned APK nobody notices.
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf("-opt-in=kotlin.RequiresOptIn")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // The commit this APK was built from, so a bug report naming a version can be
    // matched to a build. "unknown" is refused for release builds below.
    defaultConfig {
        buildConfigField("String", "GIT_SHA", "\"${gitSha()}\"")
    }


    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "META-INF/LICENSE.md",
            "META-INF/LICENSE-notice.md",
        )
    }

    lint {
        abortOnError = false
    }
}

tasks.withType<Test>().configureEach {
    systemProperty("robolectric.graphicsMode", "NATIVE")
    systemProperty("robolectric.pixelCopyRenderMode", "hardware")
    systemProperty("robolectric.logging", "stdout")
    maxHeapSize = "3g"
}

configurations.all {
    resolutionStrategy {
        // Haze pulls androidx.core 1.15, which demands compileSdk 35. The toolchain
        // here is compileSdk 34, so hold core at the 1.13 line the rest of the app uses.
        force("androidx.core:core:1.13.1", "androidx.core:core-ktx:1.13.1")
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    // Backdrop blur for the floating tab capsule. 1.4.0 is the last line built
    // against Compose 1.7, which is what this project uses.
    implementation("dev.chrisbanes.haze:haze:1.4.0")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("androidx.work:work-runtime-ktx:2.9.0")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    implementation("androidx.camera:camera-core:1.3.4")
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    implementation("androidx.camera:camera-view:1.3.4")
    implementation("com.google.zxing:core:3.5.3")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("org.robolectric:robolectric:4.12.2")
    testImplementation("androidx.room:room-testing:2.6.1")
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

/**
 * A release build without its key must fail, loudly, and say what is missing. The
 * debug key is for local builds only (DEC-041, DEC-048): an APK signed with it and
 * handed to someone else can be impersonated by anyone who has the repository.
 * Checked before any task runs, so it costs nothing when it passes.
 */
gradle.taskGraph.whenReady {
    val wantsRelease = allTasks.any { it.name == "assembleRelease" || it.name == "bundleRelease" }
    // A release build whose commit cannot be resolved would ship "unknown" in About,
    // which is the one thing that line exists to prevent.
    if (wantsRelease && gitSha() == "unknown") {
        throw GradleException(
            "This build has no commit hash because git is not available here, so About would " +
                "say \"unknown\" and a bug report could not be matched to it. Build from a git checkout.",
        )
    }
    if (wantsRelease && android.signingConfigs.findByName("release") == null) {
        throw GradleException(
            "Release signing is not configured, so this build is stopped rather than " +
                "producing an unsigned APK or one signed with the debug key. Set " +
                "PANTRY_LOOP_KEYSTORE, PANTRY_LOOP_KEYSTORE_PASSWORD, PANTRY_LOOP_KEY_ALIAS " +
                "and PANTRY_LOOP_KEY_PASSWORD, or create keystore.properties. See docs/release.md.",
        )
    }
}

/** The commit this build is from, or "unknown" outside a git checkout. */
fun gitSha(): String = runCatching {
    providers.exec {
        commandLine("git", "rev-parse", "--short=7", "HEAD")
    }.standardOutput.asText.get().trim()
}.getOrNull()?.takeIf { it.isNotEmpty() } ?: "unknown"
