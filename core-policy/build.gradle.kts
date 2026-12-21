// Motor de política: Kotlin puro (JVM), sem android.* (regra 1 do AGENTS.md, ADR-004).
// Roda os testes na JVM, sem emulador: `./gradlew :core-policy:test`.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

dependencies {
    // Mesma biblioteca de teste do :app (ADR-023). Só no classpath de teste.
    testImplementation(libs.junit)
}
