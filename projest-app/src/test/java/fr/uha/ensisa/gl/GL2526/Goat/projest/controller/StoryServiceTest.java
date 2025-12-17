package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Swimlane;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StoryServiceTest {

    @Mock private RepoFactory repoFactory;
    @Mock private BoardRepo boardRepo;
    @Mock private BoardColumnRepo boardColumnRepo;
    @Mock private StoryRepo storyRepo;
    @Mock private SwimlaneRepo swimlaneRepo;

    @InjectMocks
    private StoryService storyService;

    private static final long BOARD_ID = 1L;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(repoFactory.getBoardRepo()).thenReturn(boardRepo);
        when(repoFactory.getBoardColumnRepo()).thenReturn(boardColumnRepo);
        when(repoFactory.getStoryRepo()).thenReturn(storyRepo);
        when(repoFactory.getSwimlaneRepo()).thenReturn(swimlaneRepo);

        Board board = new Board("Test Board");
        board.setId(BOARD_ID);
        when(boardRepo.find(BOARD_ID)).thenReturn(board);
    }

    /**
     * Génère du bruit spécifique pour valider CHAQUE filtre.
     */
    private List<Story> getStoriesWithNoise(Story... validStories) {
        List<Story> all = new ArrayList<>();
        all.add(new Story(999L, "Bad Board", 1L, 0));
        all.add(new Story(BOARD_ID, "Bad Col", 999L, 0));
        Story badSwim = new Story(BOARD_ID, "Bad Swim", 1L, 0);
        badSwim.setSwimlaneId(999L);
        all.add(badSwim);

        if (validStories != null) {
            for (Story s : validStories) {
                all.add(s);
                // Story avec ID identique mais pas la même
                Story cloneId = new Story(s.getBoardId(), "Clone ID", s.getColumnId(), 0);
                cloneId.setId(s.getId());
                cloneId.setSwimlaneId(s.getSwimlaneId());
                cloneId.setPosition(s.getPosition());
                all.add(cloneId);

                // Story hors position
                Story wrongPos = new Story(s.getBoardId(), "Pos-1", s.getColumnId(), 0);
                wrongPos.setId(s.getId() + 9000);
                wrongPos.setSwimlaneId(s.getSwimlaneId());
                wrongPos.setPosition(-10);
                all.add(wrongPos);
            }
        }
        return all;
    }
    @Test
    void countStoriesInColumnAndSwimlane_FullCoverage() {
        // Ce test couvre la méthode utilitaire spécifique que vous avez modifiée.
        // Il vérifie le filtrage par Board, Colonne et Swimlane.

        long targetBoard = 1L;
        long targetCol = 2L;
        long targetSwim = 3L;

        // 1. Cas VALID : Correspond à tout (Board, Col, Swim) -> Doit être compté
        Story match = new Story(targetBoard, "Match", targetCol, 0);
        match.setSwimlaneId(targetSwim);

        // 2. Cas INVALID : Mauvais Board (Branche 1)
        Story diffBoard = new Story(999L, "BadBoard", targetCol, 0);
        diffBoard.setSwimlaneId(targetSwim);

        // 3. Cas INVALID : Mauvaise Colonne (Branche 2)
        Story diffCol = new Story(targetBoard, "BadCol", 888L, 0);
        diffCol.setSwimlaneId(targetSwim);

        // 4. Cas INVALID : Mauvaise Swimlane (Branche 3)
        Story diffSwim = new Story(targetBoard, "BadSwim", targetCol, 0);
        diffSwim.setSwimlaneId(777L); // Pas 3L

        when(storyRepo.findAll()).thenReturn(Arrays.asList(match, diffBoard, diffCol, diffSwim));

        // Appel direct de la méthode (possible car on a retiré le 'private')
        long count = storyService.countStoriesInColumnAndSwimlane(targetBoard, targetCol, targetSwim);

        // Seule la story "match" doit être comptée
        assertEquals(1, count);
    }
    // --- CREATE ---

    @Test
    void createStory_InitAllEmpty() {
        when(boardColumnRepo.findByBoardId(BOARD_ID))
                .thenReturn(Collections.emptyList())
                .thenReturn(Collections.singletonList(new BoardColumn(BOARD_ID, "BACKLOG", 1, 0)));
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.emptyList());

        storyService.createStory(BOARD_ID, "Story 1", "Desc");

        verify(boardColumnRepo, atLeast(2)).persist(any(BoardColumn.class));
    }

    @Test
    void createStory_ColumnsExist() {
        BoardColumn backlog = new BoardColumn(BOARD_ID, "BACKLOG", 1, 0);
        backlog.setId(10L);
        when(boardColumnRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.singletonList(backlog));
        Swimlane lane = new Swimlane(BOARD_ID, "Default", 1);
        lane.setId(99L);
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.singletonList(lane));

        Story result = storyService.createStory(BOARD_ID, "S", "D");
        assertEquals(99L, result.getSwimlaneId());
    }

    @Test
    void createStory_BacklogUnlimited() {
        BoardColumn backlog = new BoardColumn(BOARD_ID, "BACKLOG", 1, 0);
        backlog.setId(10L);
        when(boardColumnRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.singletonList(backlog));
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.emptyList());

        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise());

        assertDoesNotThrow(() -> storyService.createStory(BOARD_ID, "S", "D"));
    }

    @Test
    void createStory_ShiftDown() {
        BoardColumn backlog = new BoardColumn(BOARD_ID, "BACKLOG", 1, 0);
        backlog.setId(10L);
        when(boardColumnRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.singletonList(backlog));

        Story s1 = new Story(BOARD_ID, "Old", 10L, 0);
        s1.setPosition(0);
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(s1));
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.emptyList());

        storyService.createStory(BOARD_ID, "New", "D");
        assertEquals(1, s1.getPosition());
    }

    @Test
    void createStory_WipReached() {
        BoardColumn backlog = new BoardColumn(BOARD_ID, "BACKLOG", 1, 1);
        backlog.setId(10L);
        when(boardColumnRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.singletonList(backlog));

        Story existing = new Story(BOARD_ID, "E", 10L, 0);
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(existing));

        assertThrows(IllegalStateException.class, () -> storyService.createStory(BOARD_ID, "N", "D"));
    }

    @Test
    void createStory_CreateBacklogIfMissing() {
        BoardColumn other = new BoardColumn(BOARD_ID, "OTHER", 2, 0);
        when(boardColumnRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.singletonList(other));
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.emptyList());

        storyService.createStory(BOARD_ID, "S", "D");
        verify(boardColumnRepo).persist(argThat(c -> c.getName().equals("BACKLOG")));
    }

    @Test
    void createStory_BoardNotFound() {
        when(boardRepo.find(BOARD_ID)).thenReturn(null);
        assertThrows(IllegalArgumentException.class, () -> storyService.createStory(BOARD_ID, "N", "D"));
    }

    // --- UPDATE ---

    @Test
    void updateStory_Simple() {
        Story s = new Story(BOARD_ID, "Old", 1L, 0); s.setId(100L); s.setColumnId(5L);
        when(storyRepo.find(100L)).thenReturn(s);
        storyService.updateStory(100L, "New", "Desc", null);
        assertEquals("New", s.getName().trim());
    }

    @Test
    void updateStory_NotFound() {
        when(storyRepo.find(anyLong())).thenReturn(null);
        assertThrows(IllegalArgumentException.class, () -> storyService.updateStory(1L, "N", "D", 1L));
    }

    @Test
    void updateStory_SameColumn() {
        Story s = new Story(BOARD_ID, "Old", 1L, 0); s.setId(100L); s.setColumnId(5L);
        when(storyRepo.find(100L)).thenReturn(s);
        storyService.updateStory(100L, "New", "Desc", 5L);
        verify(boardColumnRepo, never()).find(anyLong());
    }

    @Test
    void updateStory_WithMove() {
        Story s = new Story(BOARD_ID, "S", 1L, 0); s.setId(100L); s.setSwimlaneId(5L); s.setColumnId(1L);
        when(storyRepo.find(100L)).thenReturn(s);
        BoardColumn target = new BoardColumn(BOARD_ID, "Target", 2, 0); target.setId(2L);
        when(boardColumnRepo.find(2L)).thenReturn(target);
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise());

        storyService.updateStory(100L, "N", "D", 2L);
        assertEquals(2L, s.getColumnId());
    }

    // --- MOVE ---

    @Test
    void moveStory_NoLimit_FastExit() {
        Story s = new Story(BOARD_ID, "S", 1L, 0); s.setId(100L);
        when(storyRepo.find(100L)).thenReturn(s);
        BoardColumn target = new BoardColumn(BOARD_ID, "Standard", 2, 0);
        when(boardColumnRepo.find(2L)).thenReturn(target);
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(s));

        assertDoesNotThrow(() -> storyService.moveStory(100L, 2L, null, null));
    }

    @Test
    void moveStory_Split_Internal() {
        long doingId = 10L, doneId = 11L, swimId = 5L;
        BoardColumn doing = new BoardColumn(BOARD_ID, "Dev - DOING", 1, 2); doing.setId(doingId);
        // CORRECTION MAJEURE: Le DONE doit avoir une limite positive pour ne pas sortir immédiatement
        BoardColumn done = new BoardColumn(BOARD_ID, "Dev - DONE", 2, 5); done.setId(doneId);

        Story s = new Story(BOARD_ID, "S", doingId, 0); s.setId(100L); s.setSwimlaneId(swimId);

        when(storyRepo.find(100L)).thenReturn(s);
        when(boardColumnRepo.find(doneId)).thenReturn(done);
        when(boardColumnRepo.findByBoardId(BOARD_ID)).thenReturn(Arrays.asList(doing, done));
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(s));

        assertDoesNotThrow(() -> storyService.moveStory(100L, doneId, null, null));
    }

    @Test
    void moveStory_Split_Internal_FailOrigin() {
        long doingId = 10L, doneId = 11L, otherId = 12L;
        BoardColumn doing = new BoardColumn(BOARD_ID, "Dev - DOING", 1, 2); doing.setId(doingId);
        // DONE a une limite, on entre donc dans la logique
        BoardColumn doneWithLimit = new BoardColumn(BOARD_ID, "Dev - DONE", 2, 1); doneWithLimit.setId(doneId);

        Story s = new Story(BOARD_ID, "S", otherId, 0); s.setId(100L); s.setSwimlaneId(5L);

        when(storyRepo.find(100L)).thenReturn(s);
        when(boardColumnRepo.find(doneId)).thenReturn(doneWithLimit);
        when(boardColumnRepo.findByBoardId(BOARD_ID)).thenReturn(Arrays.asList(doing, doneWithLimit));

        // Simuler qu'il y a déjà une story dans DONE, donc 1 >= 1 => Crash si pas interne
        Story existingInDone = new Story(BOARD_ID,"E", doneId, 0);
        existingInDone.setSwimlaneId(5L);
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(existingInDone));

        assertThrows(IllegalStateException.class, () -> storyService.moveStory(100L, doneId, null, null));
    }

    @Test
    void checkWip_Split_Count_OneColumnMissing() {
        // Configurer une colonne DONE cible
        long doneId = 20L;
        BoardColumn done = new BoardColumn(BOARD_ID, "Feature - DONE", 2, 1);
        done.setId(doneId);

        // Le service va chercher "Feature - DOING". On simule qu'elle n'existe pas (retourne null par défaut ou liste vide)
        // On s'assure que findByBoardId retourne la liste sans le DOING
        when(boardColumnRepo.find(doneId)).thenReturn(done);
        when(boardColumnRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.singletonList(done));

        // Story existante dans DONE
        Story existing = new Story(BOARD_ID, "E", doneId, 0);
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(existing));

        // On essaie de déplacer une story vers DONE.
        // Le code va essayer de compter DOING (null) + DONE (1). Total 1. Max 1.
        // Comme c'est un move externe, count++ = 2 > 1 -> Erreur.
        Story s = new Story(BOARD_ID, "New", 999L, 0);
        when(storyRepo.find(100L)).thenReturn(s);

        assertThrows(IllegalStateException.class, () -> storyService.moveStory(100L, doneId, null, null));
    }
    @Test
    void createStory_BacklogLimited_Success() {
        // Backlog avec limite de 5, contient actuellement 0 story
        BoardColumn backlog = new BoardColumn(BOARD_ID, "BACKLOG", 1, 5);
        backlog.setId(10L);
        when(boardColumnRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.singletonList(backlog));
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.emptyList());

        // Mock findAll pour retourner une liste vide (ou < 5)
        when(storyRepo.findAll()).thenReturn(new ArrayList<>());

        // Doit passer SANS exception (couvre le 'else' de current >= max)
        assertDoesNotThrow(() -> storyService.createStory(BOARD_ID, "S", "D"));
    }
    @Test
    void moveStory_Reorder_WithBystanders() {
        // Cas : On déplace la Story 100 de pos 2 à pos 1.
        // Story A (pos 0) : Ne doit pas bouger.
        // Story B (pos 3) : Ne doit pas bouger.
        long col = 1L; long swim = 1L;
        Story target = new Story(BOARD_ID, "Target", col, 0); target.setId(100L); target.setPosition(2); target.setSwimlaneId(swim);

        Story bystanderAbove = new Story(BOARD_ID, "Above", col, 0); bystanderAbove.setId(200L); bystanderAbove.setPosition(0); bystanderAbove.setSwimlaneId(swim);
        Story bystanderBelow = new Story(BOARD_ID, "Below", col, 0); bystanderBelow.setId(300L); bystanderBelow.setPosition(3); bystanderBelow.setSwimlaneId(swim);

        when(storyRepo.find(100L)).thenReturn(target);
        when(boardColumnRepo.find(col)).thenReturn(new BoardColumn(BOARD_ID, "C", 1, 0));
        // On retourne tout ce monde là
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(target, bystanderAbove, bystanderBelow));

        storyService.moveStory(100L, col, swim, 1);

        // Vérifications : Seul 100 doit changer (fait par le service).
        // Les autres ne doivent PAS avoir été persistés (car positions inchangées)
        verify(storyRepo, never()).persist(bystanderAbove);
        verify(storyRepo, never()).persist(bystanderBelow);
    }
    @Test
    void moveStory_Split_NotSameGroup() {
        // Setup : On bouge vers "Dev - DOING". "Dev - DONE" existe aussi.
        // MAIS on vient de "Analysis" (qui n'est pas dans le groupe).
        long doingId = 10L, doneId = 11L, originId = 99L;

        BoardColumn doing = new BoardColumn(BOARD_ID, "Dev - DOING", 2, 2); doing.setId(doingId);
        BoardColumn done = new BoardColumn(BOARD_ID, "Dev - DONE", 3, 2); done.setId(doneId);

        // Story venant de nulle part (OriginId)
        Story s = new Story(BOARD_ID, "S", originId, 0); s.setId(100L); s.setSwimlaneId(1L);

        when(storyRepo.find(100L)).thenReturn(s);
        when(boardColumnRepo.find(doingId)).thenReturn(doing);
        when(boardColumnRepo.findByBoardId(BOARD_ID)).thenReturn(Arrays.asList(doing, done));

        // WIP Check : On simule qu'il y a déjà 2 stories dans le groupe (1 dans doing, 1 dans done).
        // Max est 2.
        // Comme on vient de l'extérieur (NotSameGroup), on fait count++ => 3. 3 > 2 => Exception.
        Story s1 = new Story(BOARD_ID,"S1", doingId, 0); s1.setSwimlaneId(1L);
        Story s2 = new Story(BOARD_ID,"S2", doneId, 0); s2.setSwimlaneId(1L);
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(s, s1, s2));

        // Si la logique "SameGroup" fonctionnait mal, elle penserait qu'on est "Dedans" et n'incrémenterait pas le compteur.
        // Ici, on veut prouver qu'elle détecte qu'on vient de "Dehors".
        assertThrows(IllegalStateException.class, () -> storyService.moveStory(100L, doingId, null, null));
    }


    @Test
    void moveStory_BranchCoverage_True() {
        // Cas : Position croissante (10 puis 20)
        // 1. Max=-1. Story(10) -> 10 > -1 (VRAI) -> Max=10
        // 2. Max=10. Story(20) -> 20 > 10 (VRAI) -> Max=20

        long targetCol = 2L;
        BoardColumn target = new BoardColumn(BOARD_ID, "Target", 2, 0); target.setId(targetCol);

        Story s1 = new Story(BOARD_ID, "S1", targetCol, 0); s1.setId(51L); s1.setPosition(10); s1.setSwimlaneId(1L);
        Story s2 = new Story(BOARD_ID, "S2", targetCol, 0); s2.setId(52L); s2.setPosition(20); s2.setSwimlaneId(1L);
        Story moving = new Story(BOARD_ID, "Moving", 1L, 0); moving.setId(100L); moving.setSwimlaneId(1L);

        when(storyRepo.find(100L)).thenReturn(moving);
        when(boardColumnRepo.find(targetCol)).thenReturn(target);
        when(storyRepo.findAll()).thenReturn(Arrays.asList(s1, s2, moving));

        storyService.moveStory(100L, targetCol, 1L, null);

        // Nouvelle pos : 20 + 1 = 21
        assertEquals(21, moving.getPosition());
    }
    @Test
    void moveStory_BranchCoverage_False_Lower() {
        // Cas : Position décroissante (20 puis 5)
        // 1. Max=-1. Story(20) -> 20 > -1 (VRAI) -> Max=20
        // 2. Max=20. Story(5)  -> 5 > 20  (FAUX) -> On n'entre pas

        long targetCol = 2L;
        BoardColumn target = new BoardColumn(BOARD_ID, "Target", 2, 0); target.setId(targetCol);

        Story s1 = new Story(BOARD_ID, "S1", targetCol, 0); s1.setId(51L); s1.setPosition(20); s1.setSwimlaneId(1L);
        Story s2 = new Story(BOARD_ID, "S2", targetCol, 0); s2.setId(52L); s2.setPosition(5); s2.setSwimlaneId(1L);
        Story moving = new Story(BOARD_ID, "Moving", 1L, 0); moving.setId(100L); moving.setSwimlaneId(1L);

        when(storyRepo.find(100L)).thenReturn(moving);
        when(boardColumnRepo.find(targetCol)).thenReturn(target);
        when(storyRepo.findAll()).thenReturn(Arrays.asList(s1, s2, moving));

        storyService.moveStory(100L, targetCol, 1L, null);

        // Nouvelle pos : 20 + 1 = 21
        assertEquals(21, moving.getPosition());
    }
    @Test
    void moveStory_BranchCoverage_False_Equal() {
        // Cas : Positions identiques (15 puis 15)
        // 1. Max=-1. Story(15) -> 15 > -1 (VRAI) -> Max=15
        // 2. Max=15. Story(15) -> 15 > 15 (FAUX) -> On n'entre pas

        long targetCol = 2L;
        BoardColumn target = new BoardColumn(BOARD_ID, "Target", 2, 0); target.setId(targetCol);

        Story s1 = new Story(BOARD_ID, "S1", targetCol, 0); s1.setId(51L); s1.setPosition(15); s1.setSwimlaneId(1L);
        Story s2 = new Story(BOARD_ID, "S2", targetCol, 0); s2.setId(52L); s2.setPosition(15); s2.setSwimlaneId(1L);
        Story moving = new Story(BOARD_ID, "Moving", 1L, 0); moving.setId(100L); moving.setSwimlaneId(1L);

        when(storyRepo.find(100L)).thenReturn(moving);
        when(boardColumnRepo.find(targetCol)).thenReturn(target);
        when(storyRepo.findAll()).thenReturn(Arrays.asList(s1, s2, moving));

        storyService.moveStory(100L, targetCol, 1L, null);

        // Nouvelle pos : 15 + 1 = 16
        assertEquals(16, moving.getPosition());
    }
    @Test
    void moveStory_Split_FromDoneToDoing_BranchCoverage() {
        // CIBLE LA LIGNE 215 (Coverage OR)
        // Cas : (False || True)
        // On bouge DEPUIS "DONE" VERS "DOING".

        long doingId = 10L;
        long doneId = 11L;

        BoardColumn doing = new BoardColumn(BOARD_ID, "Dev - DOING", 1, 5); doing.setId(doingId);
        BoardColumn done = new BoardColumn(BOARD_ID, "Dev - DONE", 2, 5); done.setId(doneId);

        // Story est actuellement dans DONE (id=11)
        Story s = new Story(BOARD_ID, "S", doneId, 0);
        s.setId(100L);
        s.setSwimlaneId(1L);

        when(storyRepo.find(100L)).thenReturn(s);
        // La cible est DOING (id=10)
        when(boardColumnRepo.find(doingId)).thenReturn(doing);
        // Les deux colonnes existent
        when(boardColumnRepo.findByBoardId(BOARD_ID)).thenReturn(Arrays.asList(doing, done));

        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(s));

        assertDoesNotThrow(() -> storyService.moveStory(100L, doingId, null, null));
    }
    @Test
    void moveStory_SameCol_DiffSwimlane_CountsAsOutside() {
        long colId = 1L;
        BoardColumn col = new BoardColumn(BOARD_ID, "C", 1, 1); // Max 1 story
        col.setId(colId);

        Story s = new Story(BOARD_ID, "S", colId, 0);
        s.setId(100L);
        s.setSwimlaneId(1L); // Swimlane 1

        when(storyRepo.find(100L)).thenReturn(s);
        when(boardColumnRepo.find(colId)).thenReturn(col);

        // Une autre story existe déjà dans la Swimlane cible (2L)
        Story other = new Story(BOARD_ID, "Other", colId, 0);
        other.setSwimlaneId(2L);

        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(s, other));

        // Doit échouer car on change de swimlane vers une swimlane pleine
        // (Considéré comme "ComingFromOutside" donc on incrémente le count)
        assertThrows(IllegalStateException.class, () -> storyService.moveStory(100L, colId, 2L, null));
    }

    @Test
    void moveStory_Split_BrokenConfig_OneMissing() {
        long doingId = 10L;
        // On nomme la colonne DOING, mais on ne crée PAS de colonne DONE dans le mock
        BoardColumn doing = new BoardColumn(BOARD_ID, "Test - DOING", 1, 5);
        doing.setId(doingId);

        Story s = new Story(BOARD_ID, "S", doingId, 0);
        s.setId(100L);
        s.setSwimlaneId(1L);

        when(storyRepo.find(100L)).thenReturn(s);
        when(boardColumnRepo.find(doingId)).thenReturn(doing);
        // On ne retourne QUE doing, pas de done
        when(boardColumnRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.singletonList(doing));
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(s));

        // Doit fonctionner comme un mouvement normal car le split est cassé
        assertDoesNotThrow(() -> storyService.moveStory(100L, doingId, null, null));
    }

    @Test
    void moveStory_Split_BrokenConfig_NoDone() {
        long doingId = 10L;
        BoardColumn doing = new BoardColumn(BOARD_ID, "Dev - DOING", 1, 5); doing.setId(doingId);
        Story s = new Story(BOARD_ID, "S", 99L, 0); s.setId(100L); s.setSwimlaneId(1L);
        when(storyRepo.find(100L)).thenReturn(s);
        when(boardColumnRepo.find(doingId)).thenReturn(doing);
        when(boardColumnRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.singletonList(doing));
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise());

        assertDoesNotThrow(() -> storyService.moveStory(100L, doingId, null, null));
    }

    @Test
    void moveStory_Split_BrokenConfig_NoDoing() {
        long doneId = 11L;
        BoardColumn done = new BoardColumn(BOARD_ID, "Dev - DONE", 2, 5); done.setId(doneId);
        Story s = new Story(BOARD_ID, "S", 99L, 0); s.setId(100L); s.setSwimlaneId(1L);
        when(storyRepo.find(100L)).thenReturn(s);
        when(boardColumnRepo.find(doneId)).thenReturn(done);
        when(boardColumnRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.singletonList(done));
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise());

        assertDoesNotThrow(() -> storyService.moveStory(100L, doneId, null, null));
    }

    @Test
    void moveStory_Split_DifferentSwimlane() {
        long doingId = 10L;
        BoardColumn doing = new BoardColumn(BOARD_ID, "Dev - DOING", 1, 1); doing.setId(doingId);
        Story s = new Story(BOARD_ID, "S", doingId, 0); s.setId(100L); s.setSwimlaneId(1L);
        when(storyRepo.find(100L)).thenReturn(s);
        when(boardColumnRepo.find(doingId)).thenReturn(doing);
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(s));

        assertDoesNotThrow(() -> storyService.moveStory(100L, doingId, 2L, null));
    }

    @Test
    void moveStory_ChangeCell_ShiftOld() {
        long oldCol = 1L; long newCol = 2L;
        Story s = new Story(BOARD_ID, "Moving", oldCol, 0); s.setId(100L); s.setPosition(0); s.setSwimlaneId(1L);
        Story other = new Story(BOARD_ID, "Stay", oldCol, 0); other.setId(101L); other.setPosition(1); other.setSwimlaneId(1L);

        when(storyRepo.find(100L)).thenReturn(s);
        when(boardColumnRepo.find(newCol)).thenReturn(new BoardColumn(BOARD_ID, "T", 2, 0));
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(s, other));

        storyService.moveStory(100L, newCol, 1L, 0);
        assertEquals(0, other.getPosition());
        verify(storyRepo).persist(other);
    }

    @Test
    void moveStory_Reorder_NullPos() {
        Story s = new Story(BOARD_ID, "S", 1L, 0); s.setId(100L); s.setPosition(1);
        when(storyRepo.find(100L)).thenReturn(s);
        when(boardColumnRepo.find(1L)).thenReturn(new BoardColumn(BOARD_ID, "C", 1, 0));

        storyService.moveStory(100L, 1L, s.getSwimlaneId(), null);
        verify(storyRepo, never()).findAll();
    }

    @Test
    void moveStory_Reorder_SamePos() {
        Story s = new Story(BOARD_ID, "S", 1L, 0); s.setId(100L); s.setPosition(1);
        when(storyRepo.find(100L)).thenReturn(s);
        when(boardColumnRepo.find(1L)).thenReturn(new BoardColumn(BOARD_ID, "C", 1, 0));

        storyService.moveStory(100L, 1L, s.getSwimlaneId(), 1);
        verify(storyRepo, never()).findAll();
    }

    @Test
    void moveStory_Reorder_Down_With_Bottom_Bystander() {
        // CORRECTION LIGNE 279 (Jaune)
        // Scénario : On déplace ID 100 de Pos 0 vers Pos 1.
        // ID 200 est à Pos 1 (Elle va remonter à 0).
        // ID 300 est à Pos 2 (C'est le "Bystander Below").
        // Pour ID 300 : "Pos(2) > Old(0)" est VRAI, mais "Pos(2) <= Target(1)" est FAUX.
        // C'est cette combinaison (Vrai && Faux) qui manquait à Jacoco.

        long col = 1L; long swim = 1L;
        Story moving = new Story(BOARD_ID, "Moving", col, 0);
        moving.setId(100L); moving.setPosition(0); moving.setSwimlaneId(swim);

        Story swapped = new Story(BOARD_ID, "Swapped", col, 0);
        swapped.setId(200L); swapped.setPosition(1); swapped.setSwimlaneId(swim);

        Story bottom = new Story(BOARD_ID, "Bottom", col, 0);
        bottom.setId(300L); bottom.setPosition(2); bottom.setSwimlaneId(swim);

        when(storyRepo.find(100L)).thenReturn(moving);
        when(boardColumnRepo.find(col)).thenReturn(new BoardColumn(BOARD_ID, "C", 1, 0));
        // On retourne les 3 stories
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(moving, swapped, bottom));

        storyService.moveStory(100L, col, swim, 1);

        // Vérification : Bottom n'a pas dû être sauvegardé car il n'est pas entré dans le IF
        verify(storyRepo, never()).persist(bottom);
        // Swapped a dû être décalé
        verify(storyRepo).persist(swapped);
    }


    @Test
    void moveStory_Reorder_Down() {
        long col = 1L; long swim = 1L;
        Story s1 = new Story(BOARD_ID, "S1", col, 0); s1.setId(1L); s1.setPosition(0); s1.setSwimlaneId(swim);
        Story s2 = new Story(BOARD_ID, "S2", col, 0); s2.setId(2L); s2.setPosition(1); s2.setSwimlaneId(swim);

        when(storyRepo.find(1L)).thenReturn(s1);
        when(boardColumnRepo.find(col)).thenReturn(new BoardColumn(BOARD_ID, "C", 1, 0));
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(s1, s2));

        storyService.moveStory(1L, col, swim, 1);
        assertEquals(1, s1.getPosition());
    }

    @Test
    void moveStory_Reorder_Up() {
        long col = 1L; long swim = 1L;
        Story s1 = new Story(BOARD_ID, "S1", col, 0); s1.setId(1L); s1.setPosition(0); s1.setSwimlaneId(swim);
        Story s2 = new Story(BOARD_ID, "S2", col, 0); s2.setId(2L); s2.setPosition(1); s2.setSwimlaneId(swim);

        when(storyRepo.find(2L)).thenReturn(s2);
        when(boardColumnRepo.find(col)).thenReturn(new BoardColumn(BOARD_ID, "C", 1, 0));
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(s1, s2));

        storyService.moveStory(2L, col, swim, 0);
        assertEquals(0, s2.getPosition());
    }

    @Test
    void deleteStory() {
        storyService.deleteStory(1L);
        verify(storyRepo).remove(1L);
    }

    @Test
    void moveStory_Invalid() {
        when(storyRepo.find(1L)).thenReturn(null);
        assertThrows(IllegalArgumentException.class, () -> storyService.moveStory(1L, 2L, null, null));

        when(storyRepo.find(1L)).thenReturn(new Story());
        when(boardColumnRepo.find(2L)).thenReturn(null);
        assertThrows(IllegalArgumentException.class, () -> storyService.moveStory(1L, 2L, null, null));
    }

    @Test
    void moveStory_WipBlocked() {
        Story s = new Story(BOARD_ID, "S", 1L, 0); s.setId(100L); s.setSwimlaneId(1L);
        when(storyRepo.find(100L)).thenReturn(s);
        BoardColumn target = new BoardColumn(BOARD_ID, "Target", 2, 1);
        target.setId(2L);
        when(boardColumnRepo.find(2L)).thenReturn(target);
        Story existing = new Story(BOARD_ID, "Other", 2L, 0);
        existing.setSwimlaneId(1L);
        when(storyRepo.findAll()).thenReturn(getStoriesWithNoise(existing));

        assertThrows(IllegalStateException.class, () -> storyService.moveStory(100L, 2L, null, null));
    }
}