package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardRepo;

public class BoardRepoMem implements BoardRepo {
    private final Map<Long, Board> store = Collections.synchronizedMap(new TreeMap<>());

    @Override
    public void persist(Board board) {
        store.put(board.getId(), board);
    }

    @Override
    public void remove(long id) {
        store.remove(id);
    }

    @Override
    public Board find(long id) {
        return store.get(id);
    }

    @Override
    public Collection<Board> findAll() {
        return store.values();
    }

    @Override
    public long count() {
        return store.size();
    }
}

