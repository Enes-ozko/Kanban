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
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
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

        // Préparation de la redirection correcte
        RedirectView redirect = new RedirectView("/boards/" + boardId);
        redirect.setContextRelative(true);

        if (name == null || name.isBlank()) {
            return redirect;
        }

        Collection<BoardColumn> existingColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);

        // --- NOUVEAU: Logique d'insertion AVANT "DONE" ---

        // 1. Chercher la colonne "Done" (insensible à la casse)
        BoardColumn doneColumn = existingColumns.stream()
                .filter(col -> "Done".equalsIgnoreCase(col.getName()))
                .findFirst()
                .orElse(null);

        int targetPosition;

        if (doneColumn != null) {
            // Cas 1: "Done" existe. La nouvelle colonne prend la position de "Done".
            targetPosition = doneColumn.getPosition();

            // 2. Décaler TOUTES les colonnes dont la position est >= targetPosition (+1)
            existingColumns.stream()
                    .filter(col -> col.getPosition() >= targetPosition)
                    .forEach(col -> {
                        col.setPosition(col.getPosition() + 1);
                        repoFactory.getBoardColumnRepo().persist(col);
                    });

        } else {
            // Cas 2: "Done" n'existe pas. Insérer simplement à la fin.
            BoardColumn lastColumn = existingColumns.stream()
                    .max(Comparator.comparingInt(BoardColumn::getPosition))
                    .orElse(null);

            targetPosition = lastColumn != null ? lastColumn.getPosition() + 1 : 1;
        }

        // --- FIN Logique d'insertion AVANT "DONE" ---

        BoardColumn newColumn = new BoardColumn(boardId, name.trim(), targetPosition, maxStories);
        repoFactory.getBoardColumnRepo().persist(newColumn);

        return redirect;
    }

    @PostMapping("/{columnId}/move")
    public RedirectView moveColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            @RequestParam("newPosition") int newPosition) {

        // Préparation de la redirection correcte
        RedirectView redirect = new RedirectView("/boards/" + boardId);
        redirect.setContextRelative(true);

        BoardColumn columnToMove = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToMove == null || columnToMove.getBoardId() != boardId) {
            return redirect;
        }

        int oldPosition = columnToMove.getPosition();

        if (oldPosition == newPosition) {
            return redirect;
        }

        Collection<BoardColumn> allColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);
        int maxPosition = allColumns.size();
        int finalNewPosition = Math.max(1, Math.min(newPosition, maxPosition));

        if (finalNewPosition < oldPosition) {
            allColumns.stream()
                    .filter(col -> col.getPosition() >= finalNewPosition && col.getPosition() < oldPosition)
                    .forEach(col -> {
                        col.setPosition(col.getPosition() + 1);
                        repoFactory.getBoardColumnRepo().persist(col);
                    });
        } else {
            allColumns.stream()
                    .filter(col -> col.getPosition() > oldPosition && col.getPosition() <= finalNewPosition)
                    .forEach(col -> {
                        col.setPosition(col.getPosition() - 1);
                        repoFactory.getBoardColumnRepo().persist(col);
                    });
        }

        columnToMove.setPosition(finalNewPosition);
        repoFactory.getBoardColumnRepo().persist(columnToMove);

        return redirect;
    }


    @PostMapping("/{columnId}/delete")
    public RedirectView deleteColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            RedirectAttributes redirectAttributes) {

        // Préparation de la redirection correcte
        RedirectView redirect = new RedirectView("/boards/" + boardId);
        redirect.setContextRelative(true);

        BoardColumn columnToDelete = repoFactory.getBoardColumnRepo().find(columnId);

        // 1. Vérifications de base
        if (columnToDelete == null || columnToDelete.getBoardId() != boardId) {
            return redirect;
        }

        // --- RÈGLE MÉTIER : VÉRIFICATION DU CONTENU DE LA COLONNE ---
        long storyCount = repoFactory.getStoryRepo().countByColumnId(columnId);

        if (storyCount > 0) {
            // AJOUT DU MESSAGE D'ERREUR
            redirectAttributes.addFlashAttribute("error_message",
                    "Cannot delete column '" + columnToDelete.getName() + "'. It contains " + storyCount + " stories.");
            return redirect;
        }
        // ----------------------------------------------------

        int deletedPosition = columnToDelete.getPosition();

        // 2. Suppression et décalage des positions
        repoFactory.getBoardColumnRepo().remove(columnId);

        Collection<BoardColumn> allColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);

        allColumns.stream()
                .filter(col -> col.getPosition() > deletedPosition)
                .forEach(col -> {
                    col.setPosition(col.getPosition() - 1);
                    repoFactory.getBoardColumnRepo().persist(col);
                });

        return redirect;
    }

    @PostMapping("/{columnId}/edit")
    public RedirectView editColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            @RequestParam("name") String newName,
            @RequestParam(value = "maxStories", defaultValue = "0") int newMaxStories) {

        // Préparation de la redirection correcte
        RedirectView redirect = new RedirectView("/boards/" + boardId);
        redirect.setContextRelative(true);

        BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            return redirect;
        }

        if (newName == null || newName.isBlank()) {
            return redirect;
        }

        columnToEdit.setName(newName.trim());
        columnToEdit.setMaxStories(newMaxStories);

        repoFactory.getBoardColumnRepo().persist(columnToEdit);

        return redirect;
    }

    @GetMapping("/edit/{columnId}")
    public ModelAndView showEditForm(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId) {

        BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            RedirectView redirect = new RedirectView("/boards/" + boardId);
            redirect.setContextRelative(true);
            return new ModelAndView(redirect);
        }

        ModelAndView mav = new ModelAndView("column-edit");
        mav.addObject("boardId", boardId);
        mav.addObject("column", columnToEdit);
        return mav;
    }
}