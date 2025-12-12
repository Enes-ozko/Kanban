package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.StoryColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Swimlane;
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

        return "redirect:/boards";
    }

    @GetMapping("/{id}")
    public ModelAndView view(@PathVariable("id") long id) {
        Board board = repoFactory.getBoardRepo().find(id);
        if (board == null) {
            return new ModelAndView("redirect:/boards");
        }

        List<BoardColumn> dynamicColumns = createDefaultColumnsIfEmpty(id);

        List<Swimlane> swimlanes = repoFactory.getSwimlaneRepo()
                .findByBoardId(id)
                .stream()
                .collect(Collectors.toList());
        if (swimlanes.isEmpty()) {
            Swimlane defaultLane = new Swimlane(id, "Default", 1);
            repoFactory.getSwimlaneRepo().persist(defaultLane);
            swimlanes = repoFactory.getSwimlaneRepo().findByBoardId(id)
                    .stream()
                    .collect(Collectors.toList());
        }

        final long defaultLaneId = swimlanes.get(0).getId();

        List<Story> stories = repoFactory.getStoryRepo()
                .findByBoard(id)
                .stream()
                .peek(story -> {
                    if (story.getSwimlaneId() == 0) {
                        story.setSwimlaneId(defaultLaneId);
                        repoFactory.getStoryRepo().persist(story);
                    }
                })
                .collect(Collectors.toList());

        // Organize stories by swimlane and column for easier template rendering
        Map<Swimlane, Map<BoardColumn, List<Story>>> storiesBySwimlaneAndColumn = new LinkedHashMap<>();
        for (Swimlane swimlane : swimlanes) {
            Map<BoardColumn, List<Story>> storiesByColumn = dynamicColumns.stream()
                    .collect(Collectors.toMap(
                            column -> column,
                            column -> stories.stream()
                                    .filter(story -> story.getSwimlaneId() == swimlane.getId() 
                                            && story.getColumnId() == column.getId())
                                    .sorted((s1, s2) -> Integer.compare(s1.getPosition(), s2.getPosition()))
                                    .collect(Collectors.toList()),
                            (a, b) -> a,
                            LinkedHashMap::new));
            storiesBySwimlaneAndColumn.put(swimlane, storiesByColumn);
        }

        ModelAndView modelAndView = new ModelAndView("board");
        modelAndView.addObject("board", board);
        modelAndView.addObject("allBoardColumns", dynamicColumns);
        modelAndView.addObject("swimlanes", swimlanes);
        modelAndView.addObject("storiesBySwimlaneAndColumn", storiesBySwimlaneAndColumn);
        modelAndView.addObject("stories", stories);

        return modelAndView;
    }

    // Dans BoardController.java, méthode createDefaultColumnsIfEmpty
    private List<BoardColumn> createDefaultColumnsIfEmpty(long boardId) {
        List<BoardColumn> columns = (List<BoardColumn>) repoFactory.getBoardColumnRepo().findByBoardId(boardId);
        if (!columns.isEmpty()) return columns;

        int position = 1;
        for (StoryColumn staticColumn : StoryColumn.values()) {

            // NOUVEAU: Définir maxStories à 0 pour les colonnes par défaut (Problème 2)
            int defaultMaxStories = 0; // WIP illimité par défaut

            // Vous pouvez ajouter une logique si d'autres colonnes par défaut doivent avoir une limite,
            // mais pour BACKLOG et DONE, on s'assure qu'elle est à 0.

            BoardColumn column = new BoardColumn(boardId, staticColumn.getDisplayName(), position++, defaultMaxStories);
            repoFactory.getBoardColumnRepo().persist(column);
        }
        return (List<BoardColumn>) repoFactory.getBoardColumnRepo().findByBoardId(boardId);
    }
}