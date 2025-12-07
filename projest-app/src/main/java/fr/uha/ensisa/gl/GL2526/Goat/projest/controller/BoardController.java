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

        return "redirect:/boards";
    }

    @GetMapping("/{id}")
    public ModelAndView view(@PathVariable("id") long id) {
        Board board = repoFactory.getBoardRepo().find(id);
        if (board == null) {
            return new ModelAndView("redirect:/boards");
        }

        List<BoardColumn> dynamicColumns = createDefaultColumnsIfEmpty(id);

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
    // 1. Afficher le formulaire d'édition
    @GetMapping("/{storyId}/edit")
    public ModelAndView showEditForm(@PathVariable("boardId") long boardId,
                                     @PathVariable("storyId") long storyId) {
        Board board = repoFactory.getBoardRepo().find(boardId);
        Story story = repoFactory.getStoryRepo().find(storyId);

        if (board == null || story == null) {
            return new ModelAndView("redirect:/boards/" + boardId);
        }

        // On réutilise la vue "story-form" (ou une nouvelle vue "story-edit" si vous préférez)
        ModelAndView mav = new ModelAndView("story-form");
        mav.addObject("board", board);
        mav.addObject("story", story); // L'objet story existant pour pré-remplir les champs
        mav.addObject("columns", repoFactory.getBoardColumnRepo().findByBoardId(boardId));
        return mav;
    }

    // 2. Traiter la modification (Update)
    @PostMapping("/{storyId}/edit")
    public ModelAndView updateStory(@PathVariable("boardId") long boardId,
                                    @PathVariable("storyId") long storyId,
                                    @RequestParam("name") String name,
                                    @RequestParam(value = "column", required = false) Long columnId) {

        Story story = repoFactory.getStoryRepo().find(storyId);
        if (story == null) return new ModelAndView("redirect:/boards/" + boardId);

        // Validation du nom vide
        if (name == null || name.isBlank()) {
            ModelAndView mav = showEditForm(boardId, storyId);
            mav.addObject("error", "Story name cannot be empty");
            return mav;
        }

        // Logique de changement de colonne avec vérification de la limite WIP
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

        // Mise à jour des données
        story.setName(name.trim());
        repoFactory.getStoryRepo().persist(story); // persist met à jour car l'ID existe déjà

        return new ModelAndView("redirect:/boards/" + boardId);
    }

    // 3. Supprimer la story (Delete)
    @PostMapping("/{storyId}/delete")
    public ModelAndView deleteStory(@PathVariable("boardId") long boardId,
                                    @PathVariable("storyId") long storyId) {

        // On appelle simplement la méthode remove déjà existante dans le repo
        repoFactory.getStoryRepo().remove(storyId);

        return new ModelAndView("redirect:/boards/" + boardId);
    }



    private List<BoardColumn> createDefaultColumnsIfEmpty(long boardId) {
        List<BoardColumn> columns = (List<BoardColumn>) repoFactory.getBoardColumnRepo().findByBoardId(boardId);
        if (!columns.isEmpty()) return columns;

        int position = 1;
        for (StoryColumn staticColumn : StoryColumn.values()) {
            BoardColumn column = new BoardColumn(boardId, staticColumn.getDisplayName(), position++, 0);
            repoFactory.getBoardColumnRepo().persist(column);
        }
        return (List<BoardColumn>) repoFactory.getBoardColumnRepo().findByBoardId(boardId);
    }
}