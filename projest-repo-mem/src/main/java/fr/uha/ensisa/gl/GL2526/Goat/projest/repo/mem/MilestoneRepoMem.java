package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Milestone;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.MilestoneRepo;

public class MilestoneRepoMem implements MilestoneRepo {
    // Utilisation d'une Map synchronisée pour le stockage en mémoire
    private final Map<Long, Milestone> store = Collections.synchronizedMap(new TreeMap<Long, Milestone>());

    @Override
    public void persist(Milestone milestone) {
        // Sauvegarde le Milestone dans la map en utilisant son ID comme clé
        store.put(milestone.getId(), milestone);
    }

    @Override
    public void remove(long id) {
        // Retire le Milestone de la map
        store.remove(id);
    }

    @Override
    public Milestone find(long id) {
        // Recherche le Milestone par ID
        return store.get(id);
    }

    @Override
    public Collection<Milestone> findAll() {
        // Retourne la collection de toutes les valeurs (Milestones)
        return store.values();
    }

    @Override
    public long count() {
        // Retourne la taille de la map
        return store.size();
    }
}

