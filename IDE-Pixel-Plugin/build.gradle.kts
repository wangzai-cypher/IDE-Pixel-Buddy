plugins {
    kotlin("jvm")
    id("org.jetbrains.intellij.platform")
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(project(":IDE-Pixel-Common"))
    implementation(project(":IDE-Pixel-Assets"))
    intellijPlatform { intellijIdea("2026.3") }
}

intellijPlatform {
    pluginConfiguration {
        name = "IDE Pixel Buddy"
        version = project.version.toString()
        ideaVersion { sinceBuild = "263" }
    }
}
