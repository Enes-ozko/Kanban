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
import org.springframework.web.servlet.mvc.support.RedirectAttributes; // Utilisé pour les messages d'erreur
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

    @PostMapping
    public RedirectView create(
            @PathVariable("boardId") long boardId,
            @RequestParam("name") String name,
            @RequestParam(value = "maxStories", defaultValue = "0") int maxStories) {

        // Correction 1: Utilisation du path variable pour la redirection
        if (name == null || name.isBlank()) {
            return new RedirectView("/boards/{boardId}");
        }

        Collection<BoardColumn> existingColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);

        // Logique d'insertion AVANT "DONE"
        BoardColumn doneColumn = existingColumns.stream()
                .filter(col -> "Done".equalsIgnoreCase(col.getName()))
                .findFirst()
                .orElse(null);

        int targetPosition;

        if (doneColumn != null) {
            targetPosition = doneColumn.getPosition();

            existingColumns.stream()
                    .filter(col -> col.getPosition() >= targetPosition)
                    .forEach(col -> {
                        col.setPosition(col.getPosition() + 1);
                        repoFactory.getBoardColumnRepo().persist(col);
                    });

        } else {
            BoardColumn lastColumn = existingColumns.stream()
                    .max(Comparator.comparingInt(BoardColumn::getPosition))
                    .orElse(null);

            targetPosition = lastColumn != null ? lastColumn.getPosition() + 1 : 1;
        }

        BoardColumn newColumn = new BoardColumn(boardId, name.trim(), targetPosition, maxStories);
        repoFactory.getBoardColumnRepo().persist(newColumn);

        // Correction 2: Utilisation du path variable pour la redirection
        return new RedirectView("/boards/{boardId}");
    }

    @PostMapping("/{columnId}/move")
    public RedirectView moveColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            @RequestParam("newPosition") int newPosition) {

        BoardColumn columnToMove = repoFactory.getBoardColumnRepo().find(columnId);


        if (columnToMove == null || columnToMove.getBoardId() != boardId) {
            // Correction 3: Utilisation du path variable pour la redirection
            return new RedirectView("/boards/{boardId}");
        }

        int oldPosition = columnToMove.getPosition();

        if (oldPosition == newPosition) {
            // Correction 4: Utilisation du path variable pour la redirection
            return new RedirectView("/boards/{boardId}");
        }

        // ... (Logique de déplacement) ...

        // CORRECTION ICI : On utilise directement la variable "newPosition" reçue en paramètre
        columnToMove.setPosition(newPosition);
        repoFactory.getBoardColumnRepo().persist(columnToMove);

        // Correction 5: Utilisation du path variable pour la redirection
        return new RedirectView("/boards/{boardId}");
    }


    @PostMapping("/{columnId}/delete")
    public RedirectView deleteColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            RedirectAttributes redirectAttributes) {

        BoardColumn columnToDelete = repoFactory.getBoardColumnRepo().find(columnId);

        // 1. Vérifications de base
        if (columnToDelete == null || columnToDelete.getBoardId() != boardId) {
            // Correction 6: Utilisation du path variable pour la redirection
            return new RedirectView("/boards/{boardId}");
        }

        // --- RÈGLE MÉTIER : VÉRIFICATION DU CONTENU DE LA COLONNE ---
        long storyCount = repoFactory.getStoryRepo().countByColumnId(columnId);

        if (storyCount > 0) {
            redirectAttributes.addFlashAttribute("error_message",
                    "Cannot delete column '" + columnToDelete.getName() + "'. It contains " + storyCount + " stories.");
            // Correction 7: Utilisation du path variable pour la redirection
            return new RedirectView("/boards/{boardId}");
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

        // Correction 8: Utilisation du path variable pour la redirection
        return new RedirectView("/boards/{boardId}");
    }

    @PostMapping("/{columnId}/edit")
    public RedirectView editColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            @RequestParam("name") String newName,
            @RequestParam(value = "maxStories", defaultValue = "0") int newMaxStories) {

        BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            // Correction 9: Utilisation du path variable pour la redirection
            return new RedirectView("/boards/{boardId}");
        }

        if (newName == null || newName.isBlank()) {
            // Correction 10: Utilisation du path variable pour la redirection
            return new RedirectView("/boards/{boardId}");
        }

        columnToEdit.setName(newName.trim());
        columnToEdit.setMaxStories(newMaxStories);

        repoFactory.getBoardColumnRepo().persist(columnToEdit);

        // Correction 11: Utilisation du path variable pour la redirection
        return new RedirectView("/boards/{boardId}");
    }

    @GetMapping("/edit/{columnId}")
    public ModelAndView showEditForm(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId) {

        BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            // Correction 12: Utilisation du path variable dans le ModelAndView
            return new ModelAndView(new RedirectView("/boards/{boardId}"));
        }

        ModelAndView mav = new ModelAndView("column-edit");
        mav.addObject("boardId", boardId);
        mav.addObject("column", columnToEdit);
        return mav;
    }
}