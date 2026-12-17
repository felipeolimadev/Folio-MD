plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.roborazzi)
    id("ee.schimke.composeai.preview") version "0.19.17"
}

// Track the versioned golden images as task inputs; keep comparison output disposable.
roborazzi {
    outputDir.set(file("src/test/screenshots"))
    compare {
        outputDir.set(file("build/outputs/roborazzi"))
    }
}

composePreview {
    variant.set("debug")
    sdkVersion.set(36)
}

val ciKeystorePath = providers.environmentVariable("NOUS_SIGNING_KEYSTORE_PATH").orNull
val ciKeystorePassword = providers.environmentVariable("NOUS_SIGNING_STORE_PASSWORD").orNull
val ciKeyAlias = providers.environmentVariable("NOUS_SIGNING_KEY_ALIAS").orNull
val ciKeyPassword = providers.environmentVariable("NOUS_SIGNING_KEY_PASSWORD").orNull
val googleWebClientId = providers.gradleProperty("NOUS_GOOGLE_WEB_CLIENT_ID")
    .orElse(providers.environmentVariable("NOUS_GOOGLE_WEB_CLIENT_ID"))
    .getOrElse("").trim()
val ciSigningEnabled = listOf(ciKeystorePath, ciKeystorePassword, ciKeyAlias, ciKeyPassword)
    .all { !it.isNullOrBlank() }
// CI may omit signing only for explicitly allowlisted JVM-only tasks.
// Gradle includes task options and their values in taskNames (e.g. --tests PATTERN).
// Strip only the recognized test-filter option, not arbitrary arguments or tasks.
val requestedTasks = buildList {
    val args = gradle.startParameter.taskNames.iterator()
    while (args.hasNext()) {
        val arg = args.next()
        if (arg == "--tests") {
            require(args.hasNext()) { "--tests requires a pattern" }
            val pattern = args.next()
            require(!pattern.startsWith("-") && !pattern.contains(':')) { "Invalid test filter" }
        } else if (arg.startsWith("--tests=")) {
            require(arg.substringAfter('=').isNotBlank()) { "--tests requires a pattern" }
        } else {
            add(arg.substringAfterLast(':'))
        }
    }
}
val fastFeedbackTasks = setOf("compileDebugKotlin", "testDebugUnitTest",
    "recordRoborazziDebug", "verifyRoborazziDebug", "compareRoborazziDebug", "verifyAndRecordRoborazziDebug")
// The dependency report is a single explicitly allowed invocation. Gradle retains
// --configuration and its value in taskNames; do not strip arbitrary task options
// or authorize a report mixed with any APK-producing task.
val runtimeGraphOnly = gradle.startParameter.taskNames in listOf(
    listOf(":app:dependencies", "--configuration", "debugRuntimeClasspath"),
    listOf(":app:dependencies", "--configuration=debugRuntimeClasspath"),
    listOf(":app:dependencies"),
)
val jvmOnly = runtimeGraphOnly ||
    (requestedTasks.isNotEmpty() && requestedTasks.all { it in fastFeedbackTasks })
val signingRequired = (providers.environmentVariable("GITHUB_ACTIONS").orNull == "true" && !jvmOnly) ||
    requestedTasks.any { it.startsWith("assemble") || it.startsWith("bundle") ||
        it.startsWith("install") || it.startsWith("package") || it == "build" }
require(!signingRequired || ciSigningEnabled) { "NOUS unified signing credentials are required for APK builds" }
require(!ciSigningEnabled || file(requireNotNull(ciKeystorePath)).isFile) { "NOUS signing keystore missing" }

val nousCi = providers.environmentVariable("GITHUB_ACTIONS").orNull == "true" && !jvmOnly
val nousRun = if (nousCi) providers.environmentVariable("GITHUB_RUN_NUMBER").orNull?.toLongOrNull() else null
val nousAttempt = if (nousCi) providers.environmentVariable("GITHUB_RUN_ATTEMPT").orNull?.toLongOrNull() else null
val nousCode = if (nousCi) {
    require(nousRun != null && nousRun in 1L..2_099_999L && nousAttempt != null && nousAttempt in 1L..999L)
    (requireNotNull(nousRun) * 1000 + requireNotNull(nousAttempt)).toInt()
} else providers.gradleProperty("nousLocalVersionCode").orNull?.toInt() ?: 11
val nousName = if (nousCi) "1.0.19-ci.$nousRun.$nousAttempt" else "1.0.19"

android {
    namespace = "com.felipeserver.nous_readitlater"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.felipeserver.nous_readitlater"
        minSdk = 31
        targetSdk = 36
        versionCode = nousCode
        versionName = nousName
        buildConfigField("String", "NOUS_GOOGLE_WEB_CLIENT_ID", "\"${googleWebClientId.replace("\\", "\\\\").replace("\"", "\\\"")}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (ciSigningEnabled) {
            create("ciDebug") {
                storeFile = file(ciKeystorePath!!)
                storeType = "PKCS12"
                storePassword = ciKeystorePassword!!
                keyAlias = ciKeyAlias!!
                keyPassword = ciKeyPassword!!
            }
        }
    }

    buildTypes {
        getByName("debug") {
            isMinifyEnabled = false
            isShrinkResources = false
            if (ciSigningEnabled) {
                signingConfig = signingConfigs.getByName("ciDebug")
            }
        }
        release {
            if (ciSigningEnabled) signingConfig = signingConfigs.getByName("ciDebug")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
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
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

val nousPin = groovy.json.JsonSlurper().parseText(providers.fileContents(rootProject.layout.projectDirectory.file("gradle/nous-design-system.lock.json")).asText.get()) as Map<*, *>
val nousVersion = nousPin["version"] as String

dependencies {
    implementation("com.nous:designsystem:$nousVersion")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    debugImplementation("androidx.compose.runtime:runtime-tracing")
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.klead)
    implementation(libs.multiplatform.markdown.android)
    implementation(libs.multiplatform.markdown.m3)
    implementation(libs.multiplatform.markdown.coil3)
    implementation(libs.coil.network.okhttp)
    implementation(libs.okhttp)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.coil.compose)
    implementation(libs.androidsvg)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.play.services.auth)
    implementation(libs.work.runtime.ktx)
    ksp(libs.room.compiler)
    testImplementation(libs.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi.core)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.mockwebserver)
    testImplementation("org.json:json:20240303")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
