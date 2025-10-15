package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.IssueRepo;

public class RepoFactoryMem implements RepoFactory {
    // Le dépôt est un singleton, créé une seule fois [cite: 211]
    public final IssueRepo issueRepo = new IssueRepoMem();

    @Override
    public IssueRepo getIssueRepo() {
        // Retourne l'instance unique [cite: 212, 213]
        return this.issueRepo;
    }
}