package fr.uha.ensisa.gl.GL2526.Goat.projest.repo;

import java.util.Collection;
// Assurez-vous d'importer la classe Story depuis son package
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;

public interface StoryRepo {
    // Persiste (sauvegarde ou met à jour) un Story [cite: 169]
    public void persist(Story story);

    // Supprime un Story par son identifiant [cite: 170]
    public void remove(long id);

    // Trouve et retourne un Story par son identifiant [cite: 171]
    public Story find(long id);

    // Retourne tous les Stories [cite: 172]
    public Collection<Story> findAll();

    Collection<Story> findByBoard(long boardId);

    // Compte le nombre de Stories [cite: 172]
    public long count();
}


