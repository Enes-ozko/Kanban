package com.example.demo;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Simple unit test to verify basic functionality
 */
public class SimpleUnitTest {

    @Test
    public void testBasicMath() {
        // Simple test to verify JUnit is working
        int result = 2 + 2;
        assertEquals(4, result, "Basic addition should work");
    }

    @Test
    public void testStringOperations() {
        // Test string operations
        String greeting = "Hello";
        String world = "World";
        String combined = greeting + " " + world;
        
        assertEquals("Hello World", combined);
        assertTrue(combined.contains("Hello"));
        assertTrue(combined.contains("World"));
    }
}

