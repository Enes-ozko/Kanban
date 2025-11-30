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
        // Couvre persist et find
        Story s = new Story("Test");
        storyRepo.persist(s);
        assertNotNull(storyRepo.find(s.getId()));
    }

    @Test
    void testRemove() {
        // Couvre remove
        Story s = new Story("To Delete");
        storyRepo.persist(s);
        storyRepo.remove(s.getId());
        assertNull(storyRepo.find(s.getId()));
    }

    @Test
    void testFindAll() {
        // Couvre findAll
        storyRepo.persist(new Story("A"));
        storyRepo.persist(new Story("B"));
        assertEquals(2, storyRepo.findAll().size());
    }

    @Test
    void testCount() {
        // Couvre count
        assertEquals(0, storyRepo.count());
        storyRepo.persist(new Story("A"));
        assertEquals(1, storyRepo.count());
    }

    @Test
    void testFindByBoard() {
        // Couvre le stream et le filter
        Story s1 = new Story(1L, "Board 1 Story");
        Story s2 = new Story(2L, "Board 2 Story"); // Ne doit pas être trouvé

        storyRepo.persist(s1);
        storyRepo.persist(s2);

        Collection<Story> results = storyRepo.findByBoard(1L);

        assertEquals(1, results.size());
        assertEquals("Board 1 Story", results.iterator().next().getName());
    }

    @Test
    void testFindByBoardEmpty() {
        // Vérifie le cas où le stream retourne une liste vide
        assertTrue(storyRepo.findByBoard(99L).isEmpty());
    }
}