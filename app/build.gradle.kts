import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val ublockVersion: String = libs.versions.ublock.get()

android {
    namespace = "com.verisonder.sonderweb"
    // GeckoView 159 needs Android API 37.2 (same form Mozilla uses for Firefox).
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.verisonder.sonderweb"
        minSdk = 26
        targetSdk = 35
        versionCode = 70
        versionName = "10.0.0"
        buildConfigField("String", "UBLOCK_VERSION", "\"$ublockVersion\"")
        // The engine is large; ship the 64-bit ARM build only (every current phone).
        ndk { abiFilters += listOf("arm64-v8a") }
    }

    signingConfigs {
        create("release") {
            // Supplied by CI from repository secrets. Absent locally, so the release build
            // falls back to the debug key.
            val storeFilePath = System.getenv("RELEASE_STORE_FILE")?.trim()
            if (!storeFilePath.isNullOrEmpty()) {
                storeFile = file(storeFilePath)
                storePassword = System.getenv("RELEASE_STORE_PASSWORD")?.trim()
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")?.trim()
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")?.trim()
                    ?: System.getenv("RELEASE_STORE_PASSWORD")?.trim()
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (System.getenv("RELEASE_STORE_FILE") != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    // Two apps from the same code, installable side by side: SonderWeb, and SonderWeb Sync with
    // Firefox Sync (Mozilla account sign-in, saved passwords). Only the second carries Mozilla's
    // sync libraries; its own code is in src/sync, and src/standard has stand-ins.
    flavorDimensions += "edition"
    productFlavors {
        create("standard") {
            dimension = "edition"
            buildConfigField("boolean", "FIREFOX_SYNC", "false")
            buildConfigField("String", "APK_NAME", "\"SonderWeb\"")
        }
        create("sync") {
            dimension = "edition"
            applicationIdSuffix = ".sync"
            buildConfigField("boolean", "FIREFOX_SYNC", "true")
            buildConfigField("String", "APK_NAME", "\"SonderWeb-Sync\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        // The default pattern drops asset folders starting with "_", which removes uBlock
        // Origin's _locales folder and stops it from loading. Keep everything but VCS junk.
        ignoreAssetsPattern = "!.svn:!.git:!.ds_store:!*.scc:!CVS:!thumbs.db:!picasa.ini:!*~"
    }

    packaging {
        // Compress the engine's native libraries: about 75 MB less to download. They are
        // unpacked once at install.
        jniLibs.useLegacyPackaging = true
    }

    testOptions {
        unitTests {
            isReturnDefaultValues = true
            all {
                it.testLogging {
                    events("passed", "failed", "skipped")
                }
            }
        }
    }
}

// uBlock Origin ships inside the app as a built-in extension. The signed Firefox build is
// downloaded once per version and unpacked into src/main/assets/extensions/ublock (not committed).
val ublockXpi = layout.buildDirectory.file("ublock/uBlock0_$ublockVersion.firefox.signed.xpi")

val downloadUblock by tasks.registering {
    val out = ublockXpi
    outputs.file(out)
    doLast {
        val target = out.get().asFile
        if (target.length() > 0) return@doLast
        target.parentFile.mkdirs()
        val url = "https://github.com/gorhill/uBlock/releases/download/$ublockVersion/" +
            "uBlock0_$ublockVersion.firefox.signed.xpi"
        val tmp = File(target.path + ".part")
        URI(url).toURL().openStream().use { input -> tmp.outputStream().use { input.copyTo(it) } }
        check(tmp.length() > 100_000) { "uBlock Origin download looks wrong (${tmp.length()} bytes)" }
        tmp.renameTo(target)
    }
}

val unpackUblock by tasks.registering(Sync::class) {
    dependsOn(downloadUblock)
    from(zipTree(ublockXpi)) {
        // Signature files only matter for installed add-ons, not built-in ones.
        exclude("META-INF/**")
        // Its panel gets SonderWeb's look (ublock-look/), loaded after uBlock's own styles.
        filesMatching("popup-fenix.html") {
            filter { line ->
                line
                    .replace(
                        "<link rel=\"stylesheet\" href=\"css/popup-fenix.css\">",
                        "<link rel=\"stylesheet\" href=\"css/popup-fenix.css\">\n<link rel=\"stylesheet\" href=\"css/sonderweb.css\">",
                    )
                    .replace("</body>", "<script src=\"js/sonderweb.js\"></script>\n</body>")
            }
        }
    }
    from(layout.projectDirectory.dir("ublock-look")) {
        include("sonderweb.css")
        into("css")
    }
    from(layout.projectDirectory.dir("ublock-look")) {
        include("sonderweb.js")
        into("js")
    }
    from(layout.projectDirectory.dir("src/main/res/font")) {
        include("inter_regular.ttf", "inter_semibold.ttf", "theme_*.ttf")
        into("css/fonts")
    }
    into(layout.projectDirectory.dir("src/main/assets/extensions/ublock"))
}

// The built-in "SonderWeb look" extension uses the app's own font files (copied, not committed).
val styleFonts by tasks.registering(Sync::class) {
    from(layout.projectDirectory.dir("src/main/res/font")) {
        include("inter_regular.ttf", "inter_semibold.ttf", "theme_*.ttf")
    }
    into(layout.projectDirectory.dir("src/main/assets/extensions/style/fonts"))
}

tasks.named("preBuild") { dependsOn(unpackUblock, styleFonts) }

// Mozilla's telemetry library comes along with the sync libraries; its native part is a copy of
// the engine's own libxul.so (GeckoView already carries it), so it's left out, as Firefox does.
// Telemetry itself is never started: nothing is sent.
configurations.configureEach {
    exclude(group = "org.mozilla.telemetry", module = "glean-native")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.icons)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.geckoview)
    // Circle to search: reads the words on the screenshot, on the phone (model inside the app).
    implementation(libs.mlkit.text)
    // SonderWeb Sync only: Firefox Sync (Mozilla account, bookmarks, history, open tabs, passwords, addresses, cards).
    "syncImplementation"(libs.appservices.fxaclient)
    "syncImplementation"(libs.appservices.logins)
    "syncImplementation"(libs.appservices.places)
    "syncImplementation"(libs.appservices.tabs)
    "syncImplementation"(libs.appservices.autofill)
    "syncImplementation"(libs.appservices.syncmanager)
    "syncImplementation"(libs.appservices.viaduct)
    "syncImplementation"(libs.appservices.init)

    testImplementation(libs.junit)
    // Android's own JSON is empty in tests; this one really reads and writes.
    testImplementation(libs.json)
}
