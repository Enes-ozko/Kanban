package fr.uha.ensisa.gl.GL2526.Goat.projest;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

public class StoryColumnTest {

    @Test
    void testDisplayNames() {
        // Ces valeurs étaient déjà correctes par rapport à StoryColumn.java
        assertEquals("BACKLOG", StoryColumn.BACKLOG.getDisplayName());
        assertEquals("Done", StoryColumn.DONE.getDisplayName());
    }

    @Test
    void testIds() {
        assertEquals(0, StoryColumn.BACKLOG.getId());
        assertEquals(1, StoryColumn.DONE.getId());
    }

    @Test
    void testFromId() {
        assertSame(StoryColumn.BACKLOG, StoryColumn.fromId(0));
        assertSame(StoryColumn.DONE, StoryColumn.fromId(1));
    }
    @Test
    void testFromIdNegative() {
        // Couvre la branche "id < 0" dans la méthode fromId
        long invalidId = -1;
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            StoryColumn.fromId(invalidId);
        });
        assertEquals("Invalid column id: " + invalidId, ex.getMessage());
    }

    @Test
    void testValueOf() {
        // Couvre la méthode valueOf() générée par l'enum
        assertEquals(StoryColumn.BACKLOG, StoryColumn.valueOf("BACKLOG"));
        assertEquals(StoryColumn.DONE, StoryColumn.valueOf("DONE"));
    }

    @Test
    void testFromIdInvalid() {
        long invalidId = 99;

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            StoryColumn.fromId(invalidId);
        });

        assertEquals("Invalid column id: " + invalidId, ex.getMessage());
    }

    @Test
    void testEnumValuesCount() {
        assertEquals(2, StoryColumn.values().length);
    }
}