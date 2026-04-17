### State Transitions:

1. **CLOSED** (Normal State):
   - All requests are allowed through
   - Circuit tracks success/failure rate
   - If failure rate exceeds threshold → Transition to OPEN

2. **OPEN** (Protection State):
   - All requests are immediately rejected
   - Fallback method is called instantly
   - After wait duration → Transition to HALF_OPEN

3. **HALF_OPEN** (Recovery Test State):
   - Limited number of test requests are allowed
   - If test requests succeed → Transition to CLOSED
   - If test requests fail → Back to OPEN

---

## Implementation Details

This project uses **Resilience4j**, a lightweight fault tolerance library designed for functional programming.

### Key Components:

1. **Dependencies** ([pom.xml](pom.xml)):
   - `resilience4j-spring-boot3` - Core circuit breaker library
   - `spring-boot-starter-aop` - For annotation-based circuit breaker
   - `spring-boot-starter-actuator` - For monitoring
   - `spring-boot-starter-web` - For REST endpoints

2. **Service Layer** ([ExternalApiService.java](src/main/java/com/example/circuitbreaker/service/ExternalApiService.java)):
   - Simulates external API calls
   - Uses `@CircuitBreaker` annotation
   - Implements fallback methods
   - Provides three test scenarios (random, always-fail, always-success)

3. **Controller Layer** ([CircuitBreakerController.java](src/main/java/com/example/circuitbreaker/controller/CircuitBreakerController.java)):
   - Exposes REST endpoints for testing
   - Provides circuit state monitoring
   - Allows manual circuit control

4. **Configuration** ([application.properties](src/main/resources/application.properties)):
   - Defines circuit breaker behavior
   - Sets thresholds and timeouts
   - Enables health monitoring

---

### Steps to Run:

1. **Clone/Navigate to the project**:

   ```bash
   cd circuitbreaker
   ```

2. **Build the project**:

   ```bash
   mvnw clean install
   ```

   (On Windows, use `mvnw.cmd clean install`)

3. **Run the application**:

   ```bash
   mvnw spring-boot:run
   ```

   (On Windows, use `mvnw.cmd spring-boot:run`)

4. **Application starts on**:
   ```
   http://localhost:8080
   ```

---

## Testing the Circuit Breaker

### Scenario 1: See Circuit Breaker Open After Failures

1. **Call the always-fail endpoint multiple times** (5-6 times):

   ```bash
   curl http://localhost:8080/api/test-failure
   ```

2. **Check the circuit state**:

   ```bash
   curl http://localhost:8080/api/status
   ```

   - You'll see the state transition from `CLOSED` → `OPEN`
   - Notice the `numberOfFailedCalls` increasing

3. **Continue calling** - now it returns immediately without calling the service (fallback)

### Scenario 2: Test Random Failures

1. **Call the random endpoint multiple times**:
   ```bash
   curl http://localhost:8080/api/test
   ```

   - Some calls succeed, some fail (70% failure rate)
   - After enough failures, circuit opens

### Scenario 3: Recovery Process

1. **Open the circuit** (call `/api/test-failure` 5-6 times)

2. **Wait for 10 seconds** (configured wait duration)

3. **Check status** - circuit should be `HALF_OPEN`:

   ```bash
   curl http://localhost:8080/api/status
   ```

4. **Call the always-success endpoint**:
   ```bash
   curl http://localhost:8080/api/test-success
   ```

   - After 3 successful calls (configured), circuit closes

### Scenario 4: Manual Control

1. **Manually open the circuit**:

   ```bash
   curl -X POST http://localhost:8080/api/open
   ```

2. **Reset the circuit to closed**:
   ```bash
   curl -X POST http://localhost:8080/api/reset
   ```

### Scenario 5: Monitor with Actuator

1. **View health status**:

   ```bash
   curl http://localhost:8080/actuator/health
   ```

2. **View circuit breaker details**:
   ```bash
   curl http://localhost:8080/actuator/circuitbreakers
   ```

---

## Configuration Explained

Here's what each configuration parameter means in [application.properties](src/main/resources/application.properties):

```properties
# How many recent calls to consider for failure rate calculation
sliding-window-size=10

# Minimum calls before circuit breaker can open
# (prevents opening on just 1-2 failures)
minimum-number-of-calls=5

# How many test calls allowed in HALF_OPEN state
permitted-number-of-calls-in-half-open-state=3

# How long to wait in OPEN state before transitioning to HALF_OPEN
wait-duration-in-open-state=10s

# Failure rate threshold (%) to open circuit
# If 50% or more calls fail, circuit opens
failure-rate-threshold=50

# Slow call rate threshold (%) to open circuit
slow-call-rate-threshold=50

# What's considered a slow call
slow-call-duration-threshold=2s

# Auto transition from OPEN to HALF_OPEN after wait duration
automatic-transition-from-open-to-half-open-enabled=true
```
