// order-svc: accepts orders, reserves stock (inventory-svc), charges payment (payment-svc)
// and publishes order events to Kafka. Shared conventions come from the root build.gradle.kts.

dependencies {
    "implementation"("org.springframework.kafka:spring-kafka")
}
