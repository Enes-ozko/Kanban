package fr.uha.ensisa.gl.GL2526.Goat.projest.repo;

import java.util.Collection;
// Assurez-vous d'importer la classe Issue depuis son package
import fr.uha.ensisa.gl.GL2526.Goat.projest.Issue;

public interface IssueRepo {
    // Persiste (sauvegarde ou met à jour) un Issue [cite: 169]
    public void persist(Issue issue);

    // Supprime un Issue par son identifiant [cite: 170]
    public void remove(long id);

    // Trouve et retourne un Issue par son identifiant [cite: 171]
    public Issue find(long id);

    // Retourne tous les Issues [cite: 172]
    public Collection<Issue> findAll();

    // Compte le nombre d'Issues [cite: 172]
    public long count();
}