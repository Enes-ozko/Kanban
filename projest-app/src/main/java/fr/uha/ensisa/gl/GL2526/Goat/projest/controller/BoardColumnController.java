package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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

    // ✅ CORRECTION : On renvoie un String "redirect:..." au lieu de RedirectView
    @PostMapping
    public String create(
            @PathVariable("boardId") long boardId,
            @RequestParam("name") String name,
            @RequestParam(value = "maxStories", defaultValue = "0") int maxStories) {

        if (name == null || name.isBlank()) {
            return "redirect:/boards/" + boardId;
        }

        Collection<BoardColumn> existingColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);

        // --- Logique d'insertion AVANT "DONE" ---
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

        return "redirect:/boards/" + boardId;
    }

    // ✅ CORRECTION : String redirect
    @PostMapping("/{columnId}/move")
    public String moveColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            @RequestParam("newPosition") int newPosition) {

        BoardColumn columnToMove = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToMove == null || columnToMove.getBoardId() != boardId) {
            return "redirect:/boards/" + boardId;
        }

        int oldPosition = columnToMove.getPosition();
        if (oldPosition == newPosition) {
            return "redirect:/boards/" + boardId;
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

        return "redirect:/boards/" + boardId;
    }

    // ✅ CORRECTION : String redirect + Flash Attributes fonctionnent maintenant correctement
    @PostMapping("/{columnId}/delete")
    public String deleteColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            RedirectAttributes redirectAttributes) {

        BoardColumn columnToDelete = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToDelete == null || columnToDelete.getBoardId() != boardId) {
            return "redirect:/boards/" + boardId;
        }

        long storyCount = repoFactory.getStoryRepo().countByColumnId(columnId);

        // Si des stories existent, on ajoute le message et on redirige.
        // Spring gérera le contexte ET l'affichage du message.
        if (storyCount > 0) {
            redirectAttributes.addFlashAttribute("error_message",
                    "Cannot delete column '" + columnToDelete.getName() + "'. It contains " + storyCount + " stories.");
            return "redirect:/boards/" + boardId;
        }

        int deletedPosition = columnToDelete.getPosition();
        repoFactory.getBoardColumnRepo().remove(columnId);

        Collection<BoardColumn> allColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);
        allColumns.stream()
                .filter(col -> col.getPosition() > deletedPosition)
                .forEach(col -> {
                    col.setPosition(col.getPosition() - 1);
                    repoFactory.getBoardColumnRepo().persist(col);
                });

        return "redirect:/boards/" + boardId;
    }

    // ✅ CORRECTION : String redirect
    @PostMapping("/{columnId}/edit")
    public String editColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            @RequestParam("name") String newName,
            @RequestParam(value = "maxStories", defaultValue = "0") int newMaxStories) {

        BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            return "redirect:/boards/" + boardId;
        }

        if (newName != null && !newName.isBlank()) {
            columnToEdit.setName(newName.trim());
        }

        columnToEdit.setMaxStories(newMaxStories);
        repoFactory.getBoardColumnRepo().persist(columnToEdit);

        return "redirect:/boards/" + boardId;
    }

    @GetMapping("/edit/{columnId}")
    public ModelAndView showEditForm(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId) {

        BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            return new ModelAndView("redirect:/boards/" + boardId);
        }

        ModelAndView mav = new ModelAndView("column-edit");
        mav.addObject("boardId", boardId);
        mav.addObject("column", columnToEdit);
        return mav;
    }
}