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
import fr.uha.ensisa.gl.GL2526.Goat.projest.Swimlane;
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
                                    @RequestParam(value = "description", required = false) String description,
                                    @RequestParam(value = "column", required = false) Long columnId) { // CORRIGÉ: Long objet

        Board board = repoFactory.getBoardRepo().find(boardId);
        if (board == null) return new ModelAndView("redirect:/boards");

        if (name == null || name.isBlank()) {
            ModelAndView mav = showCreateForm(boardId);
            mav.addObject("error", "Story name is required");
            return mav;
        }


        Collection<BoardColumn> columnsCollection = repoFactory.getBoardColumnRepo().findByBoardId(boardId);
        List<BoardColumn> columns = columnsCollection.stream().collect(Collectors.toList());
        if (columns.isEmpty()) {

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


        repoFactory.getStoryRepo().findAll().stream()
                .filter(s -> s.getBoardId() == boardId && s.getColumnId() == backlogColumnId)
                .forEach(s -> {
                    s.setPosition(s.getPosition() + 1);
                    repoFactory.getStoryRepo().persist(s);
                });

        long defaultLaneId = ensureDefaultSwimlaneId(boardId);

        Story story = new Story(boardId, name.trim(), backlogColumnId, 0);
        story.setSwimlaneId(defaultLaneId);
        story.setDescription(description);
        repoFactory.getStoryRepo().persist(story);

        return new ModelAndView("redirect:/boards/" + boardId);
    }


    @GetMapping("/{storyId}/edit")
    public ModelAndView showEditForm(@PathVariable("boardId") long boardId,
                                     @PathVariable("storyId") long storyId)
    {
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
                                    @RequestParam(value = "description", required = false) String description,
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
        story.setDescription(description);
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
                                            @RequestParam(value = "swimlaneId", required = false) Long swimlaneId,
                                            @RequestParam(value = "position", required = false) Integer position) {
        Story story = repoFactory.getStoryRepo().find(storyId);
        BoardColumn targetColumn = repoFactory.getBoardColumnRepo().find(columnId);

        if (story == null || targetColumn == null) return ResponseEntity.notFound().build();

        long targetSwimlaneId = (swimlaneId != null) ? swimlaneId : story.getSwimlaneId();

        if (targetColumn.getMaxStories() > 0 && (story.getColumnId() != columnId || story.getSwimlaneId() != targetSwimlaneId)) {
            long count = repoFactory.getStoryRepo().findAll().stream()
                    .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnId && s.getSwimlaneId() == targetSwimlaneId)
                    .count();
            if (count >= targetColumn.getMaxStories()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Column is full");
            }
        }

        long oldColumnId = story.getColumnId();
        long oldSwimlaneId = story.getSwimlaneId();
        int oldPosition = story.getPosition();
        boolean isMovingToDifferentCell = (oldColumnId != columnId || oldSwimlaneId != targetSwimlaneId);

        if (isMovingToDifferentCell) {
            int maxPosition = repoFactory.getStoryRepo().findAll().stream()
                    .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnId && s.getSwimlaneId() == targetSwimlaneId)
                    .mapToInt(Story::getPosition)
                    .max()
                    .orElse(-1);
            story.setPosition(maxPosition + 1);

            repoFactory.getStoryRepo().findAll().stream()
                    .filter(s -> s.getBoardId() == boardId && s.getColumnId() == oldColumnId 
                            && s.getSwimlaneId() == oldSwimlaneId && s.getPosition() > oldPosition)
                    .forEach(s -> {
                        s.setPosition(s.getPosition() - 1);
                        repoFactory.getStoryRepo().persist(s);
                    });
        } else {
            if (position != null) {
                int targetPosition = position;
                
                if (targetPosition != oldPosition) {
                    if (targetPosition < oldPosition) {
                        repoFactory.getStoryRepo().findAll().stream()
                                .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnId 
                                        && s.getSwimlaneId() == targetSwimlaneId
                                        && s.getId() != storyId 
                                        && s.getPosition() >= targetPosition && s.getPosition() < oldPosition)
                                .forEach(s -> {
                                    s.setPosition(s.getPosition() + 1);
                                    repoFactory.getStoryRepo().persist(s);
                                });
                    } else {
                        repoFactory.getStoryRepo().findAll().stream()
                                .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnId 
                                        && s.getSwimlaneId() == targetSwimlaneId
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
        if (swimlaneId != null) {
            story.setSwimlaneId(targetSwimlaneId);
        }
        repoFactory.getStoryRepo().persist(story);
        return ResponseEntity.ok("Moved");
    }

    /**
     * Returns an existing swimlane for the board or creates a default one.
     */
    private long ensureDefaultSwimlaneId(long boardId) {
        List<Swimlane> lanes = repoFactory.getSwimlaneRepo()
                .findByBoardId(boardId)
                .stream()
                .collect(Collectors.toList());
        if (!lanes.isEmpty()) {
            return lanes.get(0).getId();
        }
        Swimlane defaultLane = new Swimlane(boardId, "Default", 1);
        repoFactory.getSwimlaneRepo().persist(defaultLane);
        return defaultLane.getId();
    }
}