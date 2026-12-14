plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    id("ee.schimke.composeai.preview") version "0.19.17"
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
val signingRequired = providers.environmentVariable("GITHUB_ACTIONS").orNull == "true" || gradle.startParameter.taskNames.any { it.substringAfterLast(':').let { name -> name.startsWith("assemble") || name.startsWith("bundle") || name.startsWith("install") || name.startsWith("package") || name == "build" } }
require(!signingRequired || ciSigningEnabled) { "NOUS unified signing credentials are required for APK builds" }
require(!ciSigningEnabled || file(requireNotNull(ciKeystorePath)).isFile) { "NOUS signing keystore missing" }

val nousCi = providers.environmentVariable("GITHUB_ACTIONS").orNull == "true"
val nousRun = providers.environmentVariable("GITHUB_RUN_NUMBER").orNull?.toLongOrNull()
val nousAttempt = providers.environmentVariable("GITHUB_RUN_ATTEMPT").orNull?.toLongOrNull()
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

val nousPin = groovy.json.JsonSlurper().parse(rootProject.file("gradle/nous-design-system.lock.json")) as Map<*, *>
val nousVersion = nousPin["version"] as String

dependencies {
    implementation("com.nous:designsystem:$nousVersion")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.klead)
    implementation(libs.readability4k)
    implementation(libs.xberg.html.to.markdown)
    implementation(libs.enriched.markdown.compose)
    implementation(libs.multiplatform.markdown.android)
    implementation(libs.multiplatform.markdown.m3)
    implementation(libs.multiplatform.markdown.coil3)
    implementation(libs.coil.network.okhttp)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.coil.compose)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.play.services.auth)
    implementation(libs.work.runtime.ktx)
    ksp(libs.room.compiler)
    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
