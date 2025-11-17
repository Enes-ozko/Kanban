package fr.uha.ensisa.gl.GL2526.Goat.projest;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

public class MilestoneTest {

    @Test
    public void createMilestoneWithName() {
        String expectedName = "Test milestone";
        Milestone milestone = new Milestone(expectedName);
        
        assertEquals(expectedName, milestone.getName());
        assertTrue(milestone.getId() > 0, "Milestone should have a positive ID");
    }

    @Test
    public void createMilestoneWithDefaultConstructor() {
        Milestone milestone = new Milestone();
        
        assertTrue(milestone.getId() > 0, "Milestone should have a positive ID");
        assertNull(milestone.getName(), "Default milestone should have null name");
    }

    @Test
    public void setAndGetMilestoneProperties() {
        Milestone milestone = new Milestone();
        long id = 123;
        String name = "Updated milestone";
        LocalDate startDate = LocalDate.of(2026, 1, 1);
        LocalDate endDate = LocalDate.of(2026, 12, 31);
        
        milestone.setId(id);
        milestone.setName(name);
        milestone.setStartDate(startDate);
        milestone.setEndDate(endDate);
        
        assertEquals(id, milestone.getId());
        assertEquals(name, milestone.getName());
        assertEquals(startDate, milestone.getStartDate());
        assertEquals(endDate, milestone.getEndDate());
    }

    @Test
    public void createMilestoneWithAllAttributes() {
        String name = "Complete milestone";
        LocalDate startDate = LocalDate.of(2026, 6, 1);
        LocalDate endDate = LocalDate.of(2026, 6, 30);
        
        Milestone milestone = new Milestone(name, startDate, endDate);
        
        assertEquals(name, milestone.getName());
        assertEquals(startDate, milestone.getStartDate());
        assertEquals(endDate, milestone.getEndDate());
        assertTrue(milestone.getId() > 0, "Milestone should have a positive ID");
    }
}

