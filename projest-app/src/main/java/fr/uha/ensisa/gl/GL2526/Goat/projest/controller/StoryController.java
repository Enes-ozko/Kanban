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

    // --- CRÉATION (Déjà existant) ---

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

        // Vérification WIP Limit à la création
        BoardColumn targetColumn = repoFactory.getBoardColumnRepo().find(columnId);
        if (targetColumn != null && targetColumn.getMaxStories() > 0) {
            long currentStoriesCount = repoFactory.getStoryRepo()
                    .findAll()
                    .stream()
                    .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnId)
                    .count();

            if (currentStoriesCount >= targetColumn.getMaxStories()) {
                ModelAndView mav = showCreateForm(boardId);
                String beautifiedError = String.format(
                        "⚠️ Impossible d'ajouter la story : la colonne '%s' a atteint sa limite WIP (%d/%d).",
                        targetColumn.getName(),
                        currentStoriesCount,
                        targetColumn.getMaxStories()
                );
                mav.addObject("error", beautifiedError);
                mav.addObject("name", name); // Pour ne pas perdre ce que l'user a tapé
                return mav;
            }
        }

        Story story = new Story(boardId, name.trim(), columnId);
        repoFactory.getStoryRepo().persist(story);

        return new ModelAndView("redirect:/boards/" + boardId);
    }

    // --- MODIFICATION (Nouveau code ajouté) ---

    @GetMapping("/{storyId}/edit")
    public ModelAndView showEditForm(@PathVariable("boardId") long boardId,
                                     @PathVariable("storyId") long storyId) {
        Board board = repoFactory.getBoardRepo().find(boardId);
        Story story = repoFactory.getStoryRepo().find(storyId);

        if (board == null || story == null) {
            return new ModelAndView("redirect:/boards/" + boardId);
        }

        // On réutilise la vue "story-form" qui est maintenant capable de gérer l'édition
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

        // Vérification WIP Limit lors de la modification de colonne
        if (columnId != null && columnId != story.getColumnId()) {
            BoardColumn targetColumn = repoFactory.getBoardColumnRepo().find(columnId);
            if (targetColumn != null && targetColumn.getMaxStories() > 0) {
                long currentStoriesCount = repoFactory.getStoryRepo().findAll().stream()
                        .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnId)
                        .count();

                if (currentStoriesCount >= targetColumn.getMaxStories()) {
                    ModelAndView mav = showEditForm(boardId, storyId);
                    String errorMsg = String.format("⚠️ La colonne '%s' est pleine (%d/%d).",
                            targetColumn.getName(), currentStoriesCount, targetColumn.getMaxStories());
                    mav.addObject("error", errorMsg);
                    return mav;
                }
            }
            story.setColumnId(columnId);
        }

        story.setName(name.trim());
        repoFactory.getStoryRepo().persist(story);

        return new ModelAndView("redirect:/boards/" + boardId);
    }

    // --- SUPPRESSION (Nouveau code ajouté) ---

    @PostMapping("/{storyId}/delete")
    public ModelAndView deleteStory(@PathVariable("boardId") long boardId,
                                    @PathVariable("storyId") long storyId) {

        repoFactory.getStoryRepo().remove(storyId);

        return new ModelAndView("redirect:/boards/" + boardId);
    }

    // --- DÉPLACEMENT (Drag & Drop existant) ---

    @PostMapping("/{storyId}/move")
    public ResponseEntity<String> moveStory(@PathVariable("boardId") long boardId,
                                            @PathVariable("storyId") long storyId,
                                            @RequestParam("columnId") long columnId) {

        Story story = repoFactory.getStoryRepo().find(storyId);
        BoardColumn targetColumn = repoFactory.getBoardColumnRepo().find(columnId);

        if (story == null || targetColumn == null) {
            return ResponseEntity.notFound().build();
        }

        if (targetColumn.getMaxStories() > 0) {
            if (story.getColumnId() != columnId) {
                long count = repoFactory.getStoryRepo().findAll().stream()
                        .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnId)
                        .count();

                if (count >= targetColumn.getMaxStories()) {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Column is full");
                }
            }
        }
        story.setColumnId(columnId);
        repoFactory.getStoryRepo().persist(story);

        return ResponseEntity.ok("Moved");
    }
}