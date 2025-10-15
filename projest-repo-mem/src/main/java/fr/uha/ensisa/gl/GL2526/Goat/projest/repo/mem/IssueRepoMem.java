package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Issue;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.IssueRepo;

public class IssueRepoMem implements IssueRepo {
    // Utilisation d'une Map synchronisée pour le stockage en mémoire [cite: 190, 191]
    private final Map<Long, Issue> store = Collections.synchronizedMap(new TreeMap<Long, Issue>());

    @Override
    public void persist(Issue issue) {
        // Sauvegarde l'Issue dans la map en utilisant son ID comme clé [cite: 192, 193]
        store.put(issue.getId(), issue);
    }

    @Override
    public void remove(long id) {
        // Retire l'Issue de la map [cite: 195]
        store.remove(id);
    }

    @Override
    public Issue find(long id) {
        // Recherche l'Issue par ID [cite: 197, 199]
        return store.get(id);
    }

    @Override
    public Collection<Issue> findAll() {
        // Retourne la collection de toutes les valeurs (Issues) [cite: 200, 201]
        return store.values();
    }

    @Override
    public long count() {
        // Retourne la taille de la map [cite: 203, 204]
        return store.size();
    }
}