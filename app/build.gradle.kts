import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.File
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// ---- Secrets (optional, gitignored) ----
val secretsProperties = Properties().apply {
    val file = rootProject.file("secrets.properties")
    if (file.exists()) file.inputStream().use(::load)
}
fun secret(key: String, default: String): String =
    secretsProperties.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() } ?: default

val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testBannerId = "ca-app-pub-3940256099942544/6300978111"
val testRewardedId = "ca-app-pub-3940256099942544/5224354917"
val testInterstitialId = "ca-app-pub-3940256099942544/1033173712"

val revenueCatKey = secret("REVENUECAT_GOOGLE_API_KEY", "")
val admobAppId = secret("ADMOB_APP_ID", testAdmobAppId)
val admobBannerId = secret("ADMOB_BANNER_AD_UNIT_ID", testBannerId)
val admobRewardedId = secret("ADMOB_REWARDED_AD_UNIT_ID", testRewardedId)
val admobInterstitialId = secret("ADMOB_INTERSTITIAL_AD_UNIT_ID", testInterstitialId)
// Release builds only show ads once real AdMob IDs are configured (never ship Google test ads).
val releaseAdsEnabled = secretsProperties.getProperty("ADS_ENABLED")?.trim()?.toBooleanStrictOrNull()
    ?: (admobAppId != testAdmobAppId)

// ---- Signing ----
val signingPropsFile = listOf(
    rootProject.file("keystore.properties"),
    File(System.getProperty("user.home"), ".config/solosoft/cluefiles-signing.properties"),
).firstOrNull { it.exists() }
val signingProps = Properties().apply { signingPropsFile?.inputStream()?.use(::load) }
val hasSigning = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
    .all { !signingProps.getProperty(it).isNullOrBlank() }

fun q(value: String) = "\"$value\""

android {
    namespace = "com.solosoft.cluefiles"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.solosoft.cluefiles"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        vectorDrawables.useSupportLibrary = true
        buildConfigField("String", "REVENUECAT_GOOGLE_API_KEY", q(revenueCatKey))
    }

    if (hasSigning) {
        signingConfigs {
            create("release") {
                storeFile = file(signingProps.getProperty("storeFile"))
                storePassword = signingProps.getProperty("storePassword")
                keyAlias = signingProps.getProperty("keyAlias")
                keyPassword = signingProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            manifestPlaceholders["ADMOB_APP_ID"] = testAdmobAppId
            buildConfigField("String", "ADMOB_BANNER_AD_UNIT_ID", q(testBannerId))
            buildConfigField("String", "ADMOB_REWARDED_AD_UNIT_ID", q(testRewardedId))
            buildConfigField("String", "ADMOB_INTERSTITIAL_AD_UNIT_ID", q(testInterstitialId))
            buildConfigField("boolean", "ADS_ENABLED", "true")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            manifestPlaceholders["ADMOB_APP_ID"] = admobAppId
            buildConfigField("String", "ADMOB_BANNER_AD_UNIT_ID", q(admobBannerId))
            buildConfigField("String", "ADMOB_REWARDED_AD_UNIT_ID", q(admobRewardedId))
            buildConfigField("String", "ADMOB_INTERSTITIAL_AD_UNIT_ID", q(admobInterstitialId))
            buildConfigField("boolean", "ADS_ENABLED", releaseAdsEnabled.toString())
            if (hasSigning) signingConfig = signingConfigs.getByName("release")
        }
    }

    bundle {
        language { enableSplit = false }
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
        unitTests.isReturnDefaultValues = true
    }

    packaging.resources.excludes += setOf(
        "META-INF/DEPENDENCIES",
        "META-INF/LICENSE*",
        "META-INF/NOTICE*",
    )
}

kotlin.compilerOptions.jvmTarget.set(JvmTarget.JVM_17)

tasks.withType<Test>().configureEach {
    maxParallelForks = 1
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.08.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("com.revenuecat.purchases:purchases:10.16.1")
    implementation("com.google.android.gms:play-services-ads:25.4.0")
    implementation("com.google.android.play:review-ktx:2.0.2")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
