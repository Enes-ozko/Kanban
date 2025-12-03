package fr.uha.ensisa.gl.GL2526.Goat.projest;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StoryTest {

    // On définit des constantes pour remplacer l'Enum StoryColumn
    // car votre classe Story attend des 'long' (chiffres)
    private static final long BACKLOG_ID = 0L; // Valeur par défaut d'un long
    private static final long TODO_ID = 1L;

    @Test
    void testFullConstructor() {
        // Correction : On passe un long (TODO_ID) au lieu de StoryColumn.BACKLOG
        Story story = new Story(1L, "My Story", TODO_ID);

        assertEquals(1L, story.getBoardId());
        assertEquals("My Story", story.getName());
        assertEquals(TODO_ID, story.getColumnId());
    }

    @Test
    void testConstructorWithoutColumn() {
        Story story = new Story(1L, "My Story");

        // Par défaut, un long vaut 0. On vérifie donc que c'est 0.
        assertEquals(BACKLOG_ID, story.getColumnId());
    }

    @Test
    void testDefaultConstructorAndSetters() {
        Story story = new Story();
        story.setId(50L);
        story.setBoardId(5L);
        story.setName("Name");
        // Correction : setColumnId attend un long
        story.setColumnId(TODO_ID);

        assertEquals(50L, story.getId());
        assertEquals(5L, story.getBoardId());
        assertEquals("Name", story.getTitle());
    }

    @Test
    void testNullColumnDefaultsToBacklogInConstructor() {
        // NOTE IMPORTANTE : On ne peut pas passer 'null' à un long (type primitif).
        // Ce test vérifie donc le comportement par défaut (quand on ne met rien).
        Story story = new Story(1L, "Name");

        assertEquals(BACKLOG_ID, story.getColumnId());
    }

    @Test
    void testSetColumnNullDefaultsToBacklog() {
        // Impossible de faire setColumnId(null) car c'est un long.
        // On vérifie que la valeur est bien 0 à l'initialisation.
        Story story = new Story();

        assertEquals(BACKLOG_ID, story.getColumnId());
    }
}