package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RepoFactoryMemTest {

    @Test
    void testRepositoriesAreInitialized() {
        RepoFactoryMem factory = new RepoFactoryMem();

        assertNotNull(factory.getStoryRepo(), "Le StoryRepo ne doit pas être null");
        assertNotNull(factory.getBoardRepo(), "Le BoardRepo ne doit pas être null");
        assertNotNull(factory.getSwimlaneRepo(), "Le SwimlaneRepo ne doit pas être null");
        assertNotNull(factory.getBoardColumnRepo(), "Le BoardColumnRepo ne doit pas être null");
        assertSame(factory.getStoryRepo(), factory.getStoryRepo());
        assertSame(factory.swimlaneRepo, factory.getSwimlaneRepo());
        assertSame(factory.boardRepo, factory.getBoardRepo());
    }
}