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
        // Vérifie l'initialisation par défaut de la position dans ce constructeur
        assertEquals(0, story.getPosition());
    }

    @Test
    void testConstructorWithPosition() {
        // Test du constructeur le plus complet (4 arguments)
        Story story = new Story(1L, "Positioned Story", TODO_ID, 10);

        assertEquals(1L, story.getBoardId());
        assertEquals("Positioned Story", story.getName());
        assertEquals(TODO_ID, story.getColumnId());
        assertEquals(10, story.getPosition());
    }

    @Test
    void testConstructorWithoutColumn() {
        Story story = new Story(1L, "My Story");

        assertEquals(BACKLOG_ID, story.getColumnId());
    }

    @Test
    void testConstructorNameOnly() {
        // Test du constructeur simple nom
        Story story = new Story("Simple Name");
        assertEquals("Simple Name", story.getName());
        // Vérifie que l'ID est bien généré
        assertTrue(story.getId() > 0);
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
    void testDescriptionAccessors() {
        Story story = new Story();
        assertNull(story.getDescription());

        String desc = "Une description détaillée";
        story.setDescription(desc);

        assertEquals(desc, story.getDescription());
    }

    @Test
    void testPositionAccessors() {
        Story story = new Story();
        assertEquals(0, story.getPosition()); // Valeur par défaut int

        story.setPosition(99);
        assertEquals(99, story.getPosition());
    }

    @Test
    void testNullColumnDefaultsToBacklogInConstructor() {
        Story story = new Story(1L, "Name");

        assertEquals(BACKLOG_ID, story.getColumnId());
    }
    @Test
    void testSwimlaneAccessors() {
        // Couvre getSwimlaneId et setSwimlaneId qui n'étaient pas testés
        Story story = new Story();
        assertEquals(0L, story.getSwimlaneId()); // Vérifie la valeur par défaut (long)

        story.setSwimlaneId(42L);
        assertEquals(42L, story.getSwimlaneId());
    }

    @Test
    void testSetNameAndGetNameExplicitly() {
        // Couvre explicitement setName et getName (getTitle testait déjà la valeur, mais ceci assure le getter direct)
        Story story = new Story();
        story.setName("New Name");
        assertEquals("New Name", story.getName());
    }

    @Test
    void testSetColumnNullDefaultsToBacklog() {
        Story story = new Story();

        assertEquals(BACKLOG_ID, story.getColumnId());
    }
}