package fr.uha.ensisa.gl.GL2526.Goat.projest.repo;

import java.util.Collection;
import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;

public interface BoardColumnRepo {
    void persist(BoardColumn column);
    Collection<BoardColumn> findByBoardId(long boardId); // Pour récupérer toutes les colonnes d'un Board
    BoardColumn find(long id);
    void remove(long id);
}