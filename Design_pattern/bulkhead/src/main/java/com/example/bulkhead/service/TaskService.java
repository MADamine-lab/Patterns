package com.example.bulkhead.service;

import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;

@Service
public class TaskService {

    private int taskCounter = 0;

    /**
     * Semaphore-based Bulkhead (Synchronous)
     * - Maximum 3 concurrent calls allowed
     * - Waits up to 1 second if all slots are busy
     * - Perfect for rate limiting and protecting resources
     */
    @Bulkhead(name = "semaphoreBulkhead", type = Bulkhead.Type.SEMAPHORE, fallbackMethod = "semaphoreFallback")
    public String processTaskWithSemaphore(int taskId, int processingTime) {
        taskCounter++;
        int currentTask = taskCounter;
        
        System.out.println(String.format("[%s] Task #%d (ID: %d) - Started processing (Semaphore)", 
            LocalDateTime.now(), currentTask, taskId));
        
        try {
            // Simulate processing time
            Thread.sleep(processingTime);
            
            String result = String.format("Task #%d (ID: %d) completed successfully in %dms", 
                currentTask, taskId, processingTime);
            
            System.out.println(String.format("[%s] %s", LocalDateTime.now(), result));
            return result;
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Task interrupted: " + e.getMessage());
        }
    }

    /**
     * Thread Pool Bulkhead (Asynchronous)
     * - Uses dedicated thread pool (3 core, 5 max threads)
     * - Queue capacity of 10
     * - Returns CompletableFuture for async processing
     */
    @Bulkhead(name = "threadPoolBulkhead", type = Bulkhead.Type.THREADPOOL, fallbackMethod = "threadPoolFallback")
    public CompletableFuture<String> processTaskWithThreadPool(int taskId, int processingTime) {
        taskCounter++;
        int currentTask = taskCounter;
        
        System.out.println(String.format("[%s] Task #%d (ID: %d) - Started processing (ThreadPool) [Thread: %s]", 
            LocalDateTime.now(), currentTask, taskId, Thread.currentThread().getName()));
        
        try {
            // Simulate processing time
            Thread.sleep(processingTime);
            
            String result = String.format("Task #%d (ID: %d) completed successfully in %dms [Thread: %s]", 
                currentTask, taskId, processingTime, Thread.currentThread().getName());
            
            System.out.println(String.format("[%s] %s", LocalDateTime.now(), result));
            return CompletableFuture.completedFuture(result);
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return CompletableFuture.failedFuture(new RuntimeException("Task interrupted: " + e.getMessage()));
        }
    }

    /**
     * Payment service with its own bulkhead (only 2 concurrent calls)
     * Simulates a critical service that needs strict resource control
     */
    @Bulkhead(name = "paymentService", type = Bulkhead.Type.SEMAPHORE, fallbackMethod = "paymentFallback")
    public String processPayment(String paymentId, double amount) {
        taskCounter++;
        int currentTask = taskCounter;
        
        System.out.println(String.format("[%s] Payment #%d (ID: %s) - Processing $%.2f", 
            LocalDateTime.now(), currentTask, paymentId, amount));
        
        try {
            // Simulate payment processing (2 seconds)
            Thread.sleep(2000);
            
            String result = String.format("Payment #%d (ID: %s) for $%.2f processed successfully", 
                currentTask, paymentId, amount);
            
            System.out.println(String.format("[%s] %s", LocalDateTime.now(), result));
            return result;
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Payment processing interrupted: " + e.getMessage());
        }
    }

    /**
     * Fallback for semaphore bulkhead
     */
    private String semaphoreFallback(int taskId, int processingTime, Exception e) {
        System.out.println(String.format("[%s] FALLBACK: Task ID %d rejected (Semaphore full)", 
            LocalDateTime.now(), taskId));
        return String.format("Service busy! Task %d rejected. Reason: %s", taskId, e.getMessage());
    }

    /**
     * Fallback for thread pool bulkhead
     */
    private CompletableFuture<String> threadPoolFallback(int taskId, int processingTime, Exception e) {
        System.out.println(String.format("[%s] FALLBACK: Task ID %d rejected (ThreadPool full)", 
            LocalDateTime.now(), taskId));
        String message = String.format("Service busy! Task %d rejected. Reason: %s", taskId, e.getMessage());
        return CompletableFuture.completedFuture(message);
    }

    /**
     * Fallback for payment service
     */
    private String paymentFallback(String paymentId, double amount, Exception e) {
        System.out.println(String.format("[%s] FALLBACK: Payment %s rejected (Too many concurrent payments)", 
            LocalDateTime.now(), paymentId));
        return String.format("Payment service busy! Payment %s for $%.2f cannot be processed right now. Please try again.", 
            paymentId, amount);
    }

    /**
     * Reset task counter
     */
    public void resetCounter() {
        taskCounter = 0;
    }

    /**
     * Get current task count
     */
    public int getTaskCounter() {
        return taskCounter;
    }
}
