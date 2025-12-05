package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping; // NOUVEAU
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView; // NOUVEAU
import org.springframework.web.servlet.view.RedirectView;

import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn; // NOUVEAU
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;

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

        long lastPosition = repoFactory.getBoardColumnRepo()
                .findByBoardId(boardId)
                .stream()
                .mapToLong(BoardColumn::getPosition)
                .max()
                .orElse(0);

        BoardColumn newColumn = new BoardColumn(boardId, name.trim(), (int) (lastPosition + 1), maxStories);
        repoFactory.getBoardColumnRepo().persist(newColumn);

        return new RedirectView("/boards/" + boardId);
    }
}