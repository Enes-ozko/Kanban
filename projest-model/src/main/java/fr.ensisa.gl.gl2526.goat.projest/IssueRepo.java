package fr.uha.ensisa.gl.gl2526.goat.projest.repo;
import java.util.Collection;
import fr.uha.ensisa.gl.gl2526.goat.projest.Issue;



public interface IssueRepo {
public void persist(Issue issue);
public void remove(long id);
public Test find(long id);
public Collection<Issue> findAll();
public long count();
}