package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.StoryColumn;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

// Notez le suffixe "IT" pour Integration Test
class StoryRepoMemIT {

    private StoryRepoMem repo;

    @BeforeEach
    void setUp() {
        // En intégration réelle, on se connecterait à une vraie DB ici.
        // Pour ton cas mémoire, on instancie juste le repo.
        repo = new StoryRepoMem();
    }

    @Test
    void scenario_StoryLifecycle() {
        // --- ÉTAPE 1 : Création et Sauvegarde ---
        System.out.println("Step 1: User creates a story");
        Story story = new Story(1L, "Integration Story");
        repo.persist(story);
        long storyId = story.getId();

        // Vérification immédiate
        assertNotNull(repo.find(storyId));
        assertEquals(1, repo.count());

        // --- ÉTAPE 2 : Modification (Changement de colonne) ---
        System.out.println("Step 2: User moves story to DONE");
        // On récupère l'objet du repo pour être sûr de travailler sur la donnée persistée
        Story toUpdate = repo.find(storyId);
        toUpdate.setColumn(StoryColumn.DONE); // Assurez-vous que DONE existe dans l'Enum
        repo.persist(toUpdate); // Sauvegarde de la mise à jour

        // --- ÉTAPE 3 : Vérification de la persistance ---
        System.out.println("Step 3: Verify update is saved");
        Story reloaded = repo.find(storyId);
        assertEquals(StoryColumn.DONE, reloaded.getColumn(), "La colonne aurait dû être mise à jour");

        // --- ÉTAPE 4 : Suppression ---
        System.out.println("Step 4: User deletes the story");
        repo.remove(storyId);

        // --- ÉTAPE 5 : Validation finale ---
        assertNull(repo.find(storyId), "La story ne devrait plus exister");
        assertEquals(0, repo.count(), "Le repo devrait être vide");
    }
}