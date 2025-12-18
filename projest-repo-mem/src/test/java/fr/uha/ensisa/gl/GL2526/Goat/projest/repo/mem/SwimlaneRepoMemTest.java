package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Swimlane;
import java.util.Collection;
import java.util.List;

public class SwimlaneRepoMemTest {
    private SwimlaneRepoMem sut;
    private final long BOARD_ID = 1L;

    @BeforeEach
    void setUp() {
        sut = new SwimlaneRepoMem();
    }

    @Test
    @DisplayName("La persistance doit assigner un ID si l'ID est 0 (Création)")
    void persist_should_assign_id_when_id_is_zero() {
        // Constructeur : new Swimlane(boardId, name, position) -> ID est 0 par défaut
        Swimlane newSwimlane = new Swimlane(BOARD_ID, "Development", 1);

        sut.persist(newSwimlane);

        assertNotEquals(0, newSwimlane.getId(), "L'ID doit avoir été généré (différent de 0).");
        assertNotNull(sut.find(newSwimlane.getId()), "La swimlane doit être trouvable par son nouvel ID.");
    }

    @Test
    @DisplayName("La persistance doit utiliser l'ID fourni s'il n'est pas 0 (Mise à jour / Import)")
    void persist_should_use_provided_id_when_not_zero() {
        // On force un ID spécifique via le setter
        Swimlane existingSwimlane = new Swimlane(BOARD_ID, "Existing", 1);
        existingSwimlane.setId(100L); // C'est ici que l'ID est défini

        sut.persist(existingSwimlane);

        assertEquals(100L, existingSwimlane.getId(), "L'ID ne doit pas changer après persistence.");
        assertNotNull(sut.find(100L), "La swimlane doit être trouvée avec l'ID imposé.");
    }

    @Test
    @DisplayName("findByBoardId doit trier par position et filtrer par boardId")
    void findByBoardId_should_sort_and_filter() {
        long targetBoardId = 100L;
        long otherBoardId = 200L;

        // Swimlane sur le bon board, position 2 (doit être 2ème)
        Swimlane s1 = new Swimlane(targetBoardId, "Second", 2);
        s1.setId(10L);
        sut.persist(s1);

        // Swimlane sur le bon board, position 1 (doit être 1ère)
        Swimlane s2 = new Swimlane(targetBoardId, "First", 1);
        s2.setId(20L);
        sut.persist(s2);

        // Swimlane sur un autre board (ne doit pas apparaître)
        Swimlane s3 = new Swimlane(otherBoardId, "Other", 1);
        s3.setId(30L);
        sut.persist(s3);

        List<Swimlane> results = (List<Swimlane>) sut.findByBoardId(targetBoardId);

        assertEquals(2, results.size(), "Doit retourner seulement les 2 swimlanes du board cible");
        assertEquals(s2.getId(), results.get(0).getId(), "La swimlane avec position 1 doit être première");
        assertEquals(s1.getId(), results.get(1).getId(), "La swimlane avec position 2 doit être deuxième");
    }

    @Test
    @DisplayName("remove doit supprimer la swimlane")
    void remove_should_delete_column(){
        Swimlane swim = new Swimlane(BOARD_ID, "swimlane", 1);

        sut.persist(swim);
        long swimId = swim.getId();

        sut.remove(swimId);
        assertNull(sut.find(swimId),"Swimlane doit etre supprimé");
    }

    @Test
    @DisplayName("find doit retourner null si la colonne n'existe pas")
    void find_should_return_if_not_found(){
        assertNull(sut.find(999),"la recherche d'une swimlane qui n'existe pas doit retourner null");
    }

    @Test
    @DisplayName("persist doit mettre a jour les proprietes si la swimlane existe déjà")
    void persist_should_update_existing_swimlane(){
        Swimlane swim = new Swimlane(BOARD_ID, "initial name", 1);
        sut.persist(swim); // ID généré ici (ex: 1)
        long swimId = swim.getId();

        swim.setName("updated name");
        swim.setPosition(2);

        // Simule une update sur le même ID
        sut.persist(swim);

        assertEquals(1, sut.findByBoardId(BOARD_ID).size(), "Le nombre de swimlanes ne doit pas changer");
        Swimlane updated = sut.find(swimId);

        assertEquals("updated name", updated.getName(), "le nom doit etre maj");
        assertEquals(2, updated.getPosition(), "la position doit etre mise a jour ");
    }
}