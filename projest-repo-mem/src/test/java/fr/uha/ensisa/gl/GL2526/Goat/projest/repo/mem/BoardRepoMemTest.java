package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BoardRepoMemTest {

    private BoardRepo repo;

    @BeforeEach
    void setUp() {
        repo = new BoardRepoMem();
    }

    @Test
    void persistStoresBoard() {
        Board b = new Board("Sprint 1");
        repo.persist(b);

        assertEquals(1, repo.count());
        assertNotNull(repo.find(b.getId()));
    }

    @Test
    void findReturnsNullIfIdDoesNotExist() {
        assertNull(repo.find(123456L));
    }

    @Test
    void removeDeletesBoard() {
        Board b = new Board("Planning");
        repo.persist(b);

        repo.remove(b.getId());

        assertEquals(0, repo.count());
        assertNull(repo.find(b.getId()));
    }

    @Test
    void findAllReturnsAllBoards() {
        Board b1 = new Board("Board A");
        Board b2 = new Board("Board B");
        repo.persist(b1);
        repo.persist(b2);

        var all = repo.findAll();
        assertEquals(2, all.size());
        assertTrue(all.contains(b1));
        assertTrue(all.contains(b2));
    }

    @Test
    void persistOverridesWhenSameId() {
        Board b1 = new Board("Old Name");
        repo.persist(b1);

        Board b2 = new Board("New Name");
        b2.setId(b1.getId());
        repo.persist(b2);

        Board found = repo.find(b1.getId());
        assertEquals("New Name", found.getName());
        assertEquals(1, repo.count());
    }

    @Test
    void countIsCorrectAfterMultipleOperations() {
        Board b1 = new Board("A");
        Board b2 = new Board("B");
        Board b3 = new Board("C");

        repo.persist(b1);
        repo.persist(b2);
        repo.persist(b3);

        assertEquals(3, repo.count());

        repo.remove(b2.getId());
        assertEquals(2, repo.count());

        repo.persist(b2);
        assertEquals(3, repo.count());
    }
}
