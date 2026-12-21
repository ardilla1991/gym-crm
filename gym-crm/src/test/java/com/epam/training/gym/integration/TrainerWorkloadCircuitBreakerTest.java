package com.epam.training.gym.integration;

import com.epam.training.gym.model.ActionType;
import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.LocalDate;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The real Feign client and circuit breaker against a stub that answers slower than the read timeout.
 * The stub stands for trainer-workload: its address is given to the client instead of Eureka.
 */
@SpringBootTest
@ActiveProfiles("test")
class TrainerWorkloadCircuitBreakerTest {

    private static final int READ_TIMEOUT_MS = 300;
    private static final int STUB_DELAY_MS = 1500;
    private static final AtomicInteger stubCalls = new AtomicInteger();
    private static HttpServer stub;

    @Autowired
    private TrainerWorkloadClient client;

    @Autowired
    private CircuitBreakerRegistry breakers;

    @BeforeAll
    static void startStub() throws IOException {
        stub = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        stub.setExecutor(Executors.newCachedThreadPool());
        stub.createContext("/", exchange -> {
            stubCalls.incrementAndGet();
            try {
                Thread.sleep(STUB_DELAY_MS);
                exchange.sendResponseHeaders(200, -1);
            } catch (InterruptedException | IOException e) {
                // The client has already given up: nobody waits for the answer
            } finally {
                exchange.close();
            }
        });
        stub.start();
    }

    @AfterAll
    static void stopStub() {
        stub.stop(0);
    }

    @DynamicPropertySource
    static void clientProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.discovery.client.simple.instances.trainer-workload[0].uri",
                () -> "http://localhost:" + stub.getAddress().getPort());
        registry.add("spring.cloud.openfeign.client.config.default.read-timeout", () -> READ_TIMEOUT_MS);
        // Its own database: this context must not recreate the tables of the other tests
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:circuit_breaker_test;DB_CLOSE_DELAY=-1");
    }

    @BeforeEach
    void reset() {
        stubCalls.set(0);
        breakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
    }

    @Test
    void slowMicroservice_isCutByTheTimeoutAndFallbackReplacesTheAnswer() {
        long start = System.nanoTime();

        assertDoesNotThrow(() -> client.updateWorkload(request()));

        long millis = (System.nanoTime() - start) / 1_000_000;
        assertTrue(millis < STUB_DELAY_MS, "the call waited for the stub: " + millis + " ms");
        assertEquals(1, stubCalls.get());
    }

    @Test
    void repeatedTimeouts_openTheCircuitBreakerAndStopTheCalls() {
        // Three failed calls are the minimum for the failure rate (application.yml)
        for (int i = 0; i < 3; i++) {
            assertDoesNotThrow(() -> client.updateWorkload(request()));
        }
        assertEquals(3, stubCalls.get());
        assertTrue(breakers.getAllCircuitBreakers().stream()
                .anyMatch(breaker -> breaker.getState() == CircuitBreaker.State.OPEN));

        assertDoesNotThrow(() -> client.updateWorkload(request()));

        assertEquals(3, stubCalls.get(), "an open circuit breaker must not call the microservice");
    }

    private static WorkloadRequest request() {
        return new WorkloadRequest("Jessica.Wilson", "Jessica", "Wilson", true, LocalDate.of(2026, 12, 10), 45,
                ActionType.ADD);
    }
}
