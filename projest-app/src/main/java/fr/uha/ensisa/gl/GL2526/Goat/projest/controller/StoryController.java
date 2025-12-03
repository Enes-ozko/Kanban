package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import java.util.Arrays;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.StoryColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
@Controller
@RequestMapping("/boards/{boardId}/stories")
public class StoryController {

    @Autowired
    private RepoFactory repoFactory;

    @GetMapping("/new")
    public ModelAndView showCreateForm(@PathVariable("boardId") long boardId) {
        Board board = repoFactory.getBoardRepo().find(boardId);
        if (board == null) return new ModelAndView("redirect:/boards");

        ModelAndView mav = new ModelAndView("story-form");
        mav.addObject("board", board);
        mav.addObject("columns", repoFactory.getBoardColumnRepo().findByBoardId(boardId));
        return mav;
    }

    @PostMapping
    public ModelAndView createStory(@PathVariable("boardId") long boardId,
                                    @RequestParam("name") String name,
                                    @RequestParam(value = "column", required = false) long columnId) {

        Board board = repoFactory.getBoardRepo().find(boardId);
        if (board == null) return new ModelAndView("redirect:/boards");

        if (name == null || name.isBlank()) {
            ModelAndView mav = showCreateForm(boardId);
            mav.addObject("error", "Story name is required");
            return mav;
        }

        Story story = new Story(boardId, name.trim(), columnId);
        repoFactory.getStoryRepo().persist(story);

        return new ModelAndView("redirect:/boards/" + boardId);
    }
}

