buildscript {
    dependencies {
        // AGP trae Kotlin 2.2.10; se fija una version mas nueva, preparada para Java 25.
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
    }
}
plugins {
    id("com.android.application") version "9.4.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
