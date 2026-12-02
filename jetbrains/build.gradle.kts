import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.4.21"
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = providers.gradleProperty("pluginGroup").get()
version = providers.gradleProperty("pluginVersion").get()

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        intellijIdeaCommunity(providers.gradleProperty("platformVersion").get())
    }
    testImplementation(kotlin("test"))
}

// 兼容 JetBrains 2024.2+（运行于 Java 21），同时允许高版本 JDK（如本机 JBR 25）直接编译
tasks.withType<JavaCompile> {
    options.release.set(21)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

intellijPlatform {
    pluginConfiguration {
        id = providers.gradleProperty("pluginGroup").get()
        name = providers.gradleProperty("pluginName").get()
        version = providers.gradleProperty("pluginVersion").get()
        description = "Copy selected code as relative path with line range or Markdown code block."
        vendor {
            name = "leorocku"
        }
        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild").get()
            // 不设上限，兼容后续 2025.x / 2026.x 等所有 JetBrains IDE 版本
            untilBuild = provider { null }
        }
    }
}

tasks.test {
    useJUnitPlatform()
}
