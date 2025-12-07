package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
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
                                    @RequestParam(value = "column", required = false) Long columnId) { // CORRIGÉ: Long objet

        Board board = repoFactory.getBoardRepo().find(boardId);
        if (board == null) return new ModelAndView("redirect:/boards");

        if (name == null || name.isBlank()) {
            ModelAndView mav = showCreateForm(boardId);
            mav.addObject("error", "Story name is required");
            return mav;
        }

        // New stories always go to backlog at the top (position = 0)
        // Find backlog column - create default columns if needed
        Collection<BoardColumn> columnsCollection = repoFactory.getBoardColumnRepo().findByBoardId(boardId);
        List<BoardColumn> columns = columnsCollection.stream().collect(Collectors.toList());
        if (columns.isEmpty()) {
            // Create default columns (including BACKLOG) if they don't exist
            int position = 1;
            for (fr.uha.ensisa.gl.GL2526.Goat.projest.StoryColumn staticColumn : fr.uha.ensisa.gl.GL2526.Goat.projest.StoryColumn.values()) {
                BoardColumn column = new BoardColumn(boardId, staticColumn.getDisplayName(), position++, 0);
                repoFactory.getBoardColumnRepo().persist(column);
            }
            columnsCollection = repoFactory.getBoardColumnRepo().findByBoardId(boardId);
            columns = columnsCollection.stream().collect(Collectors.toList());
        }
        
        BoardColumn backlogColumn = columns.stream()
                .filter(col -> col.getName().equals("BACKLOG"))
                .findFirst()
                .orElse(null);
        
        if (backlogColumn == null) {
            // Fallback: if no backlog column found, create one
            backlogColumn = new BoardColumn(boardId, "BACKLOG", 1, 0);
            repoFactory.getBoardColumnRepo().persist(backlogColumn);
        }
        
        long backlogColumnId = backlogColumn.getId();
        
        if (backlogColumn.getMaxStories() > 0) {
            long currentStoriesCount = repoFactory.getStoryRepo()
                    .findAll().stream()
                    .filter(s -> s.getBoardId() == boardId && s.getColumnId() == backlogColumnId)
                    .count();

            if (currentStoriesCount >= backlogColumn.getMaxStories()) {
                ModelAndView mav = showCreateForm(boardId);
                mav.addObject("error", "Limite WIP atteinte (" + currentStoriesCount + "/" + backlogColumn.getMaxStories() + ")");
                mav.addObject("name", name);
                return mav;
            }
        }

        // Shift existing stories in backlog down by 1 to make room at the top
        repoFactory.getStoryRepo().findAll().stream()
                .filter(s -> s.getBoardId() == boardId && s.getColumnId() == backlogColumnId)
                .forEach(s -> {
                    s.setPosition(s.getPosition() + 1);
                    repoFactory.getStoryRepo().persist(s);
                });

        // Create new story at position 0 (top of backlog)
        Story story = new Story(boardId, name.trim(), backlogColumnId, 0);
        repoFactory.getStoryRepo().persist(story);

        return new ModelAndView("redirect:/boards/" + boardId);
    }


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


    @PostMapping("/{storyId}/delete")
    public ModelAndView deleteStory(@PathVariable("boardId") long boardId,
                                    @PathVariable("storyId") long storyId) {
        repoFactory.getStoryRepo().remove(storyId);
        return new ModelAndView("redirect:/boards/" + boardId);
    }


    @PostMapping("/{storyId}/move")
    public ResponseEntity<String> moveStory(@PathVariable("boardId") long boardId,
                                            @PathVariable("storyId") long storyId,
                                            @RequestParam("columnId") long columnId,
                                            @RequestParam(value = "position", required = false) Integer position) {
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

        long oldColumnId = story.getColumnId();
        int oldPosition = story.getPosition();
        boolean isMovingToDifferentColumn = (oldColumnId != columnId);

        if (isMovingToDifferentColumn) {
            // Moving to another column: place at bottom (highest position + 1)
            int maxPosition = repoFactory.getStoryRepo().findAll().stream()
                    .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnId)
                    .mapToInt(Story::getPosition)
                    .max()
                    .orElse(-1);
            story.setPosition(maxPosition + 1);
            
            // Remove from old column and shift remaining stories up
            repoFactory.getStoryRepo().findAll().stream()
                    .filter(s -> s.getBoardId() == boardId && s.getColumnId() == oldColumnId && s.getPosition() > oldPosition)
                    .forEach(s -> {
                        s.setPosition(s.getPosition() - 1);
                        repoFactory.getStoryRepo().persist(s);
                    });
        } else {
            // Moving within same column: reorder based on position parameter
            if (position != null) {
                int targetPosition = position;
                
                if (targetPosition != oldPosition) {
                    // Shift stories to make room
                    if (targetPosition < oldPosition) {
                        // Moving up: shift stories down
                        repoFactory.getStoryRepo().findAll().stream()
                                .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnId 
                                        && s.getId() != storyId 
                                        && s.getPosition() >= targetPosition && s.getPosition() < oldPosition)
                                .forEach(s -> {
                                    s.setPosition(s.getPosition() + 1);
                                    repoFactory.getStoryRepo().persist(s);
                                });
                    } else {
                        // Moving down: shift stories up
                        repoFactory.getStoryRepo().findAll().stream()
                                .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnId 
                                        && s.getId() != storyId 
                                        && s.getPosition() > oldPosition && s.getPosition() <= targetPosition)
                                .forEach(s -> {
                                    s.setPosition(s.getPosition() - 1);
                                    repoFactory.getStoryRepo().persist(s);
                                });
                    }
                    story.setPosition(targetPosition);
                }
            }
        }

        story.setColumnId(columnId);
        repoFactory.getStoryRepo().persist(story);
        return ResponseEntity.ok("Moved");
    }
}