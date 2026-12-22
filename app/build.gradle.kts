import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.firebase.appdistribution)
    alias(libs.plugins.firebase.crashlytics)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.screenshot)
    id("snutt.openapi-codegen")
}

ktlint {
    reporters {
        reporter(org.jlleitschuh.gradle.ktlint.reporter.ReporterType.PLAIN)
        reporter(org.jlleitschuh.gradle.ktlint.reporter.ReporterType.CHECKSTYLE)
        reporter(org.jlleitschuh.gradle.ktlint.reporter.ReporterType.HTML)
    }
    filter {
        exclude("**/generated/**")
        include("**/java/**")
    }
}

val versionProps =
    Properties().apply {
        load(FileInputStream(File(rootProject.rootDir, "version.properties")))
    }

android {
    namespace = "com.wafflestudio.snutt2"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.wafflestudio.snutt2"
        minSdk = 24
        targetSdk = 37
    }

    androidResources {
        // res/values-* 를 스캔해 _generated_res_locale_config 를 빌드 시 자동 생성한다.
        // 시스템 "앱별 언어 설정"(API 33+) 노출에 사용. 지원 언어 추가 시 자동 반영된다.
        generateLocaleConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    signingConfigs {
        create("release") {
            keyAlias = System.getenv("SIGNING_KEY_ALIAS")
            keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            storeFile = file("keystore/android.jks")
            storePassword = System.getenv("SIGNING_STORE_PASSWORD")
        }
    }

    buildTypes {
        getByName("debug") {
            isDefault = true
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }

        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    flavorDimensions.add("mode")

    productFlavors {
        create("dev") {
            isDefault = true
            applicationIdSuffix = ".dev"

            val propertyVersionName = versionProps.getProperty("snuttVersionName")
            versionCode = SemVer.sementicVersionToSerializedCode(propertyVersionName).toInt()
            versionName = propertyVersionName
            configure<com.google.firebase.appdistribution.gradle.AppDistributionExtension> {
                artifactType = "APK"
                groups = "android-users"
                serviceCredentialsFile = "gcp-service-account-dev.json"
                appId = System.getenv("FIREBASE_APP_ID")
            }
        }

        create("live") {
            applicationIdSuffix = ".live"

            val propertyVersionName = versionProps.getProperty("snuttVersionName")
            versionCode = SemVer.sementicVersionToSerializedCode(propertyVersionName).toInt()
            versionName = propertyVersionName
            configure<com.google.firebase.appdistribution.gradle.AppDistributionExtension> {
                artifactType = "AAB"
                groups = "android-user"
                serviceCredentialsFile = "gcp-service-account-live.json"
                appId = System.getenv("FIREBASE_APP_ID")
            }
        }
    }

    buildFeatures {
        compose = true
        viewBinding = true
        buildConfig = true
    }

    @Suppress("UnstableApiUsage")
    experimentalProperties["android.experimental.enableScreenshotTest"] = true

    lint {
        baseline = file("lint-baseline.xml")
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

composeCompiler {
    if (project.findProperty("composeCompilerReports") == "true") {
        val reportsDir = layout.buildDirectory.dir("compose_compiler")
        reportsDestination = reportsDir
        metricsDestination = reportsDir
    }
}

// Workaround: compose-screenshot alpha14 의 layoutlib 번들 stdlib 이 Kotlin 2.3.20 의
// `kotlin.jvm.internal.KotlinGenericDeclaration` 을 모른다. kotlin-reflect 만 2.3.0 으로
// 고정해 ClassNotFoundException 을 피한다. main 코드는 2.3.20 유지.
configurations.configureEach {
    if (name.contains("screenshot", ignoreCase = true)) {
        resolutionStrategy.force("org.jetbrains.kotlin:kotlin-reflect:2.3.0")
    }
}

dependencies {
    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.paging.testing)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
    debugImplementation(libs.compose.ui.tooling)

    // Compose Preview Screenshot Test
    screenshotTestImplementation(platform(libs.compose.bom))
    screenshotTestImplementation(libs.compose.ui.tooling)
    screenshotTestImplementation(libs.screenshot.validation.api)

    // Android Core
    implementation(libs.material)
    implementation(libs.bundles.kotlin.core)

    // Networking
    implementation(libs.moshi)
    implementation(libs.moshi.adapters)
    ksp(libs.moshi.kotlin.codegen)
    implementation(libs.bundles.retrofit)

    // Dependency Injection
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    // Navigation
    implementation(libs.navigation.compose)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.bundles.firebase)

    // Compose
    val composeBom = platform(libs.compose.bom)
    implementation(composeBom)
    implementation(libs.bundles.compose)
    implementation(libs.compose.material.navigation)
    implementation(libs.paging.compose)
    implementation(libs.bundles.lifecycle)
    implementation(libs.hilt.navigation.compose)

    // UI & Misc
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.browser)
    implementation(libs.facebook.login)
    implementation(libs.timber)
    implementation(libs.androidx.core.splashscreen)

    // Image Loading
    implementation(libs.coil.compose)

    // JSON
    implementation(libs.gson)

    // Maps
    implementation(libs.naver.map)
    implementation(libs.naver.map.compose)

    // Authentication
    implementation(libs.google.auth)

    // Kakao SDK
    implementation(libs.bundles.kakao)

    // Serialization
    implementation(libs.kotlinx.serialization.json)

    // Haze
    implementation(libs.haze)

    // Desugaring
    coreLibraryDesugaring(libs.desugar.jdk.libs)
}
