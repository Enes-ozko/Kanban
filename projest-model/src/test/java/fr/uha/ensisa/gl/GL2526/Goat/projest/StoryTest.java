package fr.uha.ensisa.gl.GL2526.Goat.projest;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StoryTest {

    @Test
    void testFullConstructor() {
        // Couvre le constructeur complet
        Story story = new Story(1L, "My Story", StoryColumn.BACKLOG);
        assertEquals(1L, story.getBoardId());
        assertEquals("My Story", story.getName());
        assertEquals(StoryColumn.BACKLOG, story.getColumn());
    }

    @Test
    void testConstructorWithoutColumn() {
        // Couvre le constructeur intermédiaire
        Story story = new Story(1L, "My Story");
        assertEquals(StoryColumn.BACKLOG, story.getColumn());
    }

    @Test
    void testDefaultConstructorAndSetters() {
        // Couvre le constructeur vide et les setters
        Story story = new Story();
        story.setId(50L);
        story.setBoardId(5L);
        story.setName("Name");
        story.setColumn(StoryColumn.BACKLOG);

        assertEquals(50L, story.getId());
        assertEquals(5L, story.getBoardId());
        assertEquals("Name", story.getTitle()); // Teste l'alias getTitle()
    }

    @Test
    void testNullColumnDefaultsToBacklogInConstructor() {
        // Couvre la branche "column == null" du constructeur
        Story story = new Story(1L, "Name", null);
        assertEquals(StoryColumn.BACKLOG, story.getColumn());
    }

    @Test
    void testSetColumnNullDefaultsToBacklog() {
        // Couvre la branche "column == null" du setter
        Story story = new Story();
        story.setColumn(null);
        assertEquals(StoryColumn.BACKLOG, story.getColumn());
    }
}