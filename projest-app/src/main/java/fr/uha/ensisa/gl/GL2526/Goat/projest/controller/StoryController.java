package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

@Controller
@RequestMapping("/boards/{boardId}/stories")
public class StoryController {

    @Autowired
    private RepoFactory repoFactory;

    @Autowired
    private StoryService storyService; // On injecte le nouveau service

    @GetMapping("/new")
    public ModelAndView showCreateForm(@PathVariable("boardId") final long boardId) {
        final Board board = repoFactory.getBoardRepo().find(boardId);
        if (board == null) return new ModelAndView("redirect:/boards");

        final ModelAndView mav = new ModelAndView("story-form");
        mav.addObject("board", board);
        mav.addObject("columns", repoFactory.getBoardColumnRepo().findByBoardId(boardId));
        return mav;
    }

    @PostMapping
    // Dans createStory
    public ModelAndView createStory(@PathVariable("boardId") final long boardId,
                                    @RequestParam(value = "name", required = false) final String name, // Ajoutez required = false
                                    @RequestParam(value = "description", required = false) final String description,
                                    @RequestParam(value = "column", required = false) final Long columnId) {
        // ... le reste du code est bon{

        final Board board = repoFactory.getBoardRepo().find(boardId);
        if (board == null) return new ModelAndView("redirect:/boards");

        if (name == null || name.isBlank()) {
            final ModelAndView mav = showCreateForm(boardId);
            mav.addObject("error", "Story name is required");
            return mav;
        }

        try {
            storyService.createStory(boardId, name, description);
        } catch (IllegalStateException e) {
            // Erreur métier (ex: WIP limit)
            final ModelAndView mav = showCreateForm(boardId);
            mav.addObject("error", e.getMessage());
            mav.addObject("name", name);
            return mav;
        } catch (Exception e) {
            // Erreur inattendue
            final ModelAndView mav = showCreateForm(boardId);
            mav.addObject("error", "Une erreur est survenue: " + e.getMessage());
            return mav;
        }

        return new ModelAndView("redirect:/boards/" + boardId);
    }

    @GetMapping("/{storyId}/edit")
    public ModelAndView showEditForm(@PathVariable("boardId") final long boardId,
                                     @PathVariable("storyId") final long storyId) {
        final Board board = repoFactory.getBoardRepo().find(boardId);
        final Story story = repoFactory.getStoryRepo().find(storyId);

        if (board == null || story == null) return new ModelAndView("redirect:/boards/" + boardId);

        final ModelAndView mav = new ModelAndView("story-form");
        mav.addObject("board", board);
        mav.addObject("story", story);
        mav.addObject("columns", repoFactory.getBoardColumnRepo().findByBoardId(boardId));
        return mav;
    }

    @PostMapping("/{storyId}/edit")
    public ModelAndView updateStory(@PathVariable("boardId") final long boardId,
                                    @PathVariable("storyId") final long storyId,
                                    @RequestParam(value = "name", required = false) final String name,
                                    @RequestParam(value = "description", required = false) final String description,
                                    @RequestParam(value = "column", required = false) final Long columnId) {

        if (name == null || name.isBlank()) {
            final ModelAndView mav = showEditForm(boardId, storyId);
            mav.addObject("error", "Story name cannot be empty");
            return mav;
        }

        try {
            storyService.updateStory(storyId, name, description, columnId);
        } catch (IllegalStateException e) {
            final ModelAndView mav = showEditForm(boardId, storyId);
            mav.addObject("error", e.getMessage());
            return mav;
        }

        return new ModelAndView("redirect:/boards/" + boardId);
    }

    @PostMapping("/{storyId}/delete")
    public ModelAndView deleteStory(@PathVariable("boardId") final long boardId,
                                    @PathVariable("storyId") final long storyId) {
        storyService.deleteStory(storyId);
        return new ModelAndView("redirect:/boards/" + boardId);
    }

    @PostMapping("/{storyId}/move")
    public ResponseEntity<String> moveStory(@PathVariable("boardId") final long boardId,
                                            @PathVariable("storyId") final long storyId,
                                            @RequestParam("columnId") final long columnId,
                                            @RequestParam(value = "swimlaneId", required = false) final Long swimlaneId,
                                            @RequestParam(value = "position", required = false) final Integer position) {
        try {
            storyService.moveStory(storyId, columnId, swimlaneId, position);
            return ResponseEntity.ok("Moved");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}