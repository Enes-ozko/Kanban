package fr.uha.ensisa.GL2526.Goat.projet.repo.mem;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Issue;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem.IssueRepoMem;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class IssueRepoMemTest {

    @Test
    public void createRetrieveFirstIssue(){
        Issue i = new Issue("test");
        long id = i.getId();
        IssueRepoMem sut = new IssueRepoMem();
        sut.persist(i);
        Issue retrieved = sut.find(id);
        assertNotNull(retrieved);
        assertEquals(id, retrieved.getId());
        assertEquals(i.getTitle(), retrieved.getTitle());
    }
}
