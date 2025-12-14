package fr.uha.ensisa.gl.GL2526.Goat.projest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;


public class SwimlaneTest {
    @Test
    void constructorAssignsSequentialIds() {
        Swimlane first = new Swimlane(1,"Swimlane 1",1);
        Swimlane second = new Swimlane(2,"Swimlane 2",2);

        assertNotEquals(first.getBoardId(), second.getBoardId());
        assertTrue(second.getBoardId() > first.getBoardId());
    }

    @Test
    void fullConstructorStoresFields() {
        Swimlane swimlane = new Swimlane(3,"Swimlane for constructor test",3);

        assertFalse("Sprint 1" == swimlane.getName());
        assertEquals("Swimlane for constructor test", swimlane.getName());
    }

    @Test
    void settersOverrideValues(){
        Swimlane swimlane = new Swimlane();
        swimlane.setId(42L);
        swimlane.setBoardId(5L);
        swimlane.setName("Hotfix Swimlane");
        swimlane.setPosition(4);

        assertEquals(42L, swimlane.getId());
        assertEquals(5L, swimlane.getBoardId());
        assertEquals("Hotfix Swimlane", swimlane.getName());
        assertEquals(4, swimlane.getPosition());
    }

    @Test
    void defaultConstructorInitializesFields() {
        Swimlane swimlane = new Swimlane();

        assertEquals(0L, swimlane.getId());
        assertEquals(0L, swimlane.getBoardId());
        assertNull(swimlane.getName());
        assertEquals(0, swimlane.getPosition());
    }

    @Test
    void constructorInitializesFieldsCorrectly() {
        Swimlane swimlane = new Swimlane(1, "Test Swimlane", 2);

        assertEquals(1, swimlane.getBoardId());
        assertEquals("Test Swimlane", swimlane.getName());
        assertEquals(2, swimlane.getPosition());
    }

    @Test
    void settersAndGettersWorkCorrectly() {
        Swimlane swimlane = new Swimlane();
        swimlane.setId(100L);
        swimlane.setBoardId(200L);
        swimlane.setName("New Swimlane");
        swimlane.setPosition(3);

        assertEquals(100L, swimlane.getId());
        assertEquals(200L, swimlane.getBoardId());
        assertEquals("New Swimlane", swimlane.getName());
        assertEquals(3, swimlane.getPosition());
    }
}
