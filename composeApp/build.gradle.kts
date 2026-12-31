import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    id("com.android.application")
    id("buildsrc.convention.compose-multiplatform")
    id("buildsrc.convention.desktop-packaging")
    id("buildsrc.convention.quality-gates")
}

// Single source of truth for the app version (stable default from gradle.properties,
// overridden by CI for nightly builds). jpackage uses only the numeric base for MSI.
val meloVersion: String = providers.gradleProperty("melo.version").getOrElse("2.7.0")
val meloPackageVersion: String = meloVersion.substringBefore('-')

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    // iosX64 is no longer published by Compose Multiplatform 1.11+ (Apple x86_64 dropped).
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(project(":core"))
                implementation(project(":data"))

                implementation(libs.lifecycle.viewmodel.compose)
                implementation(libs.lifecycle.runtime.compose)

                // Koin
                implementation(libs.koinCore)
                implementation(libs.koinCompose)
                implementation(libs.koinComposeViewModel)

                // Ktor & Serialization
                implementation(libs.ktorClientCore)
                implementation(libs.ktorClientContentNegotiation)
                implementation(libs.ktorSerializationKotlinxJson)
                implementation(libs.kotlinxSerialization)

                // Compose Icons
                implementation(libs.material.icons.extended)

                // Dynamic Palette
                implementation(libs.kmpaletteCore)
                implementation(libs.kmpaletteByteArray)

                implementation(libs.reorderable)
            }
        }
        val androidMain by getting {
            dependencies {
                implementation(libs.androidx.activityCompose)
                implementation(libs.koinAndroid)
                implementation(libs.coilCompose)
                implementation(libs.coilNetworkKtor)
                implementation(libs.androidx.media3.session)
                implementation(libs.androidx.media3.exoplayer)
                implementation(libs.ktorClientWebsockets)
            }
        }
        val iosMain by getting {
        }
        val jvmMain by getting {
            dependencies {
                implementation(libs.kotlinx.coroutines.swing)
                implementation(libs.coilCompose)
                implementation(libs.coilNetworkKtor)
                implementation(libs.sqliteJdbc)
                implementation(libs.jmtc)
                implementation(libs.jnaPlatform)
                implementation(libs.slf4jSimple)
                implementation(libs.kdiscordipc)
            }
        }
        commonTest {
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.kotlinxCoroutinesTest)
            }
        }
        jvmTest {
            dependencies {
                implementation(libs.mockk)
            }
        }
    }
}

configure<com.android.build.api.dsl.ApplicationExtension> {
    namespace = "com.github.adriianh.melo"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.github.adriianh.melo"
        minSdk = 24
        targetSdk = 37
        versionCode = 8
        versionName = meloVersion
        manifestPlaceholders["appName"] = "Melo"
    }
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        create("release") {
            val keystorePath =
                System.getenv("KEYSTORE_PATH") ?: (project.findProperty("KEYSTORE_PATH") as? String)
            if (keystorePath != null && file(keystorePath).exists()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                    ?: (project.findProperty("KEYSTORE_PASSWORD") as? String)
                keyAlias =
                    System.getenv("KEY_ALIAS") ?: (project.findProperty("KEY_ALIAS") as? String)
                keyPassword = System.getenv("KEY_PASSWORD")
                    ?: (project.findProperty("KEY_PASSWORD") as? String)
            } else {
                val debugConfig = getByName("debug")
                storeFile = debugConfig.storeFile
                storePassword = debugConfig.storePassword
                keyAlias = debugConfig.keyAlias
                keyPassword = debugConfig.keyPassword
            }
        }
    }
    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            manifestPlaceholders["appName"] = "Melo Debug"
        }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
        create("staging") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            manifestPlaceholders["appName"] = "Melo Dev"
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    sourceSets {
        getByName("staging") {
            res.srcDir("src/androidDebug/res")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

compose.resources {
    publicResClass = false
    packageOfResClass = "com.github.adriianh.melo.resources"
}

compose.desktop {
    application {
        mainClass = "com.github.adriianh.melo.MainKt"

        jvmArgs +=
            listOf(
                "-XX:+UnlockExperimentalVMOptions",
                "-XX:-UseJVMCICompiler",
                "-XX:TieredStopAtLevel=1",
                "-Xshare:auto",
                "-Xms32m",
                "-Xmx256m",
                "-Xss512k",
                "-XX:+UseSerialGC",
                "-XX:MinHeapFreeRatio=15",
                "-XX:MaxHeapFreeRatio=30",
                "-XX:+UseStringDeduplication",
                "-XX:CICompilerCount=2",
                "-XX:ReservedCodeCacheSize=64m",
                "-XX:+UseCodeCacheFlushing",
                "-XX:MaxMetaspaceSize=128m",
                "-XX:CompressedClassSpaceSize=32m",
                "-XX:MaxDirectMemorySize=64m",
                "-Dskia.resource.cache.maxBytes=16777216",
                "-Dkotlinx.coroutines.defaultParallelism=4",
                "-Dkotlinx.coroutines.io.parallelism=8",
            )

        nativeDistributions {
            // Note: Each format can only be built on its native OS (jpackage limitation).
            // CI builds each on the appropriate runner (macOS, Windows, Ubuntu).
            targetFormats(
                TargetFormat.Dmg, // macOS disk image
                TargetFormat.Msi, // Windows MSI installer (for enterprise/silent installs)
                TargetFormat.Exe, // Windows EXE installer (NSIS, user-friendly wizard)
                TargetFormat.Deb, // Debian/Ubuntu package
                // TargetFormat.Rpm,    // Fedora/RHEL package (uncomment if rpmbuild is installed)
            )

            packageName = "Melo"
            packageVersion = meloPackageVersion
            vendor = "Adriianh"
            description = "Melo"
            copyright = "© 2025 Adriianh. Licensed under GPLv3."
            // licenseFile.set(project.rootProject.file("LICENSE"))

            linux {
                packageName = "melo"
                debMaintainer = "adriianh@github.com"
                appCategory = "Audio"
                shortcut = true
                menuGroup = "AudioVideo"
                iconFile.set(project.file("src/jvmMain/resources/icons/icon.png"))
            }
            macOS {
                bundleID = "com.github.adriianh.melo"
                dockName = "Melo"
                iconFile.set(project.file("src/jvmMain/resources/icons/icon.icns"))
            }
            windows {
                menuGroup = "Melo"
                menu = true
                shortcut = true
                dirChooser = true
                perUserInstall = true
                upgradeUuid = "d3b07384-d9a1-4e3b-8c1a-2f0e5a8d7b42"
                iconFile.set(project.file("src/jvmMain/resources/icons/icon.ico"))
            }

            modules(
                "java.base",
                "java.desktop",
                "java.logging",
                "java.management",
                "java.sql",
                "jdk.crypto.ec",
                "jdk.net",
                "jdk.security.auth",
                "jdk.unsupported",
            )

            appResourcesRootDir.set(layout.buildDirectory.dir("app-resources"))
        }
    }
}

dependencies {
    debugImplementation(libs.ui.tooling)
}
