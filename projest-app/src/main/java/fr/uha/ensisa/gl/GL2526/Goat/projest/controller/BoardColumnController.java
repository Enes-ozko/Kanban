package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;

import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;

import java.util.Collection;
import java.util.Comparator;

@Controller
@RequestMapping("/boards/{boardId}/columns")
public class BoardColumnController {

    @Autowired
    private RepoFactory repoFactory;

    @GetMapping("/new")
    public ModelAndView showCreateForm(@PathVariable("boardId") long boardId) {
        ModelAndView mav = new ModelAndView("boardcolumn");
        mav.addObject("boardId", boardId);
        return mav;
    }

    // Méthode CREATE (conserve ta logique d'ajout en avant-dernière position)
    @PostMapping
    public RedirectView create(
            @PathVariable("boardId") long boardId,
            @RequestParam("name") String name,
            @RequestParam(value = "maxStories", defaultValue = "0") int maxStories) {

        if (name == null || name.isBlank()) {
            return new RedirectView("/boards/" + boardId);
        }

        Collection<BoardColumn> existingColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);

        // Trouver la colonne avec la position maximale (la dernière colonne)
        BoardColumn lastColumn = existingColumns.stream()
                .max(Comparator.comparingInt(BoardColumn::getPosition))
                .orElse(null);

        int newPosition;

        if (lastColumn != null) {
            // 1. Définir la nouvelle position à la position de la dernière colonne existante.
            // (Si pos max = 3, newPosition = 3. La colonne sera insérée ici.)
            newPosition = lastColumn.getPosition();

            // 2. Décaler la dernière colonne à la position suivante (3 -> 4).
            lastColumn.setPosition(lastColumn.getPosition() + 1);
            repoFactory.getBoardColumnRepo().persist(lastColumn);
        } else {
            // Première colonne du board, position 1.
            newPosition = 1;
        }

        BoardColumn newColumn = new BoardColumn(boardId, name.trim(), newPosition, maxStories);
        repoFactory.getBoardColumnRepo().persist(newColumn);

        return new RedirectView("/boards/" + boardId);
    }

    // --- NOUVELLE MÉTHODE MOVE ---
    @PostMapping("/{columnId}/move")
    public RedirectView moveColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            @RequestParam("newPosition") int newPosition) {

        BoardColumn columnToMove = repoFactory.getBoardColumnRepo().find(columnId);

        // 1. Vérifications de base (colonne existe et appartient au board)
        if (columnToMove == null || columnToMove.getBoardId() != boardId) {
            return new RedirectView("/boards/" + boardId);
        }

        int oldPosition = columnToMove.getPosition();

        // Pas de changement de position
        if (oldPosition == newPosition) {
            return new RedirectView("/boards/" + boardId);
        }

        // 2. Récupérer toutes les colonnes du board (doivent être triées par position)
        Collection<BoardColumn> allColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);

        int maxPosition = allColumns.size();

        // 3. Limiter la nouvelle position à la plage valide [1, maxPosition]
        int finalNewPosition = Math.max(1, Math.min(newPosition, maxPosition));

        // Logique de décalage des colonnes intermédiaires
        if (finalNewPosition < oldPosition) {
            // Déplacement vers la GAUCHE (ex: 3 -> 1) :
            // Les colonnes intermédiaires doivent INCÉMENTER leur position (+1)
            allColumns.stream()
                    .filter(col -> col.getPosition() >= finalNewPosition && col.getPosition() < oldPosition)
                    .forEach(col -> {
                        col.setPosition(col.getPosition() + 1);
                        repoFactory.getBoardColumnRepo().persist(col);
                    });
        } else { // finalNewPosition > oldPosition
            // Déplacement vers la DROITE (ex: 1 -> 3) :
            // Les colonnes intermédiaires doivent DÉCRÉMENTER leur position (-1)
            allColumns.stream()
                    .filter(col -> col.getPosition() > oldPosition && col.getPosition() <= finalNewPosition)
                    .forEach(col -> {
                        col.setPosition(col.getPosition() - 1);
                        repoFactory.getBoardColumnRepo().persist(col);
                    });
        }

        // 4. Mettre à jour la position de la colonne déplacée
        columnToMove.setPosition(finalNewPosition);
        repoFactory.getBoardColumnRepo().persist(columnToMove);

        return new RedirectView("/boards/" + boardId);
    }
    // Dans BoardColumnController.java (à ajouter)

    @PostMapping("/{columnId}/delete")
    public RedirectView deleteColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId) {

        BoardColumn columnToDelete = repoFactory.getBoardColumnRepo().find(columnId);

        // 1. Vérifications de base
        if (columnToDelete == null || columnToDelete.getBoardId() != boardId) {
            return new RedirectView("/boards/" + boardId);
        }

        int deletedPosition = columnToDelete.getPosition();

        // 2. Supprimer la colonne du Repo
        repoFactory.getBoardColumnRepo().remove(columnId);

        // 3. Décalage des positions des colonnes restantes
        // Toutes les colonnes avec une position > deletedPosition doivent être décrémentées (-1)

        Collection<BoardColumn> allColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);

        allColumns.stream()
                // On filtre seulement les colonnes qui viennent après la position supprimée
                .filter(col -> col.getPosition() > deletedPosition)
                .forEach(col -> {
                    col.setPosition(col.getPosition() - 1);
                    // On persiste le changement de position
                    repoFactory.getBoardColumnRepo().persist(col);
                });

        return new RedirectView("/boards/" + boardId);
    }
    @PostMapping("/{columnId}/edit")
    public RedirectView editColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            @RequestParam("name") String newName,
            @RequestParam(value = "maxStories", defaultValue = "0") int newMaxStories) {

        BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId);

        // 1. Vérifications de base (existence et appartenance au board)
        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            // Rediriger si la colonne n'est pas trouvée ou n'appartient pas au board
            return new RedirectView("/boards/" + boardId);
        }

        // 2. Vérification du nouveau nom (le nom ne doit pas être vide)
        if (newName == null || newName.isBlank()) {
            // Optionnel : rediriger vers la page d'édition avec un message d'erreur si le nom est obligatoire
            return new RedirectView("/boards/" + boardId);
        }

        // 3. Appliquer les modifications
        columnToEdit.setName(newName.trim());
        columnToEdit.setMaxStories(newMaxStories);

        // 4. Persister les changements (cette méthode met à jour l'objet existant)
        repoFactory.getBoardColumnRepo().persist(columnToEdit);

        return new RedirectView("/boards/" + boardId);
    }
    @GetMapping("/edit/{columnId}")
    public ModelAndView showEditForm(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId) {

        BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            return new ModelAndView(new RedirectView("/boards/" + boardId));
        }

        // Réutilise le même template mais peuple les champs avec la colonne existante
        ModelAndView mav = new ModelAndView("column-edit"); // Créez column-edit.html
        mav.addObject("boardId", boardId);
        mav.addObject("column", columnToEdit);
        return mav;
    }
}