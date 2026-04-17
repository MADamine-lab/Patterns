package com.example.circuitbreaker.controller;

import com.example.circuitbreaker.service.ExternalApiService;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CircuitBreakerController {

    @Autowired
    private ExternalApiService externalApiService;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    /**
     * Endpoint to test circuit breaker with random success/failure
     * Keep calling this endpoint to see circuit breaker open after failures
     */
    @GetMapping("/test")
    public Map<String, Object> testCircuitBreaker() {
        String result = externalApiService.callExternalApi();
        return createResponse(result);
    }

    /**
     * Endpoint that always fails - useful to quickly trigger circuit breaker
     * Call this 5-6 times to open the circuit
     */
    @GetMapping("/test-failure")
    public Map<String, Object> testAlwaysFail() {
        String result = externalApiService.callUnreliableApi();
        return createResponse(result);
    }

    /**
     * Endpoint that always succeeds - useful to test recovery
     * Call this when circuit is half-open to close it
     */
    @GetMapping("/test-success")
    public Map<String, Object> testAlwaysSuccess() {
        String result = externalApiService.callReliableApi();
        return createResponse(result);
    }

    /**
     * Get the current state of the circuit breaker
     */
    @GetMapping("/status")
    public Map<String, Object> getCircuitBreakerStatus() {
        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker("externalService");
        
        Map<String, Object> status = new HashMap<>();
        status.put("state", circuitBreaker.getState().toString());
        status.put("metrics", Map.of(
            "failureRate", circuitBreaker.getMetrics().getFailureRate() + "%",
            "slowCallRate", circuitBreaker.getMetrics().getSlowCallRate() + "%",
            "numberOfSuccessfulCalls", circuitBreaker.getMetrics().getNumberOfSuccessfulCalls(),
            "numberOfFailedCalls", circuitBreaker.getMetrics().getNumberOfFailedCalls(),
            "numberOfSlowCalls", circuitBreaker.getMetrics().getNumberOfSlowCalls(),
            "numberOfNotPermittedCalls", circuitBreaker.getMetrics().getNumberOfNotPermittedCalls()
        ));
        status.put("attemptCount", externalApiService.getAttemptCount());
        
        return status;
    }

    /**
     * Reset the circuit breaker to closed state
     */
    @PostMapping("/reset")
    public Map<String, String> resetCircuitBreaker() {
        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker("externalService");
        circuitBreaker.reset();
        externalApiService.resetCounter();
        
        Map<String, String> response = new HashMap<>();
        response.put("message", "Circuit breaker has been reset to CLOSED state");
        response.put("state", circuitBreaker.getState().toString());
        return response;
    }

    /**
     * Manually transition circuit breaker to OPEN state
     */
    @PostMapping("/open")
    public Map<String, String> openCircuitBreaker() {
        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker("externalService");
        circuitBreaker.transitionToOpenState();
        
        Map<String, String> response = new HashMap<>();
        response.put("message", "Circuit breaker has been manually opened");
        response.put("state", circuitBreaker.getState().toString());
        return response;
    }

    private Map<String, Object> createResponse(String result) {
        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker("externalService");
        
        Map<String, Object> response = new HashMap<>();
        response.put("result", result);
        response.put("circuitBreakerState", circuitBreaker.getState().toString());
        response.put("attemptNumber", externalApiService.getAttemptCount());
        
        return response;
    }
}
