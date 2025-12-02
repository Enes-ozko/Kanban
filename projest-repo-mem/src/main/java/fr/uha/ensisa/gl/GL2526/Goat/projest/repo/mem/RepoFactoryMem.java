package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.MilestoneRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.TaskRepo;



public class RepoFactoryMem implements RepoFactory {
    
    public final StoryRepo storyRepo = new StoryRepoMem();
    public final MilestoneRepo milestoneRepo = new MilestoneRepoMem();
    public final BoardRepo boardRepo = new BoardRepoMem();
    public final TaskRepo taskRepo = new TaskRepoMem();
    public final BoardColumnRepoMem boardColumnRepo = new BoardColumnRepoMem(); // NOUVEAU

    @Override
    public StoryRepo getStoryRepo() {
       
        return this.storyRepo;
    }

    @Override
    public MilestoneRepo getMilestoneRepo() {
        
        return this.milestoneRepo;
    }

    @Override
    public BoardRepo getBoardRepo() {
        return this.boardRepo;
    }

    @Override
    public TaskRepo getTaskRepo() {
        return this.taskRepo;
    }

    @Override
    public BoardColumnRepoMem getBoardColumnRepo() {
        return this.boardColumnRepo;
    }
}
