package fr.uha.ensisa.gl.GL2526.Goat.projest.repo;

import java.util.Collection;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Issue;

public interface IssueRepo {
    public void persist(Issue issue);
    public void remove(long id);
    public Issue find(long id);
    public Collection<Issue> findAll();
    public long count();
}