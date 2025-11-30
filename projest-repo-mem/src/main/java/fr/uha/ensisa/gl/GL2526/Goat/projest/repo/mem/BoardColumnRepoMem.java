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

    // NOUVEAU : Implémentation de la recherche par Board ID
    @Override
    public Collection<BoardColumn> findByBoardId(long boardId) {
        // Filtre les colonnes pour ne retourner que celles associées à ce Board
        return store.values().stream()
                .filter(col -> col.getBoardId() == boardId)
                // Trie par position
                .sorted((c1, c2) -> Integer.compare(c1.getPosition(), c2.getPosition()))
                .collect(Collectors.toList());
    }
}