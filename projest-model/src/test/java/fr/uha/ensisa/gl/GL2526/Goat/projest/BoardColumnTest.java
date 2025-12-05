package fr.uha.ensisa.gl.GL2526.Goat.projest;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class BoardColumnTest {

    @Test
    @DisplayName("Le constructeur par défaut doit créer une instance non nulle")
    void default_constructor_should_create_instance() {

        BoardColumn column = new BoardColumn();

        assertNotNull(column, "L'objet BoardColumn ne devrait pas être null.");
        assertEquals(0L, column.getId(), "L'ID doit être initialisé à 0 par défaut.");
    }

    @Test
    @DisplayName("Le constructeur avec arguments doit initialiser les champs correctement")
    void argument_constructor_should_initialize_fields() {
        long expectedBoardId = 5L;
        String expectedName = "To Review";
        int expectedPosition = 3;
        int expectedMaxStories = 0; // NOUVEAU : Valeur attendue pour maxStories
        BoardColumn column = new BoardColumn(expectedBoardId, expectedName, expectedPosition, expectedMaxStories);

        assertEquals(expectedBoardId, column.getBoardId(), "Le Board ID est incorrect.");
        assertEquals(expectedName, column.getName(), "Le nom est incorrect.");
        assertEquals(expectedPosition, column.getPosition(), "La position est incorrecte.");
        assertEquals(expectedMaxStories, column.getMaxStories(), "Le maxStories est incorrect."); // NOUVEAU
        assertEquals(0L, column.getId(), "L'ID ne doit pas être initialisé par le constructeur avec arguments.");
    }

    @Test
    @DisplayName("Vérification des Getters et Setters pour la mise à jour des données")
    void getters_and_setters_should_work_correctly() {
        BoardColumn column = new BoardColumn();
        long newId = 10L;
        long newBoardId = 20L;
        String newName = "Deployed";
        int newPosition = 5;
        int newMaxStories = 10;

        column.setId(newId);
        column.setBoardId(newBoardId);
        column.setName(newName);
        column.setPosition(newPosition);
        column.setMaxStories(newMaxStories);

        assertEquals(newId, column.getId(), "SetId et getId ne fonctionnent pas.");
        assertEquals(newBoardId, column.getBoardId(), "SetBoardId et getBoardId ne fonctionnent pas.");
        assertEquals(newName, column.getName(), "SetName et getName ne fonctionnent pas.");
        assertEquals(newPosition, column.getPosition(), "SetPosition et getPosition ne fonctionnent pas.");
        assertEquals(newMaxStories, column.getMaxStories(), "SetMaxStories et getMaxStories ne fonctionnent pas."); // NOUVEAU
    }
}