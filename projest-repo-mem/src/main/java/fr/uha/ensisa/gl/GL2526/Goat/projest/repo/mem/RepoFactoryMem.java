package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.IssueRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.MilestoneRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardRepo;

public class RepoFactoryMem implements RepoFactory {
    // Le dépôt est un singleton, créé une seule fois [cite: 211]
    public final IssueRepo issueRepo = new IssueRepoMem();
    public final MilestoneRepo milestoneRepo = new MilestoneRepoMem();
    public final BoardRepo boardRepo = new BoardRepoMem();

    @Override
    public IssueRepo getIssueRepo() {
        // Retourne l'instance unique [cite: 212, 213]
        return this.issueRepo;
    }

    @Override
    public MilestoneRepo getMilestoneRepo() {
        // Retourne l'instance unique
        return this.milestoneRepo;
    }

    @Override
    public BoardRepo getBoardRepo() {
        return this.boardRepo;
    }
}