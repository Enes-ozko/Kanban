package fr.uha.ensisa.gl.GL2526.Goat.projest;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

public class StoryColumnTest {

    @Test
    void testDisplayNames() {
        // Ces valeurs étaient déjà correctes par rapport à StoryColumn.java
        assertEquals("To do", StoryColumn.BACKLOG.getDisplayName());
        assertEquals("In Progress", StoryColumn.IN_PROGRESS.getDisplayName());
        assertEquals("Done", StoryColumn.DONE.getDisplayName());
    }

    @Test
    void testIds() {
        assertEquals(0, StoryColumn.BACKLOG.getId());
        assertEquals(1, StoryColumn.IN_PROGRESS.getId());
        assertEquals(2, StoryColumn.DONE.getId());
    }

    @Test
    void testFromId() {
        assertSame(StoryColumn.BACKLOG, StoryColumn.fromId(0));
        assertSame(StoryColumn.IN_PROGRESS, StoryColumn.fromId(1));
        assertSame(StoryColumn.DONE, StoryColumn.fromId(2));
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
        assertEquals(3, StoryColumn.values().length);
    }
}