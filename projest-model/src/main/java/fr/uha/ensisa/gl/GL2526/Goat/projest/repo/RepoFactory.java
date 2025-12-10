package fr.uha.ensisa.gl.GL2526.Goat.projest.repo;

public interface RepoFactory {
    StoryRepo getStoryRepo();
    BoardRepo getBoardRepo();
    BoardColumnRepo getBoardColumnRepo();
    SwimlaneRepo getSwimlaneRepo();
}
