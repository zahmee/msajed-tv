plugins {
    id("com.android.application") version "9.4.1" apply false
    // AGP 9 compiles Kotlin natively; only the Compose compiler plugin is needed.
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.21" apply false
}
