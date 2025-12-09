package fr.uha.ensisa.gl.GL2526.Goat.projest.repo;

import java.util.Collection;
// Assurez-vous d'importer la classe Story depuis son package
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;

public interface StoryRepo {
    public void persist(Story story);

    public void remove(long id);

    public Story find(long id);

    public Collection<Story> findAll();

    Collection<Story> findByBoard(long boardId);

    public long count();

    public long countByColumnId(long columnId);
}


