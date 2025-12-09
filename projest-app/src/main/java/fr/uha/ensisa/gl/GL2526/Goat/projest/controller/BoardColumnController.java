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

    @PostMapping
    public RedirectView create(
            @PathVariable("boardId") long boardId,
            @RequestParam("name") String name,
            @RequestParam(value = "maxStories", defaultValue = "0") int maxStories) {

        RedirectView redirectView = new RedirectView("/boards/" + boardId);
        redirectView.setContextRelative(true); // ✅ FIX: Garde le contexte /gl2526...

        if (name == null || name.isBlank()) {
            return redirectView;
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

        return redirectView;
    }

    @PostMapping("/{columnId}/move")
    public RedirectView moveColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            @RequestParam("newPosition") int newPosition) {

        RedirectView redirectView = new RedirectView("/boards/" + boardId);
        redirectView.setContextRelative(true); // ✅ FIX

        BoardColumn columnToMove = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToMove == null || columnToMove.getBoardId() != boardId) {
            return redirectView;
        }

        int oldPosition = columnToMove.getPosition();

        if (oldPosition == newPosition) {
            return redirectView;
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

        return redirectView;
    }

    @PostMapping("/{columnId}/delete")
    public RedirectView deleteColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            RedirectAttributes redirectAttributes) {

        RedirectView redirectView = new RedirectView("/boards/" + boardId);
        redirectView.setContextRelative(true); // ✅ FIX

        BoardColumn columnToDelete = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToDelete == null || columnToDelete.getBoardId() != boardId) {
            return redirectView;
        }

        long storyCount = repoFactory.getStoryRepo().countByColumnId(columnId);

        if (storyCount > 0) {
            redirectAttributes.addFlashAttribute("error_message",
                    "Cannot delete column '" + columnToDelete.getName() + "'. It contains " + storyCount + " stories.");
            return redirectView;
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

        return redirectView;
    }

    // ⬇️ C'est ICI que tu avais ton problème spécifique ⬇️
    @PostMapping("/{columnId}/edit")
    public RedirectView editColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            @RequestParam("name") String newName,
            @RequestParam(value = "maxStories", defaultValue = "0") int newMaxStories) {

        // ✅ FIX: Création de l'objet RedirectView explicitement pour activer le contextRelative
        RedirectView redirectView = new RedirectView("/boards/" + boardId);
        redirectView.setContextRelative(true);

        BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            return redirectView;
        }

        if (newName == null || newName.isBlank()) {
            return redirectView;
        }

        columnToEdit.setName(newName.trim());
        columnToEdit.setMaxStories(newMaxStories);

        repoFactory.getBoardColumnRepo().persist(columnToEdit);

        return redirectView;
    }

    @GetMapping("/edit/{columnId}")
    public ModelAndView showEditForm(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId) {

        BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            RedirectView redirectView = new RedirectView("/boards/" + boardId);
            redirectView.setContextRelative(true); // ✅ FIX aussi ici au cas où
            return new ModelAndView(redirectView);
        }

        ModelAndView mav = new ModelAndView("column-edit");
        mav.addObject("boardId", boardId);
        mav.addObject("column", columnToEdit);
        return mav;
    }
}