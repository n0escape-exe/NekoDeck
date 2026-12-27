import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.compiler)
    id("org.jetbrains.compose") version "1.13.0"
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":core"))
    implementation(project(":lyrics:lrclib"))
    implementation(project(":lyrics:kugou"))
    implementation(project(":lyrics:simpmusic"))
    implementation(project(":lyrics:betterlyrics"))

    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
}

compose.desktop {
    application {
        mainClass = "com.noescape.nekodeck.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.AppImage, TargetFormat.Rpm)
            packageName = "NekoDeck"
            packageVersion = "15.2.0"
            description = "NekoDeck Music Player for Linux"
            vendor = "n0escape-exe"

            linux {
                iconFile.set(rootProject.file("assets/ic_launcher-playstore.png"))
                menuGroup = "AudioVideo;Audio;Player;"
                appCategory = "AudioVideo"
            }
        }
    }
}
