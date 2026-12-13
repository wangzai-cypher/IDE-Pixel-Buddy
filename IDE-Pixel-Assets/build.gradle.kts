plugins {
    kotlin("jvm")
}

dependencies {
    implementation(project(":IDE-Pixel-Common"))
    implementation(kotlin("stdlib"))
}

kotlin { jvmToolchain(17) }
