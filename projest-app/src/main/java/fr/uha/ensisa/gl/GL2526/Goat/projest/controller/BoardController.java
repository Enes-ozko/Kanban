package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.StoryColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;

@Controller
@RequestMapping("/boards")
public class BoardController {

    @Autowired
    private RepoFactory repoFactory;

    @GetMapping
    public ModelAndView list() {
        ModelAndView modelAndView = new ModelAndView("boards");
        modelAndView.addObject("boards", repoFactory.getBoardRepo()
                .findAll()
                .stream()
                .collect(Collectors.toList()));
        return modelAndView;
    }

    @PostMapping
    public String create(@RequestParam("name") String name,
            @RequestParam(value = "description", required = false) String description) {

        if (name == null || name.isBlank()) {
            return "redirect:/boards";
        }

        Board board = new Board(name.trim(), description == null ? null : description.trim());
        repoFactory.getBoardRepo().persist(board);
        seedDemoStories(board.getId());

        return "redirect:/boards";
    }

    @GetMapping("/{id}")
    public ModelAndView view(@PathVariable("id") long id) {
        Board board = repoFactory.getBoardRepo().find(id);
        if (board == null) {
            return new ModelAndView("redirect:/boards");
        }
        seedDemoStories(id);

        ModelAndView modelAndView = new ModelAndView("board");
        modelAndView.addObject("board", board);
        List<Story> stories = repoFactory.getStoryRepo()
                .findByBoard(id)
                .stream()
                .collect(Collectors.toList());
        Map<StoryColumn, List<Story>> storiesByColumn = Arrays.stream(StoryColumn.values())
                .collect(Collectors.toMap(column -> column,
                        column -> stories.stream()
                                .filter(story -> story.getColumn() == column)
                                .collect(Collectors.toList()),
                        (a, b) -> a,
                        LinkedHashMap::new));
        modelAndView.addObject("columnEntries", storiesByColumn.entrySet());
        return modelAndView;
    }

    @PostMapping("/{boardId}/stories/{storyId}/move")
    @ResponseBody
    public ResponseEntity<?> moveStory(@PathVariable("boardId") long boardId,
            @PathVariable("storyId") long storyId,
            @RequestParam("column") String column) {

        Story story = repoFactory.getStoryRepo().find(storyId);
        if (story == null || story.getBoardId() != boardId) {
            return ResponseEntity.notFound().build();
        }

        StoryColumn targetColumn;
        try {
            targetColumn = StoryColumn.valueOf(column);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body("Unknown column: " + column);
        }

        story.setColumn(targetColumn);
        repoFactory.getStoryRepo().persist(story);
        return ResponseEntity.ok().build();
    }

    private void seedDemoStories(long boardId) {
        StoryRepo storyRepo = repoFactory.getStoryRepo();
        if (!storyRepo.findByBoard(boardId).isEmpty()) {
            return;
        }
        List<Story> demoStories = List.of(
                new Story(boardId, "Registration flow broken"),
                new Story(boardId, "Payment retries fail intermittently"),
                new Story(boardId, "Update avatar API too slow"));
        demoStories.forEach(storyRepo::persist);
    }
}

