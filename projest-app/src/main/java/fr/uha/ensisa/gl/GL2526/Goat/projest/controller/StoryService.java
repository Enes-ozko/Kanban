package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Swimlane;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class StoryService {

    @Autowired
    private RepoFactory repoFactory;

    public Story createStory(long boardId, String name, String description) throws IllegalStateException {
        Board board = repoFactory.getBoardRepo().find(boardId);
        if (board == null) throw new IllegalArgumentException("Board not found");

        ensureColumnsExist(boardId);
        BoardColumn backlogColumn = ensureBacklogColumnExists(boardId);
        checkBacklogWipLimit(boardId, backlogColumn);
        shiftStoriesDownInColumn(boardId, backlogColumn.getId());

        final long defaultLaneId = ensureDefaultSwimlaneId(boardId);
        final Story story = new Story(boardId, name.trim(), backlogColumn.getId(), 0);
        story.setSwimlaneId(defaultLaneId);
        story.setDescription(description);
        repoFactory.getStoryRepo().persist(story);

        return story;
    }

    public void updateStory(long storyId, String name, String description, Long columnId) throws IllegalStateException {
        final Story story = repoFactory.getStoryRepo().find(storyId);
        if (story == null) throw new IllegalArgumentException("Story not found");

        if (columnId != null) {
            if (columnId != story.getColumnId()) {
                checkWipLimitForMove(story.getBoardId(), columnId, story.getColumnId(), story.getSwimlaneId(), story.getSwimlaneId());
                story.setColumnId(columnId);
            }
        }

        story.setName(name.trim());
        story.setDescription(description);
        repoFactory.getStoryRepo().persist(story);
    }

    public void deleteStory(long storyId) {
        repoFactory.getStoryRepo().remove(storyId);
    }

    public void moveStory(long storyId, long targetColumnId, Long swimlaneId, Integer position) throws IllegalStateException {
        final Story story = repoFactory.getStoryRepo().find(storyId);
        final BoardColumn targetColumn = repoFactory.getBoardColumnRepo().find(targetColumnId);

        if (story == null) throw new IllegalArgumentException("Story not found");
        if (targetColumn == null) throw new IllegalArgumentException("Column not found");

        final long targetSwimlaneId = (swimlaneId != null) ? swimlaneId : story.getSwimlaneId();
        final long oldColumnId = story.getColumnId();
        final long boardId = story.getBoardId();
        final long oldSwimlaneId = story.getSwimlaneId();

        checkWipLimitForMove(boardId, targetColumnId, oldColumnId, oldSwimlaneId, targetSwimlaneId);

        final int oldPosition = story.getPosition();

        boolean isMovingToDifferentCell = false;
        if (oldColumnId != targetColumnId) {
            isMovingToDifferentCell = true;
        } else if (oldSwimlaneId != targetSwimlaneId) {
            isMovingToDifferentCell = true;
        }

        if (isMovingToDifferentCell) {
            handleMoveToNewCell(boardId, targetColumnId, targetSwimlaneId, oldColumnId, oldSwimlaneId, oldPosition, story);
        } else {
            handleReorderInSameCell(boardId, targetColumnId, targetSwimlaneId, oldPosition, position, story, storyId);
        }

        story.setColumnId(targetColumnId);
        if (swimlaneId != null) story.setSwimlaneId(targetSwimlaneId);
        repoFactory.getStoryRepo().persist(story);
    }


    private void ensureColumnsExist(long boardId) {
        Collection<BoardColumn> columnsCollection = repoFactory.getBoardColumnRepo().findByBoardId(boardId);
        if (columnsCollection.isEmpty()) {
            int position = 1;
            for (fr.uha.ensisa.gl.GL2526.Goat.projest.StoryColumn staticColumn : fr.uha.ensisa.gl.GL2526.Goat.projest.StoryColumn.values()) {
                final BoardColumn column = new BoardColumn(boardId, staticColumn.getDisplayName(), position++, 0);
                repoFactory.getBoardColumnRepo().persist(column);
            }
        }
    }

    private BoardColumn ensureBacklogColumnExists(long boardId) {
        Collection<BoardColumn> cols = repoFactory.getBoardColumnRepo().findByBoardId(boardId);
        for (BoardColumn col : cols) {
            if ("BACKLOG".equals(col.getName())) {
                return col;
            }
        }
        BoardColumn newBacklog = new BoardColumn(boardId, "BACKLOG", 1, 0);
        repoFactory.getBoardColumnRepo().persist(newBacklog);
        return newBacklog;
    }

    private void checkBacklogWipLimit(long boardId, BoardColumn backlogColumn) {
        if (backlogColumn.getMaxStories() <= 0) {
            return;
        }
        long currentStoriesCount = countStoriesInColumn(boardId, backlogColumn.getId());
        if (currentStoriesCount >= backlogColumn.getMaxStories()) {
            throw new IllegalStateException("Limite WIP atteinte (" + currentStoriesCount + "/" + backlogColumn.getMaxStories() + ")");
        }
    }

    private void shiftStoriesDownInColumn(long boardId, long columnId) {
        Collection<Story> allStories = repoFactory.getStoryRepo().findAll();
        for (Story s : allStories) {
            if (s.getBoardId() != boardId) continue;
            if (s.getColumnId() != columnId) continue;

            s.setPosition(s.getPosition() + 1);
            repoFactory.getStoryRepo().persist(s);
        }
    }

    // Dans StoryService.java

    // ... (Le début du fichier reste identique)

    private void checkWipLimitForMove(long boardId, long targetColumnId, long oldColumnId, long oldSwimlaneId, long targetSwimlaneId) {
        BoardColumn targetColumn = repoFactory.getBoardColumnRepo().find(targetColumnId);

        if (targetColumn.getMaxStories() <= 0) {
            return;
        }

        boolean isDoOrDone = false;
        if (targetColumn.getName().endsWith(" - DOING")) {
            isDoOrDone = true;
        } else if (targetColumn.getName().endsWith(" - DONE")) {
            isDoOrDone = true;
        }

        long count;
        if (isDoOrDone) {
            // MODIFICATION : On ne passe plus targetSwimlaneId, on compte globalement
            count = countSplitColumnStories(boardId, targetColumn);
        } else {
            // MODIFICATION : On utilise countStoriesInColumn (global) au lieu de countStoriesInColumnAndSwimlane
            count = countStoriesInColumn(boardId, targetColumnId);
        }

        boolean isComingFromOutside = true;

        if (oldColumnId == targetColumnId) {
            // MODIFICATION : Si on est dans la même colonne, peu importe la swimlane, on n'est pas "nouveau"
            isComingFromOutside = false;
        }

        if (isComingFromOutside) {
            // MODIFICATION : On ne vérifie plus la swimlane à l'intérieur de cette méthode
            if (isMovingWithinSameSplitGroup(boardId, targetColumn, oldColumnId, oldSwimlaneId, targetSwimlaneId)) {
                isComingFromOutside = false;
            }
        }

        if (isComingFromOutside) {
            count++;
        }

        if (count > targetColumn.getMaxStories()) {
            throw new IllegalStateException("Limite WIP atteinte (Column is full)");
        }
    }

    // MODIFICATION : Signature changée (suppression de targetSwimlaneId)
    private long countSplitColumnStories(long boardId, BoardColumn targetColumn) {
        final String baseName = targetColumn.getName().replace(" - DOING", "").replace(" - DONE", "");
        BoardColumn columnDoing = findColumnByName(boardId, baseName + " - DOING");
        BoardColumn columnDone = findColumnByName(boardId, baseName + " - DONE");

        long count = 0;
        if (columnDoing != null) {
            // MODIFICATION : Utilisation de countStoriesInColumn
            count += countStoriesInColumn(boardId, columnDoing.getId());
        }
        if (columnDone != null) {
            // MODIFICATION : Utilisation de countStoriesInColumn
            count += countStoriesInColumn(boardId, columnDone.getId());
        }
        return count;
    }

    private boolean isMovingWithinSameSplitGroup(long boardId, BoardColumn targetColumn, long oldColumnId, long oldSwimlaneId, long targetSwimlaneId) {
        // MODIFICATION : On a supprimé la ligne : if (oldSwimlaneId != targetSwimlaneId) return false;
        // Car si la limite est globale, passer de "Doing (Lane A)" à "Done (Lane B)" reste dans le même groupe de limite.

        boolean isDoing = targetColumn.getName().endsWith(" - DOING");
        boolean isDone = targetColumn.getName().endsWith(" - DONE");
        if (!isDoing && !isDone) return false;

        final String baseName = targetColumn.getName().replace(" - DOING", "").replace(" - DONE", "");
        BoardColumn columnDoing = findColumnByName(boardId, baseName + " - DOING");
        BoardColumn columnDone = findColumnByName(boardId, baseName + " - DONE");

        if (columnDoing == null || columnDone == null) return false;

        return (oldColumnId == columnDoing.getId()) || (oldColumnId == columnDone.getId());
    }

    // ... (Le reste du fichier reste identique)

    // Dans StoryService.java

    private void handleMoveToNewCell(long boardId, long targetColumnId, long targetSwimlaneId,
                                     long oldColumnId, long oldSwimlaneId, int oldPosition, Story story) {

        // --- BLOC 1 : Calcul de la position max (Lecture seule) ---
        int maxPosition = -1;
        Collection<Story> allStories = repoFactory.getStoryRepo().findAll();

        for (Story s : allStories) {
            if (s.getBoardId() != boardId) continue;
            if (s.getColumnId() != targetColumnId) continue;
            if (s.getSwimlaneId() != targetSwimlaneId) continue;

            if (s.getPosition() > maxPosition) {
                maxPosition = s.getPosition();
            }
        }
        // IMPORTANT : On stocke le résultat dans une variable temporaire,
        // on ne touche PAS encore à la story.
        int finalNewPosition = maxPosition + 1;

        // --- BLOC 2 : Décalage de l'ancienne colonne ---
        for (Story s : allStories) {
            if (s.getBoardId() != boardId) continue;
            if (s.getColumnId() != oldColumnId) continue;
            if (s.getSwimlaneId() != oldSwimlaneId) continue;

            // Comme la story a encore sa position d'origine (oldPosition),
            // la condition (oldPosition > oldPosition) sera fausse pour elle.
            // Elle est donc protégée du décalage.
            if (s.getPosition() > oldPosition) {
                s.setPosition(s.getPosition() - 1);
                repoFactory.getStoryRepo().persist(s);
            }
        }

        // --- BLOC 3 : Application finale ---
        // Maintenant que le nettoyage est fait, on peut mettre à jour la story.
        story.setPosition(finalNewPosition);
    }

    private void handleReorderInSameCell(long boardId, long columnId, long swimlaneId,
                                         int oldPosition, Integer newPositionReq, Story story, long storyId) {
        if (newPositionReq == null || newPositionReq == oldPosition) return;

        final int targetPosition = newPositionReq;
        Collection<Story> allStories = repoFactory.getStoryRepo().findAll();

        for (Story s : allStories) {
            if (s.getBoardId() != boardId || s.getColumnId() != columnId ||
                    s.getSwimlaneId() != swimlaneId || s.getId() == storyId) continue;

            if (targetPosition < oldPosition) {
                // Montée : on décale vers le bas les items entre target et old (exclus)
                if (s.getPosition() >= targetPosition && s.getPosition() < oldPosition) {
                    s.setPosition(s.getPosition() + 1);
                    repoFactory.getStoryRepo().persist(s);
                }
            } else {
                // Descente : on décale vers le haut les items entre old (exclus) et target
                if (s.getPosition() > oldPosition && s.getPosition() <= targetPosition) {
                    s.setPosition(s.getPosition() - 1);
                    repoFactory.getStoryRepo().persist(s);
                }
            }
        }
        story.setPosition(targetPosition);
    }

    private long ensureDefaultSwimlaneId(final long boardId) {
        final List<Swimlane> lanes = repoFactory.getSwimlaneRepo().findByBoardId(boardId).stream().collect(Collectors.toList());
        if (!lanes.isEmpty()) return lanes.get(0).getId();
        final Swimlane defaultLane = new Swimlane(boardId, "Default", 1);
        repoFactory.getSwimlaneRepo().persist(defaultLane);
        return defaultLane.getId();
    }

    private long countStoriesInColumn(long boardId, long columnId) {
        long count = 0;
        for (Story s : repoFactory.getStoryRepo().findAll()) {
            if (s.getBoardId() != boardId) continue;
            if (s.getColumnId() == columnId) {
                count++;
            }
        }
        return count;
    }

    long countStoriesInColumnAndSwimlane(long boardId, long columnId, long swimlaneId) {
        long count = 0;
        for (Story s : repoFactory.getStoryRepo().findAll()) {
            if (s.getBoardId() != boardId) continue;
            if (s.getColumnId() != columnId) continue;

            if (s.getSwimlaneId() == swimlaneId) {
                count++;
            }
        }
        return count;
    }

    private BoardColumn findColumnByName(long boardId, String name) {
        for (BoardColumn col : repoFactory.getBoardColumnRepo().findByBoardId(boardId)) {
            if (col.getName().equals(name)) {
                return col;
            }
        }
        return null;
    }
}