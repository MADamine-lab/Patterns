package com.example.circuitbreaker.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;

import java.util.Random;

@Service
public class ExternalApiService {

    private static final String EXTERNAL_SERVICE = "externalService";
    private final Random random = new Random();
    private int attemptCount = 0;

    /**
     * Simulates an external API call that may fail randomly
     * Circuit breaker will activate after multiple failures
     */
    @CircuitBreaker(name = EXTERNAL_SERVICE, fallbackMethod = "fallbackResponse")
    public String callExternalApi() {
        attemptCount++;
        System.out.println("Attempt #" + attemptCount + " - Calling external API...");
        
        // Simulate random failures (70% failure rate for demonstration)
        if (random.nextInt(100) < 70) {
            throw new RuntimeException("External API call failed!");
        }
        
        return "Success: Data from external API (Attempt #" + attemptCount + ")";
    }

    /**
     * Simulates an external API call that always fails
     * Useful for testing circuit breaker behavior
     */
    @CircuitBreaker(name = EXTERNAL_SERVICE, fallbackMethod = "fallbackResponse")
    public String callUnreliableApi() {
        attemptCount++;
        System.out.println("Attempt #" + attemptCount + " - Calling unreliable API...");
        throw new RuntimeException("Unreliable API always fails!");
    }

    /**
     * Simulates an external API call that always succeeds
     * Useful for testing recovery
     */
    @CircuitBreaker(name = EXTERNAL_SERVICE, fallbackMethod = "fallbackResponse")
    public String callReliableApi() {
        attemptCount++;
        System.out.println("Attempt #" + attemptCount + " - Calling reliable API...");
        return "Success: Data from reliable API (Attempt #" + attemptCount + ")";
    }

    /**
     * Fallback method called when circuit breaker is OPEN
     * or when the main method throws an exception
     */
    private String fallbackResponse(Exception e) {
        return "Fallback: Service is temporarily unavailable. Please try again later. (Reason: " + e.getMessage() + ")";
    }

    /**
     * Reset the attempt counter
     */
    public void resetCounter() {
        attemptCount = 0;
    }

    /**
     * Get current attempt count
     */
    public int getAttemptCount() {
        return attemptCount;
    }
}
