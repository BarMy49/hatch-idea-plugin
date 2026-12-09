import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.5.0"
    id("org.jetbrains.intellij.platform") version "2.20.1"
}
group = "dev.barmy"
version = "0.6.6"

repositories {
    mavenCentral()
    intellijPlatform { defaultRepositories() }
}
dependencies {
    implementation("org.tomlj:tomlj:1.1.1")
    intellijPlatform {
        bundledPlugin("PythonCore")
        val localIde = providers.gradleProperty("localIdePath").orNull
        if (localIde != null) local(localIde) else pycharm(providers.gradleProperty("platformVersion").getOrElse("2026.3.1"))
    }
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testRuntimeOnly("junit:junit:4.13.2")
}
java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    // Keep 2025.3 (Java 21 runtime) compatible while compiling against 2026.3.
    targetCompatibility = JavaVersion.VERSION_21
}
kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_21) } }
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions.jvmTarget.set(JvmTarget.JVM_21)
}
intellijPlatform {
    pluginVerification {
        // The Python SDK adapter deliberately uses internal wizard types; fail only on real breakage.
        failureLevel = listOf(
            org.jetbrains.intellij.platform.gradle.tasks.VerifyPluginTask.FailureLevel.COMPATIBILITY_PROBLEMS,
            org.jetbrains.intellij.platform.gradle.tasks.VerifyPluginTask.FailureLevel.INVALID_PLUGIN,
        )
        ides {
            current()
            providers.gradleProperty("verificationIdePath").orNull?.let { local(file(it)) }
        }
    }
    pluginConfiguration {
        id = "dev.barmy.hatch.tasks"
        name = "Hatch Tasks"
        version = project.version.toString()
        description = "Hatch environments, scripts, matrix tasks and Python package builds in PyCharm."
        ideaVersion { sinceBuild = "253"; untilBuild = "263.*" }
    }
}
tasks.test {
    useJUnitPlatform()
    systemProperty("java.awt.headless", "true")
    // These are unit/Swing action tests, not IntelliJ application fixtures.
    systemProperty("junit.jupiter.extensions.autodetection.enabled", "false")
}
