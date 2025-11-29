package fr.uha.ensisa.gl.GL2526.Goat.projest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskTest {

    @Test
    void constructorAssignsIdAndName() {
        Task task = new Task("Implement login");

        assertTrue(task.getId() > 0, "Task should generate a positive id");
        assertEquals("Implement login", task.getName());
        assertEquals("Implement login", task.getTitle());
    }

    @Test
    void settersOverrideFields() {
        Task task = new Task();
        task.setId(15L);
        task.setName("Fix payment bug");

        assertEquals(15L, task.getId());
        assertEquals("Fix payment bug", task.getName());
        assertEquals("Fix payment bug", task.getTitle());
    }
}


