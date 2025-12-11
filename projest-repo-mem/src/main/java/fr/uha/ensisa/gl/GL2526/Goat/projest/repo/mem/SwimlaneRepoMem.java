package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Swimlane;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.SwimlaneRepo;

public class SwimlaneRepoMem implements SwimlaneRepo {

    private final Map<Long, Swimlane> store =
            Collections.synchronizedMap(new TreeMap<>());
    private long nextId = 1;

    @Override
    public void persist(Swimlane swimlane) {
        if (swimlane.getId() == 0) {
            swimlane.setId(nextId++);
        }
        store.put(swimlane.getId(), swimlane);
    }

    @Override
    public Swimlane find(long id) {
        return store.get(id);
    }

    @Override
    public void remove(long id) {
        store.remove(id);
    }

    @Override
    public Collection<Swimlane> findByBoardId(long boardId) {
        return store.values().stream()
                .filter(swimlane -> swimlane.getBoardId() == boardId)
                .sorted((s1, s2) -> Integer.compare(s1.getPosition(), s2.getPosition()))
                .collect(Collectors.toList());
    }
}
