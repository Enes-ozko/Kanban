package fr.uha.ensisa.gl.GL2526.Goat.projest.repo;

import java.util.Collection;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Swimlane;

public interface SwimlaneRepo {
    void persist(Swimlane swimlane);
    Collection<Swimlane> findByBoardId(long boardId);
    Swimlane find(long id);
    void remove(long id);
}
