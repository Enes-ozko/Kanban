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

import java.util.Collection; // Import nécessaire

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

        if (name == null || name.isBlank()) {
            return new RedirectView("/boards/" + boardId);
        }

        Collection<BoardColumn> existingColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);

        BoardColumn lastColumn = existingColumns.stream()
                .max((c1, c2) -> Integer.compare(c1.getPosition(), c2.getPosition()))
                .orElse(null);

        int newPosition;

        if (lastColumn != null) {
            newPosition = lastColumn.getPosition();

            lastColumn.setPosition(lastColumn.getPosition() + 1);
            repoFactory.getBoardColumnRepo().persist(lastColumn);
        } else {
            newPosition = 1;
        }

        BoardColumn newColumn = new BoardColumn(boardId, name.trim(), newPosition, maxStories);
        repoFactory.getBoardColumnRepo().persist(newColumn);

        return new RedirectView("/boards/" + boardId);
    }
}