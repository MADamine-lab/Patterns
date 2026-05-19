# Design Patterns (Spring Boot)

This workspace contains small Spring Boot examples that demonstrate resiliency and stability design patterns.

## Modules

- Design_pattern/bulkhead: Bulkhead pattern example
- Design_pattern/circuitbreaker: Circuit Breaker pattern example

## Prerequisites

- Java 17+ (or the version required by each module's pom.xml)
- Maven (or use the included Maven wrapper)

## Run a module

From the module directory:

```bash
# Bulkhead
cd Design_pattern/bulkhead
./mvnw spring-boot:run

# Circuit Breaker
cd ../circuitbreaker
./mvnw spring-boot:run
```

## Tests

From the module directory:

```bash
./mvnw test
```

## Notes

Each module has its own README with pattern-specific details.
