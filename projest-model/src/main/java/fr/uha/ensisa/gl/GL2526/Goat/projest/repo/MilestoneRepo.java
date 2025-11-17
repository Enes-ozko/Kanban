package fr.uha.ensisa.gl.GL2526.Goat.projest.repo;

import java.util.Collection;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Milestone;

public interface MilestoneRepo {
    public void persist(Milestone milestone);
    public void remove(long id);
    public Milestone find(long id);
    public Collection<Milestone> findAll();
    public long count();
}

