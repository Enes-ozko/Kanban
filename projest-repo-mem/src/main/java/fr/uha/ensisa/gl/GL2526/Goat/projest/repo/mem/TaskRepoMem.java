package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Task;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.TaskRepo;

public class TaskRepoMem implements TaskRepo {
    
    private final Map<Long, Task> store = Collections.synchronizedMap(new TreeMap<Long, Task>());

    @Override
    public void persist(Task task) {
        // Sauvegarde le Task dans la map en utilisant son ID comme clé
        store.put(task.getId(), task);
    }

    @Override
    public void remove(long id) {
        // Retire le Task de la map
        store.remove(id);
    }

    @Override
    public Task find(long id) {
        // Recherche le Task par ID
        return store.get(id);
    }

    @Override
    public Collection<Task> findAll() {
        // Retourne la collection de toutes les valeurs (Tasks)
        return store.values();
    }

    @Override
    public long count() {
        // Retourne la taille de la map
        return store.size();
    }
}
