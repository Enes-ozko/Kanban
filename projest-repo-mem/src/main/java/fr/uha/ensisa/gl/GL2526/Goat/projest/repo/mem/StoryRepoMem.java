package fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;

public class StoryRepoMem implements StoryRepo {
    private final Map<Long, Story> store = Collections.synchronizedMap(new TreeMap<Long, Story>());

    @Override
    public void persist(Story story) {
        store.put(story.getId(), story);
    }

    @Override
    public void remove(long id) {
        store.remove(id);
    }

    @Override
    public Story find(long id) {
        return store.get(id);
    }

    @Override
    public Collection<Story> findAll() {
        return store.values();
    }

    @Override
    public Collection<Story> findByBoard(long boardId) {
        return store.values()
                .stream()
                .filter(story -> story.getBoardId() == boardId)
                .toList();
    }

    @Override
    public long count() {
        return store.size();
    }

    public long countByColumnId(long columnId) {
        return store.values().stream()
                .filter(story -> story.getColumnId() == columnId)
                .count();
    }
}


