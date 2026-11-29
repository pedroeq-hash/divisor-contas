// Versoes dos plugins em um lugar so (os modulos aplicam sem versao). Mesmas do tv-facil.
plugins {
    kotlin("jvm") version "2.4.21" apply false
    kotlin("plugin.serialization") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
    id("com.android.application") version "9.5.1" apply false
}
