package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardColumnRepo;

public class BoardColumnRepoMem implements BoardColumnRepo {

    private final Map<Long, BoardColumn> store =
            Collections.synchronizedMap(new TreeMap<>());
    private long nextId = 1;

    @Override
    public void persist(BoardColumn column) {
        if (column.getId() == 0) {
            column.setId(nextId++);
        }
        store.put(column.getId(), column);
    }

    @Override
    public BoardColumn find(long id) {
        return store.get(id);
    }

    @Override
    public void remove(long id) {
        store.remove(id);
    }

    @Override
    public Collection<BoardColumn> findByBoardId(long boardId) {
        return store.values().stream()
                .filter(col -> col.getBoardId() == boardId)
                .sorted((c1, c2) -> Integer.compare(c1.getPosition(), c2.getPosition()))
                .collect(Collectors.toList());
    }
}