package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Collection;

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
import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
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

        createDefaultColumnsIfEmpty(board.getId());
        seedDemoStories(board.getId());

        return "redirect:/boards";
    }

    @GetMapping("/{id}")
    public ModelAndView view(@PathVariable("id") long id) {
        Board board = repoFactory.getBoardRepo().find(id);
        if (board == null) {
            return new ModelAndView("redirect:/boards");
        }

        List<BoardColumn> dynamicColumns = createDefaultColumnsIfEmpty(id);
        seedDemoStories(id);

        List<Story> stories = repoFactory.getStoryRepo()
                .findByBoard(id)
                .stream()
                .collect(Collectors.toList());

        Map<BoardColumn, List<Story>> storiesByColumn = dynamicColumns.stream()
                .collect(Collectors.toMap(column -> column,
                        column -> stories.stream()
                                .filter(story -> story.getColumnId() == column.getId())
                                .collect(Collectors.toList()),
                        (a, b) -> a,
                        LinkedHashMap::new));

        ModelAndView modelAndView = new ModelAndView("board");
        modelAndView.addObject("board", board);
        modelAndView.addObject("columnEntries", storiesByColumn.entrySet());
        modelAndView.addObject("allBoardColumns", dynamicColumns);

        return modelAndView;
    }

    @PostMapping("/{boardId}/stories/{storyId}/move")
    @ResponseBody
    public ResponseEntity<?> moveStory(@PathVariable("boardId") long boardId,
                                       @PathVariable("storyId") long storyId,
                                       @RequestParam("columnId") long columnId) {

        Story story = repoFactory.getStoryRepo().find(storyId);
        if (story == null || story.getBoardId() != boardId) {
            return ResponseEntity.notFound().build();
        }

        BoardColumn targetColumn = repoFactory.getBoardColumnRepo().find(columnId);
        if (targetColumn == null || targetColumn.getBoardId() != boardId) {
            return ResponseEntity.badRequest().body("Unknown column: " + columnId);
        }

        story.setColumnId(columnId);
        repoFactory.getStoryRepo().persist(story);

        return ResponseEntity.ok().build();
    }

    private List<BoardColumn> createDefaultColumnsIfEmpty(long boardId) {
        List<BoardColumn> columns = (List<BoardColumn>) repoFactory.getBoardColumnRepo().findByBoardId(boardId);
        if (!columns.isEmpty()) return columns;

        int position = 1;
        for (StoryColumn staticColumn : StoryColumn.values()) {
            BoardColumn column = new BoardColumn(boardId, staticColumn.getDisplayName(), position++);
            repoFactory.getBoardColumnRepo().persist(column);
        }
        return (List<BoardColumn>) repoFactory.getBoardColumnRepo().findByBoardId(boardId);
    }

    private void seedDemoStories(long boardId) {
        StoryRepo storyRepo = repoFactory.getStoryRepo();
        if (!storyRepo.findByBoard(boardId).isEmpty()) return;

        List<BoardColumn> columns = (List<BoardColumn>) repoFactory.getBoardColumnRepo().findByBoardId(boardId);
        if (columns.isEmpty()) return;

        long firstColumnId = columns.get(0).getId();
        List<Story> demoStories = List.of(
                new Story(boardId, "Registration flow broken", firstColumnId),
                new Story(boardId, "Payment retries fail intermittently", firstColumnId),
                new Story(boardId, "Update avatar API too slow", firstColumnId)
        );
        demoStories.forEach(storyRepo::persist);
    }
}
