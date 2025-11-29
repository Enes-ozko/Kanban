package fr.uha.ensisa.gl.GL2526.Goat.projest.repo;

import java.util.Collection;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Task;

public interface TaskRepo {
    void persist(Task task);
    void remove(long id);
    Task find(long id);
    Collection<Task> findAll();
    long count();
}
