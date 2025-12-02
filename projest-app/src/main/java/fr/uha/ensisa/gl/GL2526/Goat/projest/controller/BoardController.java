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
import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn; // NOUVEAU
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.StoryColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;

@Controller
@RequestMapping("/boards")
public class BoardController {

    @Autowired
    private RepoFactory repoFactory;

    // --- (méthodes list et create Board sont inchangées) ---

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

        // CRITIQUE : Créer les colonnes par défaut immédiatement après la création du Board
        createDefaultColumnsIfEmpty(board.getId());
        seedDemoStories(board.getId());

        return "redirect:/boards";
    }

    // ------------------------------------------------------------
    // METHODE VIEW MODIFIÉE POUR INCLURE LES COLONNES DYNAMIQUES
    // ------------------------------------------------------------
    @GetMapping("/{id}")
    public ModelAndView view(@PathVariable("id") long id) {
        Board board = repoFactory.getBoardRepo().find(id);
        if (board == null) {
            return new ModelAndView("redirect:/boards");
        }

        // 1. Assure que les colonnes par défaut sont créées (et les récupère)
        List<BoardColumn> dynamicColumns = createDefaultColumnsIfEmpty(id);
        seedDemoStories(id);

        ModelAndView modelAndView = new ModelAndView("board");
        modelAndView.addObject("board", board);

        // 2. Le code de votre ami pour les stories utilise StoryColumn.values() :
        List<Story> stories = repoFactory.getStoryRepo()
                .findByBoard(id)
                .stream()
                .collect(Collectors.toList());

        // NOTE: Cette Map utilise StoryColumn comme clé pour rester compatible avec la logique de votre ami
        Map<StoryColumn, List<Story>> storiesByColumn = Arrays.stream(StoryColumn.values())
                .collect(Collectors.toMap(column -> column,
                        column -> stories.stream()
                                .filter(story -> story.getColumn() == column)
                                .collect(Collectors.toList()),
                        (a, b) -> a,
                        LinkedHashMap::new));

        // CRITIQUE : Cette variable est toujours nécessaire pour les scripts existants de votre ami
        modelAndView.addObject("columnEntries", storiesByColumn.entrySet());

        // NOUVEAU : On passe la liste complète des colonnes dynamiques à la vue pour l'itération
        modelAndView.addObject("allBoardColumns", dynamicColumns);

        return modelAndView;
    }

    // --- (moveStory() est inchangée) ---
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

    // --- NOUVELLE MÉTHODE POUR CRÉER LES COLONNES PAR DÉFAUT ---
    private List<BoardColumn> createDefaultColumnsIfEmpty(long boardId) {
        List<BoardColumn> columns = (List<BoardColumn>) repoFactory.getBoardColumnRepo().findByBoardId(boardId);

        if (!columns.isEmpty()) {
            return columns;
        }

        // CRÉATION DES 3 COLONNES STATIQUES EN TANT QU'ENTITÉS DYNAMIQUES
        int position = 1;
        for (StoryColumn staticColumn : StoryColumn.values()) {
            // Utilise le DisplayName (ex: "To do") comme nom pour la colonne dynamique
            BoardColumn column = new BoardColumn(boardId, staticColumn.getDisplayName(), position++);
            repoFactory.getBoardColumnRepo().persist(column);
        }

        return (List<BoardColumn>) repoFactory.getBoardColumnRepo().findByBoardId(boardId);
    }

    // --- seedDemoStories() est mise à jour pour la compatibilité StoryColumn ---
    private void seedDemoStories(long boardId) {
        StoryRepo storyRepo = repoFactory.getStoryRepo();
        if (!storyRepo.findByBoard(boardId).isEmpty()) {
            return;
        }
        List<Story> demoStories = List.of(
                new Story(boardId, "Registration flow broken", StoryColumn.BACKLOG),
                new Story(boardId, "Payment retries fail intermittently", StoryColumn.BACKLOG),
                new Story(boardId, "Update avatar API too slow", StoryColumn.BACKLOG));
        demoStories.forEach(storyRepo::persist);
    }
}