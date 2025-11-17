package fr.uha.ensisa.gl.GL2526.Goat.projest.repo;

import java.util.Collection;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;

public interface BoardRepo {
    void persist(Board board);
    void remove(long id);
    Board find(long id);
    Collection<Board> findAll();
    long count();
}

