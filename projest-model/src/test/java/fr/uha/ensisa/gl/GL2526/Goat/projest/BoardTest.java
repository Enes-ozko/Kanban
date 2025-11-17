package fr.uha.ensisa.gl.GL2526.Goat.projest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BoardTest {

    @Test
    void constructorAssignsSequentialIds() {
        Board first = new Board("Planning");
        Board second = new Board("Delivery");

        assertNotEquals(first.getId(), second.getId());
        assertTrue(second.getId() > first.getId());
    }

    @Test
    void fullConstructorStoresFields() {
        Board board = new Board("Sprint 1", "Covers login stories");

        assertEquals("Sprint 1", board.getName());
        assertEquals("Covers login stories", board.getDescription());
    }

    @Test
    void settersOverrideValues() {
        Board board = new Board();
        board.setId(42L);
        board.setName("Hotfix");
        board.setDescription("Emergency tasks");

        assertEquals(42L, board.getId());
        assertEquals("Hotfix", board.getName());
        assertEquals("Emergency tasks", board.getDescription());
    }
}

