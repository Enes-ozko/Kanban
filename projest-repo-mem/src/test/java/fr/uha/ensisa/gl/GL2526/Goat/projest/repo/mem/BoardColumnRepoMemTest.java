package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import java.util.Collection;
import java.util.List;

public class BoardColumnRepoMemTest {

    private BoardColumnRepoMem sut;

    @BeforeEach
    void setUp() {
        sut = new BoardColumnRepoMem();
    }

    @Test
    @DisplayName("La persistance doit assigner un ID et permettre la recherche")
    void persist_should_assign_id_and_find_should_work() {
        BoardColumn newCol = new BoardColumn(1L, "Review", 1);
        sut.persist(newCol);

        assertNotEquals(0, newCol.getId(), "L'ID doit être auto-incrémenté.");
        assertNotNull(sut.find(newCol.getId()), "La colonne doit être trouvable par son ID.");
    }

    @Test
    @DisplayName("Persist doit mettre à jour les propriétés si la colonne existe")
    void persist_should_update_existing_column() {
        // ARRANGE
        BoardColumn col = new BoardColumn(1L, "Initial Name", 1);
        sut.persist(col);
        long colId = col.getId();

        // ACT
        col.setName("Updated Name");
        sut.persist(col); // Persiste à nouveau le même objet

        // ASSERT
        assertEquals(1, sut.findByBoardId(1L).size(), "La taille ne doit pas changer.");
        assertEquals("Updated Name", sut.find(colId).getName(), "Le nom doit être mis à jour.");
    }

    @Test
    @DisplayName("Remove doit supprimer la colonne du store")
    void remove_should_delete_column() {
        // ARRANGE
        BoardColumn col = new BoardColumn(1L, "Temp", 1);
        sut.persist(col);
        long colId = col.getId();

        // ACT
        sut.remove(colId);

        // ASSERT
        assertNull(sut.find(colId), "La colonne doit être nulle après la suppression.");
    }

    @Test
    @DisplayName("Find doit retourner null si la colonne n'existe pas")
    void find_should_return_null_if_not_found() {
        // ACT & ASSERT
        assertNull(sut.find(9999L), "La recherche d'un ID inexistant doit retourner null.");
    }

    @Test
    @DisplayName("FindByBoardId doit retourner les colonnes triées par position")
    void findByBoardId_should_return_sorted_list() {
        long boardAId = 10L;
        long boardBId = 20L; // Pour tester le filtrage

        // Colonnes du Board A (ajoutées dans un ordre non séquentiel)
        sut.persist(new BoardColumn(boardAId, "Done", 3)); // Position 3
        sut.persist(new BoardColumn(boardAId, "To Do", 1)); // Position 1
        sut.persist(new BoardColumn(boardAId, "In Progress", 2)); // Position 2

        // Colonne du Board B (ne doit pas être incluse)
        sut.persist(new BoardColumn(boardBId, "Ignored", 1));

        Collection<BoardColumn> cols = sut.findByBoardId(boardAId);
        List<BoardColumn> list = (List<BoardColumn>) cols;

        // Vefifications
        assertEquals(3, list.size(), "Seules les 3 colonnes du Board A doivent être retournées.");
        assertEquals("To Do", list.get(0).getName(), "La première doit être la position 1.");
        assertEquals("In Progress", list.get(1).getName(), "La deuxième doit être la position 2.");
        assertEquals("Done", list.get(2).getName(), "La dernière doit être la position 3.");
    }

    @Test
    @DisplayName("FindByBoardId doit retourner une liste vide si le Board n'a pas de colonnes")
    void findByBoardId_should_return_empty_if_no_columns_exist() {
        // ACT
        Collection<BoardColumn> cols = sut.findByBoardId(999L);

        // ASSERT
        assertTrue(cols.isEmpty(), "La collection doit être vide pour un Board ID non utilisé.");
    }
}