package fr.uha.ensisa.gl.GL2526.Goat.projest.repo;

public interface RepoFactory {
    StoryRepo getStoryRepo();
    MilestoneRepo getMilestoneRepo();
    BoardRepo getBoardRepo();
    TaskRepo getTaskRepo();

    BoardColumnRepo getBoardColumnRepo();
}
