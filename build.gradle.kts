import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    kotlin("jvm") version "2.5.0"
    application
    alias(libs.plugins.vaadin)
}

defaultTasks("clean", "build")

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

tasks.withType<KotlinCompile> {
    compilerOptions.jvmTarget = JvmTarget.JVM_21
}

repositories {
    mavenCentral()
}

// A Heroku buildpack, v-herd.app's included, runs `./gradlew stage`: production keyed on that task's
// name keeps `./gradlew run` a development build, and `-Pvaadin.productionMode` still wins for any
// task. Above `dependencies`, which reads it to leave out vaadin-dev.
vaadin {
    productionMode = gradle.startParameter.taskNames.contains("stage")
}

dependencies {
    // Karibu-DSL dependency
    implementation(libs.karibu.dsl)
    implementation(libs.vaadin.boot)

    // Vaadin
    implementation(libs.vaadin.core)
    if (!vaadin.effective.productionMode.get()) {
        implementation(libs.vaadin.dev)
    }

    // adds support for cancelable coroutines
    implementation(libs.kotlinx.coroutines.core)

    implementation(libs.slf4j.simple)

    // simple REST support so that we can test the REST client
    implementation(libs.javalin) {
        exclude(group = "org.eclipse.jetty")
        exclude(group = "org.eclipse.jetty.websocket")
    }

    testImplementation(libs.junit)
    testImplementation(libs.karibu.testing)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
    useJUnitPlatform()
    testLogging {
        // to see the exceptions of failed tests in the CI console.
        exceptionFormat = TestExceptionFormat.FULL
        showCauses = true
    }
}

application {
    mainClass.set("org.test.MainKt")
}

// What a Heroku buildpack runs; the Procfile starts what it installs. The group is load-bearing:
// Heroku's Cloud Native Gradle buildpack finds the task through `./gradlew tasks`, which lists
// grouped tasks only.
tasks.register("stage") {
    group = "build"
    description = "Installs the app built for production, for a Heroku buildpack"
    dependsOn(tasks.installDist)
}
