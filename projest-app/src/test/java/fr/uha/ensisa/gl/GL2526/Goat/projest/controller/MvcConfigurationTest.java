package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import fr.uha.ensisa.gl.GL2526.Goat.projest.config.MvcConfiguration;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem.RepoFactoryMem;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MvcConfigurationTest {

    @Test
    void testGetRepoFactory() {
        MvcConfiguration config = new MvcConfiguration();

        RepoFactory factory = config.getRepoFactory();

        assertNotNull(factory, "La factory retournée ne doit pas être null");
        assertTrue(factory instanceof RepoFactoryMem, "La factory doit être une instance de RepoFactoryMem");
    }
}
