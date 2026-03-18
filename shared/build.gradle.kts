import org.gradle.testing.jacoco.tasks.JacocoReport
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.lib)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.sqldelight)
    jacoco
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    // JVM target — lets commonTest run in CI without Android SDK
    jvm()

    // listOf(iosArm64(), iosSimulatorArm64()).forEach { iosTarget ->
    //     iosTarget.binaries.framework {
    //         baseName = "shared"
    //         isStatic = true
    //     }
    // }

    sourceSets {
        commonMain.dependencies {
            // Coroutines + DateTime
            implementation(libs.coroutines.core)
            implementation(libs.datetime)

            // Ktor HTTP + WebSocket
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.neg)
            implementation(libs.ktor.serialization.json)
            implementation(libs.ktor.client.websockets)
            implementation(libs.ktor.client.logging)

            // Serialization
            implementation(libs.kotlinx.serialization.json)

            // SQLDelight
            implementation(libs.sqldelight.coroutines)

            // Koin
            implementation(libs.koin.core)

            // KMP ViewModel + Lifecycle
            implementation(libs.lifecycle.viewmodel)
            implementation(libs.lifecycle.runtime.compose)

            // Navigation (KMP-ready via JetBrains)
            implementation(libs.navigation.compose)

            // Kermit logging
            implementation(libs.kermit)
        }

        androidMain.dependencies {
            implementation(libs.ktor.client.android)
            implementation(libs.sqldelight.android)
            implementation(libs.coroutines.android)
            implementation(libs.koin.android)
            implementation(libs.kermit.crashlytics)
        }

        // val iosMain by creating {
        //     dependsOn(commonMain.get())
        //     dependencies {
        //         implementation(libs.ktor.client.darwin)
        //         implementation(libs.sqldelight.native)
        //     }
        // }
        // val iosArm64Main by getting { dependsOn(iosMain) }
        // val iosSimulatorArm64Main by getting { dependsOn(iosMain) }
        //
        // iosMain.kotlin.srcDir("src/iosMain/kotlin")

        val jvmMain by getting {
            dependencies {
                implementation(libs.sqldelight.sqlite)
            }
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotest.assertions)
            implementation(libs.coroutines.test)
            implementation(libs.turbine)
            implementation(libs.ktor.client.mock)
            implementation(libs.koin.test)
        }
    }
}

android {
    namespace  = "app.worldmonitor.shared"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    sourceSets["main"].manifest.srcFile("src/androidMain/AndroidManifest.xml")
}

sqldelight {
    databases {
        create("WorldMonitorDatabase") {
            packageName.set("app.worldmonitor.shared.data.local")
        }
    }
}

// ── Jacoco (mirrors Actual-Pocket setup) ─────────────────────────────────────
jacoco {
    toolVersion = "0.8.12"
}

tasks.register<JacocoReport>("jacocoJvmTestReport") {
    dependsOn(tasks.named("jvmTest"))

    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }

    val exclusions = listOf(
        "**/data/local/**",          // SQLDelight generated code
        "**/*Database*",
        "**/*Queries*",
        "**/BuildConfig*",
        "**/ui/**"
    )

    val jvmMainClasses = fileTree("$buildDir/classes/kotlin/jvm/main") {
        exclude(exclusions)
    }

    classDirectories.setFrom(jvmMainClasses)
    sourceDirectories.setFrom(
        files(
            "src/commonMain/kotlin",
            "src/jvmMain/kotlin"
        )
    )
    executionData.setFrom(file("$buildDir/jacoco/jvmTest.exec"))
}
