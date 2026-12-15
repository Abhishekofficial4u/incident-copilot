// Root build: shared conventions for every Spring Boot service in the monorepo.
// See docs/architecture/adr/ADR-005-monorepo-and-gradle.md for why one build.

plugins {
    id("org.springframework.boot") version "3.5.7" apply false
    id("io.spring.dependency-management") version "1.1.7" apply false
}

val springServices = listOf(
    ":demo-services:inventory-svc",
    ":demo-services:order-svc",
    ":demo-services:payment-svc",
    ":demo-services:notify-svc",
)

configure(springServices.map { project(it) }) {
    apply(plugin = "java")
    apply(plugin = "org.springframework.boot")
    apply(plugin = "io.spring.dependency-management")

    group = "dev.incidentcopilot"
    version = "0.1.0-SNAPSHOT"

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(21))
    }

    repositories { mavenCentral() }

    // Testcontainers 1.21.3 (Spring Boot 3.5.7's default) cannot talk to Docker Engine 29+,
    // which rejects its old API version. 1.21.4 fixes that. Remove when Spring Boot manages >= 1.21.4.
    extra["testcontainers.version"] = "1.21.4"

    dependencies {
        "implementation"("org.springframework.boot:spring-boot-starter-web")
        "implementation"("org.springframework.boot:spring-boot-starter-validation")
        "implementation"("org.springframework.boot:spring-boot-starter-data-jpa")
        "implementation"("org.springframework.boot:spring-boot-starter-actuator")
        "implementation"("org.flywaydb:flyway-core")
        "implementation"("org.flywaydb:flyway-database-postgresql")
        "implementation"("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.8.9")
        "runtimeOnly"("org.postgresql:postgresql")
        "runtimeOnly"("io.micrometer:micrometer-registry-prometheus")

        "testImplementation"("org.springframework.boot:spring-boot-starter-test")
        "testImplementation"("org.springframework.boot:spring-boot-testcontainers")
        "testImplementation"("org.testcontainers:junit-jupiter")
        "testImplementation"("org.testcontainers:postgresql")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<JavaCompile>().configureEach {
        options.compilerArgs.addAll(listOf("-parameters", "-Xlint:all", "-Xlint:-processing", "-Xlint:-serial"))
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        testLogging { events("failed"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
    }

    // Javadoc is part of `check`, so broken doc comments fail the build.
    tasks.withType<Javadoc>().configureEach {
        (options as StandardJavadocDocletOptions).addStringOption("Xdoclint:all,-missing", "-quiet")
    }
    tasks.named("check") { dependsOn("javadoc") }
}

// OpenTelemetry Java agent: instruments HTTP, JDBC and Kafka in every service without code
// changes and sends traces to the Collector. ./gradlew otelAgent copies it to build/otel/.
repositories { mavenCentral() }

val otelAgent: Configuration by configurations.creating

dependencies {
    otelAgent("io.opentelemetry.javaagent:opentelemetry-javaagent:2.34.0")
}

tasks.register<Copy>("otelAgent") {
    description = "Copies the OpenTelemetry Java agent to build/otel/opentelemetry-javaagent.jar."
    group = "observability"
    from(otelAgent)
    into(layout.buildDirectory.dir("otel"))
    rename { "opentelemetry-javaagent.jar" }
}

