package fr.uha.ensisa.gl.GL2526.Goat.projest;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StoryTest {

    @Test
    void testFullConstructor() {
        Story story = new Story(1L, "My Story", StoryColumn.BACKLOG);
        assertEquals(1L, story.getBoardId());
        assertEquals("My Story", story.getName());
        assertEquals(StoryColumn.BACKLOG, story.getColumn());
    }

    @Test
    void testConstructorWithoutColumn() {
        Story story = new Story(1L, "My Story");
        assertEquals(StoryColumn.BACKLOG, story.getColumn());
    }

    @Test
    void testDefaultConstructorAndSetters() {
        Story story = new Story();
        story.setId(50L);
        story.setBoardId(5L);
        story.setName("Name");
        story.setColumn(StoryColumn.BACKLOG);

        assertEquals(50L, story.getId());
        assertEquals(5L, story.getBoardId());
        assertEquals("Name", story.getTitle());
    }

    @Test
    void testNullColumnDefaultsToBacklogInConstructor() {
        Story story = new Story(1L, "Name", null);
        assertEquals(StoryColumn.BACKLOG, story.getColumn());
    }

    @Test
    void testSetColumnNullDefaultsToBacklog() {
        Story story = new Story();
        story.setColumn(null);
        assertEquals(StoryColumn.BACKLOG, story.getColumn());
    }
}