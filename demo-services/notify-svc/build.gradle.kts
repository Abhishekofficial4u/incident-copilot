// notify-svc: consumes order events from Kafka and sends customer notifications.
// Shared conventions come from the root build.gradle.kts.

dependencies {
    "implementation"("org.springframework.kafka:spring-kafka")
    "testImplementation"("org.testcontainers:redpanda")
    "testImplementation"("org.awaitility:awaitility")
}
