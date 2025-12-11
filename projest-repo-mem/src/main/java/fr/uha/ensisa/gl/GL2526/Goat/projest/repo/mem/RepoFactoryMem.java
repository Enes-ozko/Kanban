package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.SwimlaneRepo;

public class RepoFactoryMem implements RepoFactory {

    public final StoryRepo storyRepo = new StoryRepoMem();
    public final BoardRepo boardRepo = new BoardRepoMem();
    public final BoardColumnRepoMem boardColumnRepo = new BoardColumnRepoMem();
    public final SwimlaneRepoMem swimlaneRepo = new SwimlaneRepoMem();

    @Override
    public StoryRepo getStoryRepo() {
        return this.storyRepo;
    }

    @Override
    public BoardRepo getBoardRepo() {
        return this.boardRepo;
    }

    @Override
    public BoardColumnRepoMem getBoardColumnRepo() {
        return this.boardColumnRepo;
    }

    @Override
    public SwimlaneRepo getSwimlaneRepo() {
        return this.swimlaneRepo;
    }
}
