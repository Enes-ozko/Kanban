package fr.uha.ensisa.gl.GL2526.Goat.projest;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StoryTest {

    private static final long BACKLOG_ID = 0L;
    private static final long TODO_ID = 1L;

    @Test
    void testFullConstructor() {
        Story story = new Story(1L, "My Story", TODO_ID);

        assertEquals(1L, story.getBoardId());
        assertEquals("My Story", story.getName());
        assertEquals(TODO_ID, story.getColumnId());
    }

    @Test
    void testConstructorWithoutColumn() {
        Story story = new Story(1L, "My Story");

        assertEquals(BACKLOG_ID, story.getColumnId());
    }

    @Test
    void testDefaultConstructorAndSetters() {
        Story story = new Story();
        story.setId(50L);
        story.setBoardId(5L);
        story.setName("Name");
        story.setColumnId(TODO_ID);

        assertEquals(50L, story.getId());
        assertEquals(5L, story.getBoardId());
        assertEquals("Name", story.getTitle());
    }

    @Test
    void testNullColumnDefaultsToBacklogInConstructor() {
        Story story = new Story(1L, "Name");

        assertEquals(BACKLOG_ID, story.getColumnId());
    }

    @Test
    void testSetColumnNullDefaultsToBacklog() {
        Story story = new Story();

        assertEquals(BACKLOG_ID, story.getColumnId());
    }
}