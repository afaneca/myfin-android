import java.util.Properties
import java.io.FileInputStream
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("jacoco")
    alias(libs.plugins.android.application)
    alias(libs.plugins.aboutlibraries.android)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.dagger.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.serialization)
}

val demoInstanceUrl = "https://api.demo.myfinbudget.com"
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(FileInputStream(keystorePropertiesFile))
}

android {
    namespace = "com.afaneca.myfin"
    compileSdk {
        version = release(37)
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    val versionMajor = 3
    val versionMinor = 2
    val versionPatch = 0
    val versionBuild = 0

    defaultConfig {
        applicationId = "com.afaneca.myfin"
        minSdk = 24
        targetSdk = 37
        versionCode = versionMajor * 10000 + versionMinor * 1000 + versionPatch * 100 + versionBuild
        versionName = "${versionMajor}.${versionMinor}.${versionPatch}"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        resValue("string", "demo_instance_url", demoInstanceUrl)
    }

    signingConfigs {
        create("release") {
            if (keystorePropertiesFile.exists()) {
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
                storeFile = file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
            } else if (providers.environmentVariable("ANDROID_KEYSTORE_PATH").isPresent) {
                storeFile = file(providers.environmentVariable("ANDROID_KEYSTORE_PATH").get())
                storePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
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
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    // Only the GitHub release build needs standalone APKs for each ABI.
    splits {
        abi {
            isEnable = providers.gradleProperty("releaseApkSplits").orNull == "true"
            reset()
            include("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
            isUniversalApk = true
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    bundle {
        language {
            // Both languages must be available immediately when changed in MyFin Settings.
            enableSplit = false
        }
    }

    flavorDimensions += "env"
    productFlavors {
        create("dev") {
            dimension = "env"
            applicationIdSuffix = ".dev"
            resValue("string", "app_name", "MyFin.dev")
            resValue("string", "default_api_base_url", demoInstanceUrl)
        }
        create("prod") {
            dimension = "env"
            resValue("string", "app_name", "MyFin")
            resValue("string", "default_api_base_url", demoInstanceUrl)
            signingConfig = signingConfigs.getByName("release")
        }
    }
}

kotlin {
    // Ensure the toolchain uses Java 11
    jvmToolchain(11)
    compilerOptions {
        // Set the JVM target using the enum-based DSL
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.google.dagger.hilt)
    implementation(libs.androidx.ui)
    ksp(libs.google.dagger.hilt.compiler)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.moshi)
    implementation(libs.moshi.kotlin)
    implementation(libs.moshi.adapters)
    ksp(libs.moshi.kotlin.codegen)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.datastore.core)
    implementation(libs.androidx.biometric)
    implementation(libs.timber)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.aboutlibraries.compose)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}


jacoco {
    toolVersion = "0.8.13"
}

tasks.register<JacocoReport>("budgetCoverageReport") {
    dependsOn("testDevDebugUnitTest")
    executionData(layout.buildDirectory.file("outputs/unit_test_code_coverage/devDebugUnitTest/testDevDebugUnitTest.exec"))
    classDirectories.setFrom(fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/devDebug")) {
        include("com/afaneca/myfin/ui/budgets/**/*ViewModel*.class")
        include("com/afaneca/myfin/domain/usecase/*Budget*UseCase*.class")
        include("com/afaneca/myfin/data/repository/BudgetRepository*.class")
        exclude("**/*_Factory*.class")
    })
    sourceDirectories.setFrom(files("src/main/java"))
    reports {
        html.required.set(true)
        xml.required.set(true)
    }
}

// Gradle downloads the Android framework jar Robolectric needs (with retries and the CI cache), and Robolectric runs
// offline from it, instead of fetching it from Maven itself while the tests start.
val robolectricAndroidAll: Configuration by configurations.creating { isTransitive = false }
dependencies { robolectricAndroidAll(libs.robolectric.android.all) }
val robolectricDependencyDir = layout.buildDirectory.dir("robolectric-deps")
val syncRobolectricAndroidAll by tasks.registering(Sync::class) {
    from(robolectricAndroidAll)
    into(robolectricDependencyDir)
}

// Robolectric's modern Android SDKs require Java 17+; app bytecode remains Java 11.
tasks.withType<Test>().configureEach {
    dependsOn(syncRobolectricAndroidAll)
    systemProperty("robolectric.offline", "true")
    systemProperty("robolectric.dependency.dir", robolectricDependencyDir.get().asFile.absolutePath)
    when (providers.gradleProperty("ciTestSuite").orNull) {
        "unit" -> filter { excludeTestsMatching("*UiTest") }
        "ui" -> filter { includeTestsMatching("*UiTest") }
        null -> Unit
        else -> error("ciTestSuite must be unit or ui")
    }
    maxHeapSize = "2g"
    extensions.configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
    javaLauncher.set(javaToolchains.launcherFor {
        languageVersion.set(JavaLanguageVersion.of(21))
    })
}

tasks.register<JacocoReport>("flowCoverageReport") {
    dependsOn("testDevDebugUnitTest")
    executionData(layout.buildDirectory.file("outputs/unit_test_code_coverage/devDebugUnitTest/testDevDebugUnitTest.exec"))
    classDirectories.setFrom(fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/devDebug")) {
        listOf("accounts", "categories", "entities", "main", "transactions").forEach { feature ->
            include("com/afaneca/myfin/ui/$feature/**/*ViewModel*.class")
        }
        include("com/afaneca/myfin/ui/login/LoginViewModel*.class")
        listOf("Account", "Categor", "Entit", "Transaction", "Login", "Logout").forEach { name ->
            include("com/afaneca/myfin/domain/usecase/*${name}*UseCase*.class")
        }
        include("com/afaneca/myfin/data/repository/AuthRepository*.class")
        include("com/afaneca/myfin/data/source/InMemoryDataSource*.class")
        include("com/afaneca/myfin/data/source/DataStorePersistentDataSource*.class")
        exclude("**/*_Factory*.class")
        exclude("**/*Budget*.class")
    })
    sourceDirectories.setFrom(files("src/main/java"))
    reports {
        html.required.set(true)
        xml.required.set(true)
    }
}
