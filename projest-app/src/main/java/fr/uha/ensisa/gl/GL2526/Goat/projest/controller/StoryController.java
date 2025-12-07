package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;

@Controller
@RequestMapping("/boards/{boardId}/stories")
public class StoryController {

    @Autowired
    private RepoFactory repoFactory;

    // --- CRÉATION ---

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
                                    @RequestParam(value = "column", required = false) Long columnId) { // CORRIGÉ: Long objet

        Board board = repoFactory.getBoardRepo().find(boardId);
        if (board == null) return new ModelAndView("redirect:/boards");

        if (name == null || name.isBlank()) {
            ModelAndView mav = showCreateForm(boardId);
            mav.addObject("error", "Story name is required");
            return mav;
        }

        long finalColumnId = (columnId == null) ? 0L : columnId;

        BoardColumn targetColumn = repoFactory.getBoardColumnRepo().find(finalColumnId);
        if (targetColumn != null && targetColumn.getMaxStories() > 0) {
            long currentStoriesCount = repoFactory.getStoryRepo()
                    .findAll().stream()
                    .filter(s -> s.getBoardId() == boardId && s.getColumnId() == finalColumnId)
                    .count();

            if (currentStoriesCount >= targetColumn.getMaxStories()) {
                ModelAndView mav = showCreateForm(boardId);
                mav.addObject("error", "Limite WIP atteinte (" + currentStoriesCount + "/" + targetColumn.getMaxStories() + ")");
                mav.addObject("name", name);
                return mav;
            }
        }

        Story story = new Story(boardId, name.trim(), finalColumnId);
        repoFactory.getStoryRepo().persist(story);

        return new ModelAndView("redirect:/boards/" + boardId);
    }

    // --- MODIFICATION ---

    @GetMapping("/{storyId}/edit")
    public ModelAndView showEditForm(@PathVariable("boardId") long boardId,
                                     @PathVariable("storyId") long storyId) {
        Board board = repoFactory.getBoardRepo().find(boardId);
        Story story = repoFactory.getStoryRepo().find(storyId);

        if (board == null || story == null) return new ModelAndView("redirect:/boards/" + boardId);

        ModelAndView mav = new ModelAndView("story-form");
        mav.addObject("board", board);
        mav.addObject("story", story);
        mav.addObject("columns", repoFactory.getBoardColumnRepo().findByBoardId(boardId));
        return mav;
    }

    @PostMapping("/{storyId}/edit")
    public ModelAndView updateStory(@PathVariable("boardId") long boardId,
                                    @PathVariable("storyId") long storyId,
                                    @RequestParam("name") String name,
                                    @RequestParam(value = "column", required = false) Long columnId) {

        Story story = repoFactory.getStoryRepo().find(storyId);
        if (story == null) return new ModelAndView("redirect:/boards/" + boardId);

        if (name == null || name.isBlank()) {
            ModelAndView mav = showEditForm(boardId, storyId);
            mav.addObject("error", "Story name cannot be empty");
            return mav;
        }

        if (columnId != null && columnId != story.getColumnId()) {
            BoardColumn targetColumn = repoFactory.getBoardColumnRepo().find(columnId);
            if (targetColumn != null && targetColumn.getMaxStories() > 0) {
                long targetColIdPrimitive = columnId.longValue();
                long currentStoriesCount = repoFactory.getStoryRepo().findAll().stream()
                        .filter(s -> s.getBoardId() == boardId && s.getColumnId() == targetColIdPrimitive)
                        .count();

                if (currentStoriesCount >= targetColumn.getMaxStories()) {
                    ModelAndView mav = showEditForm(boardId, storyId);
                    mav.addObject("error", "La colonne est pleine");
                    return mav;
                }
            }
            story.setColumnId(columnId);
        }

        story.setName(name.trim());
        repoFactory.getStoryRepo().persist(story);
        return new ModelAndView("redirect:/boards/" + boardId);
    }

    // --- SUPPRESSION ---

    @PostMapping("/{storyId}/delete")
    public ModelAndView deleteStory(@PathVariable("boardId") long boardId,
                                    @PathVariable("storyId") long storyId) {
        repoFactory.getStoryRepo().remove(storyId);
        return new ModelAndView("redirect:/boards/" + boardId);
    }

    // --- DÉPLACEMENT ---

    @PostMapping("/{storyId}/move")
    public ResponseEntity<String> moveStory(@PathVariable("boardId") long boardId,
                                            @PathVariable("storyId") long storyId,
                                            @RequestParam("columnId") long columnId) {
        Story story = repoFactory.getStoryRepo().find(storyId);
        BoardColumn targetColumn = repoFactory.getBoardColumnRepo().find(columnId);

        if (story == null || targetColumn == null) return ResponseEntity.notFound().build();

        if (targetColumn.getMaxStories() > 0 && story.getColumnId() != columnId) {
            long count = repoFactory.getStoryRepo().findAll().stream()
                    .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnId)
                    .count();
            if (count >= targetColumn.getMaxStories()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Column is full");
            }
        }
        story.setColumnId(columnId);
        repoFactory.getStoryRepo().persist(story);
        return ResponseEntity.ok("Moved");
    }
}