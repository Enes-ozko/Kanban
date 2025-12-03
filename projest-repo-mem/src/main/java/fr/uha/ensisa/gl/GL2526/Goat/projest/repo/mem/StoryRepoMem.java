package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;

public class StoryRepoMem implements StoryRepo {
    // Utilisation d'une Map synchronisée pour le stockage en mémoire [cite: 190, 191]
    private final Map<Long, Story> store = Collections.synchronizedMap(new TreeMap<Long, Story>());

    @Override
    public void persist(Story story) {
        // Sauvegarde le Story dans la map en utilisant son ID comme clé [cite: 192, 193]
        store.put(story.getId(), story);
    }

    @Override
    public void remove(long id) {
        // Retire le Story de la map [cite: 195]
        store.remove(id);
    }

    @Override
    public Story find(long id) {
        // Recherche le Story par ID [cite: 197, 199]
        return store.get(id);
    }

    @Override
    public Collection<Story> findAll() {
        // Retourne la collection de toutes les valeurs (Stories) [cite: 200, 201]
        return store.values();
    }

    @Override
    public Collection<Story> findByBoard(long boardId) {
        return store.values()
                .stream()
                .filter(story -> story.getBoardId() == boardId)
                .toList();
    }

    @Override
    public long count() {
        // Retourne la taille de la map [cite: 203, 204]
        return store.size();
    }
}


