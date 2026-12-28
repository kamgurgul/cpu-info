import org.jetbrains.compose.desktop.application.dsl.AotMode
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    jvm()
    sourceSets {
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(projects.shared)
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.kgurgul.cpuinfo.MainKt"
        // Use full JDK with jmods (required by ProGuard and jpackage), independent of Gradle JDK.
        // Android Studio's bundled JBR doesn't ship jmods, which breaks release builds.
        // JDK 21+ is required by AotMode.AppCdsPrebuild. Resolved leniently so builds that don't
        // package the desktop app (e.g. F-Droid on JDK 17) still configure. Packaging without
        // JDK 21 fails in the checkRuntime task.
        runCatching {
            javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(21) }.get()
        }.onSuccess { javaHome = it.metadata.installationPath.asFile.absolutePath }

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Pkg, TargetFormat.Msi, TargetFormat.Deb)

            packageName = "CPU-Info"
            packageVersion = "1.12.0"

            modules("jdk.unsupported")
            modules("jdk.unsupported.desktop")

            val iconsRoot = project.file("desktop-icons")
            macOS {
                bundleID = "com.kgurgul.cpuinfo"
                iconFile.set(iconsRoot.resolve("icon-mac.icns"))
                minimumSystemVersion = "12.0"

                val isAppStoreRelease = project.property("macOsAppStoreRelease")
                    .toString()
                    .toBoolean()
                val withNotarization = project.property("macOsNotarization")
                    .toString()
                    .toBoolean()
                appStore = isAppStoreRelease
                if (isAppStoreRelease) {
                    jvmArgs("-Dcpuinfo.desktopUninstallEnabled=false")
                    // The default launch mechanism goes through the bundled jspawnhelper, which macOS
                    // kills in the sandbox because it's signed with the runtime entitlements. Without
                    // child processes OSHI can't call system_profiler and returns no applications.
                    jvmArgs("-Djdk.lang.Process.launchMechanism=FORK")
                    provisioningProfile.set(project.file("embedded.provisionprofile"))
                    runtimeProvisioningProfile.set(project.file("runtime.provisionprofile"))
                    entitlementsFile.set(project.file("entitlements.plist"))
                    runtimeEntitlementsFile.set(project.file("runtime-entitlements.plist"))
                }
                signing {
                    sign.set(isAppStoreRelease || withNotarization)
                    identity.set("Kamil Gurgul")
                }
            }
            windows {
                iconFile.set(iconsRoot.resolve("icon-windows.ico"))
                menuGroup = "CPU-Info"
                upgradeUuid = "d4a688eb-758f-44e8-81bb-8367880c5c95"
            }
            linux {
                iconFile.set(iconsRoot.resolve("icon-linux.png"))
            }
        }

        buildTypes.release {
            proguard {
                isEnabled = true
                optimize = true
                obfuscate = true
                configurationFiles.from("rules.pro")
            }
            // Faster startup with an AppCDS archive created by a training run during packaging
            aot {
                mode = AotMode.AppCdsPrebuild
            }
        }
    }
}
