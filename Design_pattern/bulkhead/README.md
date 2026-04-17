## Implementation Details

This project uses **Resilience4j** to implement both types of bulkheads.

### Key Components:

1. **Dependencies** ([pom.xml](pom.xml)):
   - `resilience4j-spring-boot3` - Core bulkhead library
   - `spring-boot-starter-aop` - For annotation-based bulkhead
   - `spring-boot-starter-actuator` - For monitoring
   - `spring-boot-starter-web` - For REST endpoints

2. **Service Layer** ([TaskService.java](src/main/java/com/example/bulkhead/service/TaskService.java)):
   - Implements both semaphore and thread pool bulkheads
   - Uses `@Bulkhead` annotation with type specification
   - Provides fallback methods for rejected requests
   - Includes payment service example with strict limits

3. **Controller Layer** ([BulkheadController.java](src/main/java/com/example/bulkhead/controller/BulkheadController.java)):
   - Exposes REST endpoints for testing both bulkhead types
   - Provides load testing capabilities
   - Real-time monitoring and statistics
   - Stress testing endpoints

4. **Configuration** ([application.properties](src/main/resources/application.properties)):
   - Configures semaphore bulkhead limits
   - Defines thread pool sizes and queue capacity
   - Enables health monitoring

### Steps to Run:

1. **Navigate to the project**:

   ```bash
   cd bulkhead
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
   http://localhost:8081
   ```

---

## Testing the Bulkhead

### Scenario 1: Test Semaphore Bulkhead (Max 3 concurrent)

**Step 1: Send concurrent requests**

Open multiple terminal windows and run simultaneously:

```bash
# Terminal 1
curl "http://localhost:8081/api/semaphore/test?processingTime=5000"

# Terminal 2
curl "http://localhost:8081/api/semaphore/test?processingTime=5000"

# Terminal 3
curl "http://localhost:8081/api/semaphore/test?processingTime=5000"

# Terminal 4 (This should be REJECTED)
curl "http://localhost:8081/api/semaphore/test?processingTime=5000"
```

**Observe:**

- First 3 requests process successfully
- 4th request is rejected immediately (fallback response)
- Check console logs to see the rejection

**Step 2: Check status**

```bash
curl http://localhost:8081/api/status
```

You'll see:

```json
{
  "semaphoreBulkhead": {
    "availableConcurrentCalls": 0,
    "maxAllowedConcurrentCalls": 3
  }
}
```

### Scenario 2: Test Thread Pool Bulkhead

**Step 1: Submit multiple tasks**

```bash
curl "http://localhost:8081/api/threadpool/test?processingTime=3000"
```

Repeat this 15-20 times quickly (or use the load test endpoint below).

**Observe:**

- Tasks are queued up to capacity (10 in queue + 5 in threads)
- Additional tasks beyond capacity are rejected
- Returns immediately (async processing)

**Step 2: Monitor queue depth**

```bash
curl http://localhost:8081/api/status
```

You'll see:

```json
{
  "threadPoolBulkhead": {
    "threadPoolSize": 5,
    "queueDepth": 8,
    "remainingQueueCapacity": 2
  }
}
```

### Scenario 3: Load Test Semaphore

```bash
curl -X POST "http://localhost:8081/api/semaphore/load-test?numberOfTasks=10&processingTime=2000"
```

**What happens:**

- Sends 10 tasks simultaneously
- Only 3 process at a time (max concurrent calls)
- Others wait or get rejected
- Returns results of all tasks

### Scenario 4: Load Test Thread Pool

```bash
curl -X POST "http://localhost:8081/api/threadpool/load-test?numberOfTasks=20&processingTime=3000"
```

**What happens:**

- Submits 20 tasks to thread pool
- 5 tasks execute immediately (thread pool size)
- 10 tasks wait in queue
- 5 tasks are rejected (queue full)
- Check status to see queue metrics

### Scenario 5: Test Payment Service (Max 2 concurrent)

Open 3 terminals and run simultaneously:

```bash
# Terminal 1
curl -X POST "http://localhost:8081/api/payment?paymentId=PAY001&amount=100.50"

# Terminal 2
curl -X POST "http://localhost:8081/api/payment?paymentId=PAY002&amount=250.75"

# Terminal 3 (Should be REJECTED)
curl -X POST "http://localhost:8081/api/payment?paymentId=PAY003&amount=500.00"
```

**Observe:**

- First 2 payments process (takes 2 seconds each)
- 3rd payment is rejected with fallback message
- This protects the payment service from overload

### Scenario 6: Stress Test

```bash
curl http://localhost:8081/api/stress-test
```

**What happens:**

- Launches 20 concurrent requests
- Only 3 can execute at once (semaphore limit)
- Check console logs to see rejections
- Use `/api/status` to verify metrics

---

## Configuration Explained

### Semaphore Bulkhead Configuration

```properties
# Maximum number of concurrent calls allowed
resilience4j.bulkhead.instances.semaphoreBulkhead.max-concurrent-calls=3

# How long to wait if all slots are busy (before rejecting)
# Set to 0 for immediate rejection
resilience4j.bulkhead.instances.semaphoreBulkhead.max-wait-duration=1s
```

### Thread Pool Bulkhead Configuration

```properties
# Core threads always alive
resilience4j.thread-pool-bulkhead.instances.threadPoolBulkhead.core-thread-pool-size=3

# Maximum threads created under load
resilience4j.thread-pool-bulkhead.instances.threadPoolBulkhead.max-thread-pool-size=5

# Queue capacity (tasks waiting for threads)
resilience4j.thread-pool-bulkhead.instances.threadPoolBulkhead.queue-capacity=10

# How long to keep idle threads alive
resilience4j.thread-pool-bulkhead.instances.threadPoolBulkhead.keep-alive-duration=20ms
```
