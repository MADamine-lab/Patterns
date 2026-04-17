package com.example.bulkhead.controller;

import com.example.bulkhead.service.TaskService;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.bulkhead.ThreadPoolBulkhead;
import io.github.resilience4j.bulkhead.ThreadPoolBulkheadRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class BulkheadController {

    @Autowired
    private TaskService taskService;

    @Autowired
    private BulkheadRegistry bulkheadRegistry;

    @Autowired
    private ThreadPoolBulkheadRegistry threadPoolBulkheadRegistry;

    /**
     * Test semaphore bulkhead with custom processing time
     * Default: 3 concurrent calls max
     * Try sending multiple requests simultaneously to see bulkhead in action
     */
    @GetMapping("/semaphore/test")
    public Map<String, Object> testSemaphoreBulkhead(
            @RequestParam(defaultValue = "1000") int processingTime) {
        
        int taskId = new Random().nextInt(10000);
        String result = taskService.processTaskWithSemaphore(taskId, processingTime);
        
        return createResponse(result, "semaphoreBulkhead", "SEMAPHORE");
    }

    /**
     * Test thread pool bulkhead with custom processing time
     * Uses dedicated thread pool with queue
     * Returns immediately with task submitted message
     */
    @GetMapping("/threadpool/test")
    public Map<String, Object> testThreadPoolBulkhead(
            @RequestParam(defaultValue = "2000") int processingTime) {
        
        int taskId = new Random().nextInt(10000);
        CompletableFuture<String> futureResult = taskService.processTaskWithThreadPool(taskId, processingTime);
        
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Task submitted to thread pool");
        response.put("taskId", taskId);
        response.put("status", "PROCESSING");
        response.put("bulkheadType", "THREADPOOL");
        response.put("stats", getThreadPoolStats());
        
        // You can get the result when it's done (this is just for demonstration)
        futureResult.thenAccept(result -> {
            System.out.println("Async result: " + result);
        });
        
        return response;
    }

    /**
     * Submit multiple tasks simultaneously to test bulkhead behavior
     * Great for load testing
     */
    @PostMapping("/semaphore/load-test")
    public Map<String, Object> loadTestSemaphore(
            @RequestParam(defaultValue = "5") int numberOfTasks,
            @RequestParam(defaultValue = "2000") int processingTime) {
        
        List<CompletableFuture<String>> futures = new ArrayList<>();
        
        for (int i = 0; i < numberOfTasks; i++) {
            final int taskId = i + 1;
            CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> {
                try {
                    return taskService.processTaskWithSemaphore(taskId, processingTime);
                } catch (Exception e) {
                    return "Task " + taskId + " failed: " + e.getMessage();
                }
            });
            futures.add(future);
        }
        
        // Wait for all to complete
        List<String> results = futures.stream()
                .map(CompletableFuture::join)
                .collect(Collectors.toList());
        
        Map<String, Object> response = new HashMap<>();
        response.put("totalTasks", numberOfTasks);
        response.put("results", results);
        response.put("bulkheadType", "SEMAPHORE");
        response.put("stats", getSemaphoreStats("semaphoreBulkhead"));
        
        return response;
    }

    /**
     * Submit multiple tasks to thread pool simultaneously
     */
    @PostMapping("/threadpool/load-test")
    public Map<String, Object> loadTestThreadPool(
            @RequestParam(defaultValue = "10") int numberOfTasks,
            @RequestParam(defaultValue = "3000") int processingTime) {
        
        List<Integer> taskIds = new ArrayList<>();
        
        for (int i = 0; i < numberOfTasks; i++) {
            int taskId = i + 1;
            taskIds.add(taskId);
            taskService.processTaskWithThreadPool(taskId, processingTime);
        }
        
        Map<String, Object> response = new HashMap<>();
        response.put("message", numberOfTasks + " tasks submitted to thread pool");
        response.put("taskIds", taskIds);
        response.put("bulkheadType", "THREADPOOL");
        response.put("stats", getThreadPoolStats());
        
        return response;
    }

    /**
     * Test payment service with limited concurrency (2 max)
     */
    @PostMapping("/payment")
    public Map<String, Object> processPayment(
            @RequestParam String paymentId,
            @RequestParam double amount) {
        
        String result = taskService.processPayment(paymentId, amount);
        
        return createResponse(result, "paymentService", "SEMAPHORE");
    }

    /**
     * Get status of all bulkheads
     */
    @GetMapping("/status")
    public Map<String, Object> getBulkheadStatus() {
        Map<String, Object> status = new HashMap<>();
        
        status.put("semaphoreBulkhead", getSemaphoreStats("semaphoreBulkhead"));
        status.put("paymentService", getSemaphoreStats("paymentService"));
        status.put("threadPoolBulkhead", getThreadPoolStats());
        status.put("totalTasksProcessed", taskService.getTaskCounter());
        
        return status;
    }

    /**
     * Reset all bulkheads and counters
     */
    @PostMapping("/reset")
    public Map<String, String> resetBulkheads() {
        taskService.resetCounter();
        
        // Reset semaphore bulkheads
        bulkheadRegistry.bulkhead("semaphoreBulkhead");
        bulkheadRegistry.bulkhead("paymentService");
        
        Map<String, String> response = new HashMap<>();
        response.put("message", "All bulkheads reset and counters cleared");
        return response;
    }

    /**
     * Quick endpoint to test high load
     */
    @GetMapping("/stress-test")
    public Map<String, Object> stressTest() {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Stress test started - sending 20 concurrent requests");
        
        // Launch 20 concurrent semaphore tasks
        for (int i = 0; i < 20; i++) {
            final int taskId = i + 1;
            CompletableFuture.runAsync(() -> {
                try {
                    taskService.processTaskWithSemaphore(taskId, 3000);
                } catch (Exception e) {
                    System.out.println("Task " + taskId + " rejected");
                }
            });
        }
        
        response.put("tip", "Check /api/status to see how many were accepted vs rejected");
        response.put("maxConcurrent", 3);
        response.put("totalRequests", 20);
        
        return response;
    }

    // Helper methods

    private Map<String, Object> createResponse(String result, String bulkheadName, String type) {
        Map<String, Object> response = new HashMap<>();
        response.put("result", result);
        response.put("bulkheadType", type);
        response.put("taskNumber", taskService.getTaskCounter());
        
        if ("SEMAPHORE".equals(type)) {
            response.put("stats", getSemaphoreStats(bulkheadName));
        } else {
            response.put("stats", getThreadPoolStats());
        }
        
        return response;
    }

    private Map<String, Object> getSemaphoreStats(String name) {
        Bulkhead bulkhead = bulkheadRegistry.bulkhead(name);
        
        Map<String, Object> stats = new HashMap<>();
        stats.put("availableConcurrentCalls", bulkhead.getMetrics().getAvailableConcurrentCalls());
        stats.put("maxAllowedConcurrentCalls", bulkhead.getMetrics().getMaxAllowedConcurrentCalls());
        
        return stats;
    }

    private Map<String, Object> getThreadPoolStats() {
        ThreadPoolBulkhead bulkhead = threadPoolBulkheadRegistry.bulkhead("threadPoolBulkhead");
        
        Map<String, Object> stats = new HashMap<>();
        stats.put("coreThreadPoolSize", bulkhead.getMetrics().getCoreThreadPoolSize());
        stats.put("threadPoolSize", bulkhead.getMetrics().getThreadPoolSize());
        stats.put("maxThreadPoolSize", bulkhead.getMetrics().getMaximumThreadPoolSize());
        stats.put("queueCapacity", bulkhead.getMetrics().getQueueCapacity());
        stats.put("queueDepth", bulkhead.getMetrics().getQueueDepth());
        stats.put("remainingQueueCapacity", bulkhead.getMetrics().getRemainingQueueCapacity());
        
        return stats;
    }
}
