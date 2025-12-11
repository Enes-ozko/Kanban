package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.Collection;
import static org.junit.jupiter.api.Assertions.*;

class StoryRepoMemTest {

    private StoryRepoMem storyRepo;

    @BeforeEach
    void setUp() {
        storyRepo = new StoryRepoMem();
    }

    @Test
    void testPersistAndFind() {
        Story s = new Story("Test");
        storyRepo.persist(s);
        assertNotNull(storyRepo.find(s.getId()));
    }

    @Test
    void testRemove() {
        Story s = new Story("To Delete");
        storyRepo.persist(s);
        storyRepo.remove(s.getId());
        assertNull(storyRepo.find(s.getId()));
    }

    @Test
    void testFindAll() {
        storyRepo.persist(new Story("A"));
        storyRepo.persist(new Story("B"));
        assertEquals(2, storyRepo.findAll().size());
    }

    @Test
    void testCount() {
        assertEquals(0, storyRepo.count());
        storyRepo.persist(new Story("A"));
        assertEquals(1, storyRepo.count());
    }

    @Test
    void testFindByBoard() {
        Story s1 = new Story(1L, "Board 1 Story");
        Story s2 = new Story(2L, "Board 2 Story");

        storyRepo.persist(s1);
        storyRepo.persist(s2);

        Collection<Story> results = storyRepo.findByBoard(1L);

        assertEquals(1, results.size());
        assertEquals("Board 1 Story", results.iterator().next().getName());
    }

    @Test
    void testFindByBoardEmpty() {
        assertTrue(storyRepo.findByBoard(99L).isEmpty());
    }

    @Test
    void testCountByColumnId() {
        // Préparation des données
        Story s1 = new Story("S1");
        s1.setColumnId(10L); // On suppose qu'un setter existe

        Story s2 = new Story("S2");
        s2.setColumnId(10L);

        Story s3 = new Story("S3");
        s3.setColumnId(20L);

        // Persistance
        storyRepo.persist(s1);
        storyRepo.persist(s2);
        storyRepo.persist(s3);

        // Vérifications
        assertEquals(2, storyRepo.countByColumnId(10L), "Devrait trouver 2 stories pour la colonne 10");
        assertEquals(1, storyRepo.countByColumnId(20L), "Devrait trouver 1 story pour la colonne 20");
        assertEquals(0, storyRepo.countByColumnId(99L), "Devrait trouver 0 story pour une colonne inexistante");
    }
}