package fr.uha.ensisa.gl.GL2526.Goat.projest;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class IssueTest {

    @Test
    public void createIssueWithTitle() {
        String expectedTitle = "Test issue";
        Issue issue = new Issue(expectedTitle);
        
        assertEquals(expectedTitle, issue.getTitle());
        assertTrue(issue.getId() > 0, "Issue should have a positive ID");
    }

    @Test
    public void createIssueWithDefaultConstructor() {
        Issue issue = new Issue();
        
        assertTrue(issue.getId() > 0, "Issue should have a positive ID");
        assertNull(issue.getTitle(), "Default issue should have null title");
    }

    @Test
    public void setAndGetIssueProperties() {
        Issue issue = new Issue();
        long id = 123;
        String title = "Updated title";
        
        issue.setId(id);
        issue.setTitle(title);
        
        assertEquals(id, issue.getId());
        assertEquals(title, issue.getTitle());
    }
}