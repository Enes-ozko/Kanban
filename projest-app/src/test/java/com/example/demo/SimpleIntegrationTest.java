package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Simple integration test to verify the Spring Boot application works
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class SimpleIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    public void testHomeEndpoint() {
        // Test the home endpoint
        String url = "http://localhost:" + port + "/";
        String response = restTemplate.getForObject(url, String.class);
        
        assertEquals("Spring is here!", response);
        assertNotNull(response);
        assertFalse(response.isEmpty());
    }

    @Test
    public void testApplicationStarts() {
        // Simple test to verify the application context loads
        assertNotNull(restTemplate);
        assertTrue(port > 0);
    }
}

