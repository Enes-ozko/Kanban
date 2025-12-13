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
    public ModelAndView showCreateForm(@PathVariable("boardId") final long boardId) {
        final Board board = repoFactory.getBoardRepo().find(boardId);
        if (board == null) return new ModelAndView("redirect:/boards");

        final ModelAndView mav = new ModelAndView("story-form");
        mav.addObject("board", board);
        mav.addObject("columns", repoFactory.getBoardColumnRepo().findByBoardId(boardId));
        return mav;
    }

    @PostMapping
    public ModelAndView createStory(@PathVariable("boardId") final long boardId,
                                    @RequestParam("name") final String name,
                                    @RequestParam(value = "description", required = false) final String description,
                                    @RequestParam(value = "column", required = false) final Long columnId) {

        final Board board = repoFactory.getBoardRepo().find(boardId);
        if (board == null) return new ModelAndView("redirect:/boards");

        if (name == null || name.isBlank()) {
            final ModelAndView mav = showCreateForm(boardId);
            mav.addObject("error", "Story name is required");
            return mav;
        }


        Collection<BoardColumn> columnsCollection = repoFactory.getBoardColumnRepo().findByBoardId(boardId);
        List<BoardColumn> columns = columnsCollection.stream().collect(Collectors.toList());
        if (columns.isEmpty()) {

            int position = 1;
            for (fr.uha.ensisa.gl.GL2526.Goat.projest.StoryColumn staticColumn : fr.uha.ensisa.gl.GL2526.Goat.projest.StoryColumn.values()) {
                final BoardColumn column = new BoardColumn(boardId, staticColumn.getDisplayName(), position++, 0);
                repoFactory.getBoardColumnRepo().persist(column);
            }
            columnsCollection = repoFactory.getBoardColumnRepo().findByBoardId(boardId);
            columns = columnsCollection.stream().collect(Collectors.toList());
        }

        // --- CORRECTION : backlogColumn NE DOIT PAS être final car il peut être réaffecté ---
        BoardColumn backlogColumn = columns.stream()
                .filter(col -> col.getName().equals("BACKLOG"))
                .findFirst()
                .orElse(null);

        if (backlogColumn == null) {
            // Fallback: if no backlog column found, create one
            backlogColumn = new BoardColumn(boardId, "BACKLOG", 1, 0); // Réaffectation ici
            repoFactory.getBoardColumnRepo().persist(backlogColumn);
        }

        final long backlogColumnId = backlogColumn.getId(); // On rend final l'ID

        if (backlogColumn.getMaxStories() > 0) {
            final long currentStoriesCount = repoFactory.getStoryRepo()
                    .findAll().stream()
                    .filter(s -> s.getBoardId() == boardId && s.getColumnId() == backlogColumnId)
                    .count();

            if (currentStoriesCount >= backlogColumn.getMaxStories()) {
                final ModelAndView mav = showCreateForm(boardId);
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

        final long defaultLaneId = ensureDefaultSwimlaneId(boardId);

        final Story story = new Story(boardId, name.trim(), backlogColumnId, 0);
        story.setSwimlaneId(defaultLaneId);
        story.setDescription(description);
        repoFactory.getStoryRepo().persist(story);

        return new ModelAndView("redirect:/boards/" + boardId);
    }


    @GetMapping("/{storyId}/edit")
    public ModelAndView showEditForm(@PathVariable("boardId") final long boardId,
                                     @PathVariable("storyId") final long storyId)
    {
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
                                    @RequestParam("name") final String name,
                                    @RequestParam(value = "description", required = false) final String description,
                                    @RequestParam(value = "column", required = false) final Long columnId) {

        final Story story = repoFactory.getStoryRepo().find(storyId);
        if (story == null) return new ModelAndView("redirect:/boards/" + boardId);

        if (name == null || name.isBlank()) {
            final ModelAndView mav = showEditForm(boardId, storyId);
            mav.addObject("error", "Story name cannot be empty");
            return mav;
        }

        if (columnId != null && columnId != story.getColumnId()) {
            final BoardColumn targetColumn = repoFactory.getBoardColumnRepo().find(columnId);

            if (targetColumn != null) {
                final long maxWip = targetColumn.getMaxStories(); // maxWip est final ici car il n'est pas réaffecté
                long currentStoriesCount = 0;
                final long targetColIdPrimitive = columnId.longValue();

                if (maxWip > 0 && (targetColumn.getName().endsWith(" - DOING") || targetColumn.getName().endsWith(" - DONE"))) {
                    // Cible : un des éléments d'un groupe splité. On compte le groupe entier.
                    final String baseName = targetColumn.getName().replace(" - DOING", "").replace(" - DONE", "");

                    final BoardColumn columnDoing = repoFactory.getBoardColumnRepo().findByBoardId(boardId).stream()
                            .filter(col -> col.getName().equals(baseName + " - DOING"))
                            .findFirst()
                            .orElse(null);

                    final BoardColumn columnDone = repoFactory.getBoardColumnRepo().findByBoardId(boardId).stream()
                            .filter(col -> col.getName().equals(baseName + " - DONE"))
                            .findFirst()
                            .orElse(null);

                    if (columnDoing != null && columnDone != null) {
                        // Compter toutes les stories dans le groupe (DOING + DONE)
                        final long doingCount = repoFactory.getStoryRepo().findAll().stream()
                                .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnDoing.getId())
                                .count();

                        final long doneCount = repoFactory.getStoryRepo().findAll().stream()
                                .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnDone.getId())
                                .count();

                        currentStoriesCount = doingCount + doneCount;
                    } else {
                        // Fallback: Si un des deux manque, on compte juste dans la colonne cible.
                        currentStoriesCount = repoFactory.getStoryRepo().findAll().stream()
                                .filter(s -> s.getBoardId() == boardId && s.getColumnId() == targetColIdPrimitive)
                                .count();
                    }
                } else if (maxWip > 0) {
                    // Colonne simple (maxWip > 0)
                    currentStoriesCount = repoFactory.getStoryRepo().findAll().stream()
                            .filter(s -> s.getBoardId() == boardId && s.getColumnId() == targetColIdPrimitive)
                            .count();
                }


                // La story est déplacée, on ajoute 1 au compte
                final long finalCount = currentStoriesCount + 1;

                if (maxWip > 0 && finalCount > maxWip) {
                    final ModelAndView mav = showEditForm(boardId, storyId);
                    mav.addObject("error", "Limite WIP atteinte (" + currentStoriesCount + "/" + maxWip + ")");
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
    public ModelAndView deleteStory(@PathVariable("boardId") final long boardId,
                                    @PathVariable("storyId") final long storyId) {
        repoFactory.getStoryRepo().remove(storyId);
        return new ModelAndView("redirect:/boards/" + boardId);
    }


    @PostMapping("/{storyId}/move")
    public ResponseEntity<String> moveStory(@PathVariable("boardId") final long boardId,
                                            @PathVariable("storyId") final long storyId,
                                            @RequestParam("columnId") final long columnId,
                                            @RequestParam(value = "swimlaneId", required = false) final Long swimlaneId,
                                            @RequestParam(value = "position", required = false) final Integer position) {
        final Story story = repoFactory.getStoryRepo().find(storyId);
        final BoardColumn targetColumn = repoFactory.getBoardColumnRepo().find(columnId);

        if (story == null || targetColumn == null) return ResponseEntity.notFound().build();

        final long targetSwimlaneId = (swimlaneId != null) ? swimlaneId : story.getSwimlaneId();

        final long oldColumnId = story.getColumnId();

        BoardColumn columnDoing = null;
        BoardColumn columnDone = null;

        // Début de la vérification WIP
        if (targetColumn.getMaxStories() > 0 || targetColumn.getName().endsWith(" - DOING") || targetColumn.getName().endsWith(" - DONE")) {
            final long maxWip = targetColumn.getMaxStories(); // maxWip est final ici car il n'est pas réaffecté
            long count = 0;

            final boolean isTargetASplitSubColumn = targetColumn.getName().endsWith(" - DOING") || targetColumn.getName().endsWith(" - DONE");


            if (isTargetASplitSubColumn) {
                // Cible : un des éléments d'un groupe splité. On compte le groupe entier.
                final String baseName = targetColumn.getName().replace(" - DOING", "").replace(" - DONE", "");

                // Recherche des colonnes du groupe
                columnDoing = repoFactory.getBoardColumnRepo().findByBoardId(boardId).stream()
                        .filter(col -> col.getName().equals(baseName + " - DOING"))
                        .findFirst()
                        .orElse(null);

                columnDone = repoFactory.getBoardColumnRepo().findByBoardId(boardId).stream()
                        .filter(col -> col.getName().equals(baseName + " - DONE"))
                        .findFirst()
                        .orElse(null);

                // Redéclarer final pour les lambdas après les affectations (car ils ne sont pas effectively final ici)
                final BoardColumn finalColumnDoing = columnDoing;
                final BoardColumn finalColumnDone = columnDone;


                if (maxWip > 0 && finalColumnDoing != null && finalColumnDone != null) {
                    // Compter les stories dans le DOING et le DONE interne, pour la swimlane cible
                    final long storiesInDoing = repoFactory.getStoryRepo().findAll().stream()
                            .filter(s -> s.getBoardId() == boardId && s.getColumnId() == finalColumnDoing.getId() && s.getSwimlaneId() == targetSwimlaneId)
                            .count();

                    final long storiesInDone = repoFactory.getStoryRepo().findAll().stream()
                            .filter(s -> s.getBoardId() == boardId && s.getColumnId() == finalColumnDone.getId() && s.getSwimlaneId() == targetSwimlaneId)
                            .count();

                    count = storiesInDoing + storiesInDone;
                } else {
                    count = 0;
                }

            } else {
                // Colonne simple (non splitée)
                count = repoFactory.getStoryRepo().findAll().stream()
                        .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnId && s.getSwimlaneId() == targetSwimlaneId)
                        .count();
            }

            // --- CORRECTION CRITIQUE DU COMPTEUR +1 ---
            final BoardColumn finalColumnDoing = columnDoing;
            final BoardColumn finalColumnDone = columnDone;

            final boolean isMovingToDifferentCell = (oldColumnId != columnId || story.getSwimlaneId() != targetSwimlaneId);

            if (isMovingToDifferentCell) {

                // Cas 1: Mouvement à l'intérieur du MÊME groupe splité (DOING <-> DONE)
                boolean isMovingWithinSameGroup = (finalColumnDoing != null && finalColumnDone != null) &&
                        (oldColumnId == finalColumnDoing.getId() || oldColumnId == finalColumnDone.getId()) &&
                        (columnId == finalColumnDoing.getId() || columnId == finalColumnDone.getId()) &&
                        (story.getSwimlaneId() == targetSwimlaneId); // Maintien de la swimlane

                if (!isMovingWithinSameGroup) {
                    // Cas 2: Arrivée d'une story depuis l'extérieur (BACKLOG -> DOING) ou changement de swimlane
                    count++;
                }
            }
            // --- FIN CORRECTION CRITIQUE ---


            if (maxWip > 0 && count > maxWip) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Column is full");
            }
        }
        // Fin de la vérification WIP


        final long oldSwimlaneId = story.getSwimlaneId();
        final int oldPosition = story.getPosition();
        final boolean isMovingToDifferentCell = (oldColumnId != columnId || oldSwimlaneId != targetSwimlaneId);

        if (isMovingToDifferentCell) {
            // Logique de déplacement vers une NOUVELLE cellule (colonne ou swimlane)
            final int maxPosition = repoFactory.getStoryRepo().findAll().stream()
                    .filter(s -> s.getBoardId() == boardId && s.getColumnId() == columnId && s.getSwimlaneId() == targetSwimlaneId)
                    .mapToInt(Story::getPosition)
                    .max()
                    .orElse(-1);
            story.setPosition(maxPosition + 1);

            // Décalage des stories dans l'ancienne colonne/swimlane
            repoFactory.getStoryRepo().findAll().stream()
                    .filter(s -> s.getBoardId() == boardId && s.getColumnId() == oldColumnId
                            && s.getSwimlaneId() == oldSwimlaneId && s.getPosition() > oldPosition)
                    .forEach(s -> {
                        s.setPosition(s.getPosition() - 1);
                        repoFactory.getStoryRepo().persist(s);
                    });
        } else {
            // Logique de réorganisation interne (même cellule)
            if (position != null) {
                final int targetPosition = position;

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
    private long ensureDefaultSwimlaneId(final long boardId) {
        final List<Swimlane> lanes = repoFactory.getSwimlaneRepo()
                .findByBoardId(boardId)
                .stream()
                .collect(Collectors.toList());
        if (!lanes.isEmpty()) {
            return lanes.get(0).getId();
        }
        final Swimlane defaultLane = new Swimlane(boardId, "Default", 1);
        repoFactory.getSwimlaneRepo().persist(defaultLane);
        return defaultLane.getId();
    }
}