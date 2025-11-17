package fr.uha.ensisa.gl.GL2526.Goat.projest;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class IssueTest {

    @Test
    public void createIssue() {
        // CORRECTION : Déclaration de la valeur attendue pour la vérification
        String expectedTitle = "Test issue";

        // Utilise le constructeur avec argument (maintenant existant)
        Issue sut = new Issue(expectedTitle);

        // Vérifie que le titre est correctement initialisé
        assertEquals(expectedTitle, sut.getTitle());
    }

    @Test
    public void settersAndGettersWork() {
        Issue issue = new Issue();
        issue.setId(7L);
        issue.setName("Refactor auth");

        assertEquals(7L, issue.getId());
        assertEquals("Refactor auth", issue.getName());
        assertEquals("Refactor auth", issue.getTitle());
    }
}