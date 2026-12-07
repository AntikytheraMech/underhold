plugins { java }

group = "io.github.antikytheramech"
version = file("VERSION").readText().trim()

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.1-R0.1-SNAPSHOT")
}

java { toolchain.languageVersion.set(JavaLanguageVersion.of(21)) }

// Core logic tests without a test framework (no extra dependencies); run by `gradle build`
val coreTest by tasks.registering(JavaExec::class) {
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("io.github.antikytheramech.underhold.core.CoreTest")
    args(file("src/main/resources/config.yml").absolutePath)
}
tasks.named("check") { dependsOn(coreTest) }
