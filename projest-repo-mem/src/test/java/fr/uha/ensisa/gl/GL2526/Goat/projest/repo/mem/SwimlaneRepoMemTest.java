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


    @BeforeEach 
    void setUp() {
        sut = new SwimlaneRepoMem();
    }

    @Test 
    @DisplayName("La persistance doit assigner un ID et permettre la recherche")
    void persist_should_assign_id_and_find_should_work() {
        
        Swimlane newSwimlane = new Swimlane(1L, "Development", 1);
        sut.persist(newSwimlane);

        assertNotEquals(0, newSwimlane.getId(), "L'ID doit etre incrémenté.");
        assertNotNull(sut.find(newSwimlane.getId()), "La swimlane doit etre trouvable par son ID.");
    }

    @Test
    @DisplayName("remove doit supprimer la swimlane")
    void remove_should_delete_column(){
        Swimlane swim = new Swimlane(1,"swimlane", 1);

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
    @DisplayName("persist doit mettre a jour les proprietes si la swimlane exist")
    void persist_should_update_existing_swimlane(){
        Swimlane swim = new Swimlane(1, "initial name", 1);
        sut.persist(swim);
        long swimId = swim.getId();

        swim.setName("updated name");
        swim.setPosition(2);

        assertEquals(1, sut.findByBoardId(swimId).size(), "should not change");
        Swimlane updated = sut.find(swimId);

        assertEquals("updated name", updated.getName(), "le nom doit etre maj");
        assertEquals(2,updated.getPosition(), "la position doit etre mise a jour ");
    }


    


}
