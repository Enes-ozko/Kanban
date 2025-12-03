package fr.uha.ensisa.gl.GL2526.Goat.projest;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class StoryTest {

    @Test
    public void createStory() {
        // CORRECTION : Déclaration de la valeur attendue pour la vérification
        String expectedTitle = "Test story";

        // Utilise le constructeur avec argument (maintenant existant)
        Story sut = new Story(expectedTitle);

        // Vérifie que le titre est correctement initialisé
        assertEquals(expectedTitle, sut.getTitle());
        assertTrue(sut.getId() > 0);
        // Par défaut, aucune colonne n'est encore associée
        assertEquals(0L, sut.getColumnId());
    }

    @Test
    public void settersAndGettersWork() {
        Story story = new Story();
        story.setId(7L);
        story.setName("Refactor auth");
        story.setBoardId(3L);
        story.setColumnId(42L);

        assertEquals(7L, story.getId());
        assertEquals("Refactor auth", story.getName());
        assertEquals("Refactor auth", story.getTitle());
        assertEquals(3L, story.getBoardId());
        assertEquals(42L, story.getColumnId());
    }

    @Test
    public void constructorAssignsBoardAndColumn() {
        Story story = new Story(5L, "Payment bug", 99L);

        assertEquals(5L, story.getBoardId());
        assertEquals("Payment bug", story.getName());
        assertEquals(99L, story.getColumnId());
    }
}


