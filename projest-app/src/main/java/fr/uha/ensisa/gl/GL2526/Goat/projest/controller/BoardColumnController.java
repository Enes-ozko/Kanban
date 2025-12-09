package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
// import org.springframework.web.servlet.view.RedirectView; // Plus nécessaire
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
    public String create( // Changement type retour: String
                          @PathVariable("boardId") long boardId,
                          @RequestParam("name") String name,
                          @RequestParam(value = "maxStories", defaultValue = "0") int maxStories) {

        if (name == null || name.isBlank()) {
            return "redirect:/boards/" + boardId; // Correction : String + Concaténation
        }

        Collection<BoardColumn> existingColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);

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

        return "redirect:/boards/" + boardId; // Correction
    }

    @PostMapping("/{columnId}/move")
    public String moveColumn( // Changement type retour: String
                              @PathVariable("boardId") long boardId,
                              @PathVariable("columnId") long columnId,
                              @RequestParam("newPosition") int newPosition) {

        BoardColumn columnToMove = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToMove == null || columnToMove.getBoardId() != boardId) {
            return "redirect:/boards/" + boardId; // Correction
        }

        int oldPosition = columnToMove.getPosition();

        if (oldPosition == newPosition) {
            return "redirect:/boards/" + boardId; // Correction
        }

        // ... (Logique de déplacement) ...

        columnToMove.setPosition(newPosition);
        repoFactory.getBoardColumnRepo().persist(columnToMove);

        return "redirect:/boards/" + boardId; // Correction
    }


    @PostMapping("/{columnId}/delete")
    public String deleteColumn( // Changement type retour: String
                                @PathVariable("boardId") long boardId,
                                @PathVariable("columnId") long columnId,
                                RedirectAttributes redirectAttributes) {

        BoardColumn columnToDelete = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToDelete == null || columnToDelete.getBoardId() != boardId) {
            return "redirect:/boards/" + boardId; // Correction
        }

        long storyCount = repoFactory.getStoryRepo().countByColumnId(columnId);

        if (storyCount > 0) {
            redirectAttributes.addFlashAttribute("error_message",
                    "Cannot delete column '" + columnToDelete.getName() + "'. It contains " + storyCount + " stories.");
            return "redirect:/boards/" + boardId; // Correction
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

        return "redirect:/boards/" + boardId; // Correction
    }

    @PostMapping("/{columnId}/edit")
    public String editColumn( // Changement type retour: String
                              @PathVariable("boardId") long boardId,
                              @PathVariable("columnId") long columnId,
                              @RequestParam("name") String newName,
                              @RequestParam(value = "maxStories", defaultValue = "0") int newMaxStories) {

        BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            return "redirect:/boards/" + boardId; // Correction
        }

        if (newName == null || newName.isBlank()) {
            return "redirect:/boards/" + boardId; // Correction
        }

        columnToEdit.setName(newName.trim());
        columnToEdit.setMaxStories(newMaxStories);

        repoFactory.getBoardColumnRepo().persist(columnToEdit);

        return "redirect:/boards/" + boardId; // Correction
    }

    @GetMapping("/edit/{columnId}")
    public ModelAndView showEditForm(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId) {

        BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            // Correction 12 : Redirection propre via ModelAndView
            return new ModelAndView("redirect:/boards/" + boardId);
        }

        ModelAndView mav = new ModelAndView("column-edit");
        mav.addObject("boardId", boardId);
        mav.addObject("column", columnToEdit);
        return mav;
    }
}