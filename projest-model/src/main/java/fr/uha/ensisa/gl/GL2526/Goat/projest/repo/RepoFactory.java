package fr.uha.ensisa.gl.GL2526.Goat.projest.repo;

public interface RepoFactory {
    // Retourne le dépôt responsable de la gestion des Issues [cite: 178]
    public IssueRepo getIssueRepo();
    public MilestoneRepo getMilestoneRepo();
}