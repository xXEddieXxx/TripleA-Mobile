plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Push (debug builds) needs the Firebase config, which is never committed (.gitignore). Without it the app builds and
// runs without push: PushPlatform finds no FirebaseApp and gives no token.
if (file("google-services.json").exists()) apply(plugin = "com.google.gms.google-services")

android {
    namespace = "org.triplea.mobile.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "org.triplea.mobile"
        minSdk = 29
        targetSdk = 37
        // Set by the workflows: the release workflow passes the version it publishes (0.2.0 ->
        // versionCode 200), the dev build a date/commit name. Local builds are "0.0.0-local".
        versionCode = (providers.gradleProperty("APP_VERSION_CODE").orNull ?: "1").toInt()
        versionName = providers.gradleProperty("APP_VERSION").orNull ?: "0.0.0-local"
    }

    // Release builds are signed with a real key when release.keystore / RELEASE_* properties are
    // given (see README); never with the debug key. Without a key the APK is left unsigned.
    val keystoreFile = rootProject.file(providers.gradleProperty("RELEASE_STORE_FILE").orNull ?: "release.keystore")
    if (keystoreFile.exists()) {
        signingConfigs.create("release") {
            storeFile = keystoreFile
            storePassword = providers.gradleProperty("RELEASE_STORE_PASSWORD").orNull ?: System.getenv("RELEASE_STORE_PASSWORD")
            keyAlias = providers.gradleProperty("RELEASE_KEY_ALIAS").orNull ?: System.getenv("RELEASE_KEY_ALIAS")
            keyPassword = providers.gradleProperty("RELEASE_KEY_PASSWORD").orNull ?: System.getenv("RELEASE_KEY_PASSWORD")
        }
    }

    // The dev workflow writes its stored key to dev.keystore: AGP ignores ~/.android/debug.keystore
    // on the runner and made a new key per build, so no dev build installed over the one before.
    val devKeystore = rootProject.file("dev.keystore")
    if (devKeystore.exists()) {
        signingConfigs.getByName("debug") {
            storeFile = devKeystore
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            // R8 shrinks the AndroidX / Kotlin side; the engine is kept whole because it relies on
            // reflection and Java serialization (see proguard-rules.pro)
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystoreFile.exists()) signingConfig = signingConfigs.getByName("release")
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            pickFirsts += setOf(
                "META-INF/services/javax.xml.stream.XMLInputFactory",
                "META-INF/services/javax.xml.stream.XMLOutputFactory",
                "META-INF/services/javax.xml.stream.XMLEventFactory",
            )
            // the libraries' license and notice files ship in the APK, as their licenses ask;
            // several jars use the same file names, so those are joined into one file
            val licenseFiles = setOf(
                "/META-INF/LICENSE", "/META-INF/LICENSE.txt", "/META-INF/LICENSE.md",
                "/META-INF/NOTICE", "/META-INF/NOTICE.txt", "/META-INF/NOTICE.md",
            )
            excludes -= licenseFiles
            merges += licenseFiles
            excludes += setOf(
                "META-INF/DEPENDENCIES",
                "META-INF/INDEX.LIST",
                "META-INF/versions/9/module-info.class",
                "module-info.class",
                // Woodstox validation schema factories: the schema classes are not shipped
                "META-INF/services/org.codehaus.stax2.validation.*",
            )
        }
    }
    // plain JVM tests of app logic that needs no Android (./gradlew :app:testDebugUnitTest)
    testOptions.unitTests.all { it.useJUnitPlatform() }
}

dependencies {
    implementation(project(":engine"))
    implementation(project(":online"))
    implementation(project(":online-client"))
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)

    // StAX XML parser: the JDK ships one, Android does not.
    implementation(libs.stax.api)
    implementation(libs.stax2.api)
    implementation(libs.woodstox.core)

    implementation(libs.slf4j.simple)

    debugImplementation(libs.compose.ui.tooling)
    // push for online play, which only debug builds have; release builds stay free of Firebase and its permissions
    debugImplementation(libs.firebase.messaging)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.org.json)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
