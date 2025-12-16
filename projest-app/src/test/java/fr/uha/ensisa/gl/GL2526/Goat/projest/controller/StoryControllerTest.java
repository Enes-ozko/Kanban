package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Swimlane;

import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardColumnRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.SwimlaneRepo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StoryController.class)
public class StoryControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockBean private RepoFactory repoFactory;

    private BoardRepo boardRepo;
    private BoardColumnRepo columnRepo;
    private StoryRepo storyRepo;
    private SwimlaneRepo swimlaneRepo;

    private final long BOARD_ID = 1L;

    @BeforeEach
    void setUp() {
        boardRepo = mock(BoardRepo.class);
        columnRepo = mock(BoardColumnRepo.class);
        storyRepo = mock(StoryRepo.class);
        swimlaneRepo = mock(SwimlaneRepo.class);

        when(repoFactory.getBoardRepo()).thenReturn(boardRepo);
        when(repoFactory.getBoardColumnRepo()).thenReturn(columnRepo);
        when(repoFactory.getStoryRepo()).thenReturn(storyRepo);
        when(repoFactory.getSwimlaneRepo()).thenReturn(swimlaneRepo);

        when(boardRepo.find(BOARD_ID)).thenReturn(new Board("Test Board"));
        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.emptyList());
        when(storyRepo.findAll()).thenReturn(Collections.emptyList());
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.emptyList());
    }

    // --- TESTS BASIQUES ---

    @Test
    @DisplayName("GET New : Affichage succès")
    void showCreateForm_Success() throws Exception {
        mockMvc.perform(get("/boards/" + BOARD_ID + "/stories/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("story-form"));
    }

    @Test
    @DisplayName("GET New : Redirection si Board introuvable")
    void showCreateForm_BoardNotFound() throws Exception {
        when(boardRepo.find(99L)).thenReturn(null);
        mockMvc.perform(get("/boards/99/stories/new"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("GET Edit : Succès")
    void showEditForm_Success() throws Exception {
        when(storyRepo.find(10L)).thenReturn(new Story(BOARD_ID, "S"));
        mockMvc.perform(get("/boards/" + BOARD_ID + "/stories/10/edit"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET Edit : Redirection si Board Null")
    void showEditForm_BoardNull() throws Exception {
        when(boardRepo.find(BOARD_ID)).thenReturn(null);
        mockMvc.perform(get("/boards/" + BOARD_ID + "/stories/10/edit"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("GET Edit : Redirection si Story introuvable")
    void showEditForm_StoryNotFound() throws Exception {
        when(storyRepo.find(anyLong())).thenReturn(null);
        mockMvc.perform(get("/boards/" + BOARD_ID + "/stories/999/edit"))
                .andExpect(status().is3xxRedirection());
    }

    // --- TESTS CREATE ---

    @Test
    @DisplayName("POST Create : Succès simple")
    void create_Success() throws Exception {
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", "New Story")
                        .param("column", "10"))
                .andExpect(status().is3xxRedirection());
        verify(storyRepo).persist(any(Story.class));
    }

    @Test
    @DisplayName("POST Create : Erreur si Nom Vide")
    void create_EmptyName() throws Exception {
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", "")
                        .param("column", "10"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("error"));
        verify(storyRepo, never()).persist(any());
    }

    @Test
    @DisplayName("POST Create : Redirection si Board introuvable")
    void create_BoardNotFound() throws Exception {
        when(boardRepo.find(99L)).thenReturn(null);
        mockMvc.perform(post("/boards/99/stories")
                        .param("name", "S")
                        .param("column", "10"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("POST Create : Erreur WIP Limit")
    void create_WIPLimit() throws Exception {
        long backlogColumnId = 10L;
        BoardColumn backlogCol = new BoardColumn(BOARD_ID, "BACKLOG", 1, 1);
        backlogCol.setId(backlogColumnId);

        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(List.of(backlogCol));
        when(storyRepo.findAll()).thenReturn(List.of(new Story(BOARD_ID, "Exist", backlogColumnId)));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", "Trop")
                        .param("column", "10"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("error"));

        verify(storyRepo, never()).persist(any());
    }

    @Test
    @DisplayName("POST Create : Décale les stories existantes")
    void create_ShiftExistingStories() throws Exception {
        long backlogId = 10L;
        BoardColumn backlog = new BoardColumn(BOARD_ID, "BACKLOG", 1, 0);
        backlog.setId(backlogId);
        Story existingStory = new Story(BOARD_ID, "Old", backlogId, 0);
        existingStory.setId(50L);

        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(List.of(backlog));
        when(storyRepo.findAll()).thenReturn(List.of(existingStory));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", "New One"))
                .andExpect(status().is3xxRedirection());

        verify(storyRepo).persist(existingStory);
        assertEquals(1, existingStory.getPosition());

        ArgumentCaptor<Story> captor = ArgumentCaptor.forClass(Story.class);
        verify(storyRepo, times(2)).persist(captor.capture());
    }

    @Test
    @DisplayName("POST Create : Init colonnes par défaut si aucune colonne")
    void create_NoColumns_ShouldCreateDefaults() throws Exception {
        when(columnRepo.findByBoardId(BOARD_ID))
                .thenReturn(Collections.emptyList())
                .thenReturn(List.of(new BoardColumn(BOARD_ID, "BACKLOG", 1, 0)));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", "First Story"))
                .andExpect(status().is3xxRedirection());

        verify(columnRepo, atLeastOnce()).persist(any(BoardColumn.class));
    }

    @Test
    @DisplayName("POST Create : Avec Description")
    void create_WithDescription_Success() throws Exception {
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", "Story Desc")
                        .param("description", "Une description")
                        .param("column", "10"))
                .andExpect(status().is3xxRedirection());

        ArgumentCaptor<Story> argument = ArgumentCaptor.forClass(Story.class);
        verify(storyRepo).persist(argument.capture());
        assertEquals("Une description", argument.getValue().getDescription());
    }

    @Test
    @DisplayName("POST Create : WIP Limit non atteinte (Success)")
    void create_WipLimit_NotReached() throws Exception {
        long backlogId = 10L;
        BoardColumn backlogCol = new BoardColumn(BOARD_ID, "BACKLOG", 1, 5);
        backlogCol.setId(backlogId);

        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(List.of(backlogCol));
        when(storyRepo.findAll()).thenReturn(Collections.emptyList());

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", "Ok Story"))
                .andExpect(status().is3xxRedirection());

        verify(storyRepo).persist(any(Story.class));
    }

    @Test
    @DisplayName("POST Create : Utilise Swimlane existante si présente")
    void create_ExistingSwimlane_UsesIt() throws Exception {
        Swimlane existingLane = new Swimlane(BOARD_ID, "Existing", 1);
        existingLane.setId(99L);
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(List.of(existingLane));
        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(List.of(new BoardColumn(BOARD_ID, "BACKLOG", 1, 0)));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", "Swimlane Test"))
                .andExpect(status().is3xxRedirection());

        ArgumentCaptor<Story> captor = ArgumentCaptor.forClass(Story.class);
        verify(storyRepo).persist(captor.capture());
        assertEquals(99L, captor.getValue().getSwimlaneId());
        verify(swimlaneRepo, never()).persist(any(Swimlane.class));
    }

    @Test
    @DisplayName("POST Create: Force creation of StoryColumn.values()")
    void create_NoColumns_IteratesEnum() throws Exception {
        when(columnRepo.findByBoardId(BOARD_ID))
                .thenReturn(Collections.emptyList())
                .thenReturn(List.of(new BoardColumn(BOARD_ID, "BACKLOG", 1, 0)));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                .param("name", "Init Story"));

        verify(columnRepo, atLeastOnce()).persist(any(BoardColumn.class));
    }

    @Test
    @DisplayName("POST Create: Force creation of BACKLOG specifically if missing")
    void create_MissingBacklogOnly_CreatesBacklog() throws Exception {
        BoardColumn doneCol = new BoardColumn(BOARD_ID, "Done", 2, 0);
        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(List.of(doneCol));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                .param("name", "Rescue Story"));

        verify(columnRepo).persist(argThat(col -> col.getName().equals("BACKLOG")));
    }

    // --- TESTS UPDATE ---

    @Test
    @DisplayName("POST Update : Succès simple")
    void update_Success() throws Exception {
        Story s = new Story(BOARD_ID, "Old", 5L); s.setId(10L);
        when(storyRepo.find(10L)).thenReturn(s);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/edit")
                        .param("name", "Updated")
                        .param("column", "5"))
                .andExpect(status().is3xxRedirection());
        verify(storyRepo).persist(s);
    }

    @Test
    @DisplayName("POST Edit: Update into Split Column (DOING/DONE) triggers combined WIP check")
    void update_SplitColumn_WipCheck() throws Exception {
        long doingId = 50L;
        long doneId = 51L;
        String baseName = "Dev";

        BoardColumn colDoing = new BoardColumn(BOARD_ID, baseName + " - DOING", 2, 2);
        colDoing.setId(doingId);
        BoardColumn colDone = new BoardColumn(BOARD_ID, baseName + " - DONE", 3, 0);
        colDone.setId(doneId);

        Story currentStory = new Story(BOARD_ID, "My Story", 999L);
        currentStory.setId(10L);

        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(List.of(colDoing, colDone));
        when(storyRepo.find(10L)).thenReturn(currentStory);
        when(columnRepo.find(doingId)).thenReturn(colDoing);

        Story s1 = new Story(BOARD_ID, "S1", doingId);
        Story s2 = new Story(BOARD_ID, "S2", doneId);
        when(storyRepo.findAll()).thenReturn(List.of(s1, s2, currentStory));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/edit")
                        .param("name", "Updated")
                        .param("column", String.valueOf(doingId)))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("error"));
    }

    @Test
    @DisplayName("POST Edit: Split Column missing partner falls back to simple count")
    void update_SplitColumn_PartnerMissing_FallsBackToSimpleCount() throws Exception {
        long doingId = 50L;
        BoardColumn colDoing = new BoardColumn(BOARD_ID, "Solo - DOING", 2, 2);
        colDoing.setId(doingId);

        Story currentStory = new Story(BOARD_ID, "S", 999L); currentStory.setId(10L);
        when(storyRepo.find(10L)).thenReturn(currentStory);
        when(columnRepo.find(doingId)).thenReturn(colDoing);
        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(List.of(colDoing));

        Story s1 = new Story(BOARD_ID, "Existing", doingId);
        when(storyRepo.findAll()).thenReturn(List.of(s1));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/edit")
                        .param("name", "Updated")
                        .param("column", String.valueOf(doingId)))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("POST Edit: Split Column Partial Definition")
    void update_SplitColumn_OnePartMissing_InLogic() throws Exception {
        long doingId = 50L;
        BoardColumn colDoing = new BoardColumn(BOARD_ID, "Solo - DOING", 2, 2);
        colDoing.setId(doingId);

        Story currentStory = new Story(BOARD_ID, "S", 999L); currentStory.setId(10L);
        when(storyRepo.find(10L)).thenReturn(currentStory);
        when(columnRepo.find(doingId)).thenReturn(colDoing);
        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(List.of(colDoing));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/edit")
                        .param("name", "Updated")
                        .param("column", String.valueOf(doingId)))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("POST Move: Into Split Column (WIP Exceeded via Combined Count)")
    void move_SplitColumn_WipLimitExceeded() throws Exception {
        long doingId = 60L;
        long doneId = 61L;
        long swimlaneId = 1L;

        BoardColumn colDoing = new BoardColumn(BOARD_ID, "Test - DOING", 2, 1);
        colDoing.setId(doingId);
        BoardColumn colDone = new BoardColumn(BOARD_ID, "Test - DONE", 3, 0);
        colDone.setId(doneId);

        Story sToMove = new Story(BOARD_ID, "Mover", 999L);
        sToMove.setId(100L);
        sToMove.setSwimlaneId(swimlaneId);

        when(storyRepo.find(100L)).thenReturn(sToMove);
        when(columnRepo.find(doingId)).thenReturn(colDoing);
        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(List.of(colDoing, colDone));

        Story sExisting = new Story(BOARD_ID, "Blocker", doneId);
        sExisting.setSwimlaneId(swimlaneId);
        when(storyRepo.findAll()).thenReturn(List.of(sExisting, sToMove));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/100/move")
                        .param("columnId", String.valueOf(doingId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST Move: Split Column missing partner resets count to 0")
    void move_SplitColumn_PartnerMissing_ResetsCount() throws Exception {
        long doingId = 60L;
        BoardColumn colDoing = new BoardColumn(BOARD_ID, "Solo - DOING", 2, 1);
        colDoing.setId(doingId);

        Story sToMove = new Story(BOARD_ID, "Mover", 999L);
        sToMove.setId(100L);

        when(storyRepo.find(100L)).thenReturn(sToMove);
        when(columnRepo.find(doingId)).thenReturn(colDoing);
        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(List.of(colDoing));
        when(storyRepo.findAll()).thenReturn(List.of(new Story(BOARD_ID, "Noise", doingId)));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/100/move")
                        .param("columnId", String.valueOf(doingId)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST Move: Within Same Split Group (Backlog -> Doing -> Done) ignores WIP increment")
    void move_WithinSplitGroup_IgnoresWipIncrement() throws Exception {
        long doingId = 70L;
        long doneId = 71L;
        long swimlaneId = 1L;

        BoardColumn colDoing = new BoardColumn(BOARD_ID, "Feature - DOING", 2, 1);
        colDoing.setId(doingId);
        BoardColumn colDone = new BoardColumn(BOARD_ID, "Feature - DONE", 3, 0);
        colDone.setId(doneId);

        Story sToMove = new Story(BOARD_ID, "Mover", doingId);
        sToMove.setId(100L);
        sToMove.setSwimlaneId(swimlaneId);

        when(storyRepo.find(100L)).thenReturn(sToMove);
        when(columnRepo.find(doneId)).thenReturn(colDone);
        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(List.of(colDoing, colDone));
        when(storyRepo.findAll()).thenReturn(List.of(sToMove));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/100/move")
                        .param("columnId", String.valueOf(doneId)))
                .andExpect(status().isOk());
    }

    // --- CORRECTION DU BUG ICI ---
    @Test
    @DisplayName("POST Move: Split Group BUT Different Swimlane -> Increments WIP")
    void move_SplitGroup_ChangeSwimlane_IncrementsWip() throws Exception {
        long doingId = 70L;
        long doneId = 71L;
        long oldSwimlane = 1L;
        long newSwimlane = 2L;

        // Limite à 1.
        BoardColumn colDoing = new BoardColumn(BOARD_ID, "Feature - DOING", 2, 1);
        colDoing.setId(doingId);
        // FIX : On met une limite de 1 sur la colonne DONE aussi pour que le contrôleur accepte de vérifier le WIP
        BoardColumn colDone = new BoardColumn(BOARD_ID, "Feature - DONE", 3, 1);
        colDone.setId(doneId);

        Story sToMove = new Story(BOARD_ID, "Mover", doingId);
        sToMove.setId(100L);
        sToMove.setSwimlaneId(oldSwimlane);

        when(storyRepo.find(100L)).thenReturn(sToMove);
        when(columnRepo.find(doneId)).thenReturn(colDone);
        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(List.of(colDoing, colDone));

        Story blocker = new Story(BOARD_ID, "Blocker", doneId);
        blocker.setSwimlaneId(newSwimlane);

        when(storyRepo.findAll()).thenReturn(List.of(blocker, sToMove));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/100/move")
                        .param("columnId", String.valueOf(doneId))
                        .param("swimlaneId", String.valueOf(newSwimlane)))
                .andExpect(status().isBadRequest()); // Doit retourner 400
    }

    @Test
    @DisplayName("POST Move: Change Swimlane (Triggers isMovingToDifferentCell)")
    void move_ChangeSwimlane_CalculatesNewPosition() throws Exception {
        long colId = 1L;
        long oldSwimlane = 10L;
        long newSwimlane = 20L;

        Story s = new Story(BOARD_ID, "S", colId);
        s.setSwimlaneId(oldSwimlane);
        s.setId(100L);

        when(storyRepo.find(100L)).thenReturn(s);
        when(columnRepo.find(colId)).thenReturn(new BoardColumn(BOARD_ID, "C", 1, 0));

        Story existingInTarget = new Story(BOARD_ID, "Exist", colId, 5);
        existingInTarget.setSwimlaneId(newSwimlane);
        when(storyRepo.findAll()).thenReturn(List.of(existingInTarget));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/100/move")
                        .param("columnId", String.valueOf(colId))
                        .param("swimlaneId", String.valueOf(newSwimlane)))
                .andExpect(status().isOk());

        verify(storyRepo).persist(argThat(story ->
                story.getSwimlaneId() == newSwimlane && story.getPosition() == 6
        ));
    }

    @Test
    @DisplayName("POST Move: Null Swimlane param keeps existing swimlane")
    void move_NullSwimlane_KeepsOldSwimlane() throws Exception {
        long colId = 1L;
        Story s = new Story(BOARD_ID, "S", colId);
        s.setSwimlaneId(99L);
        s.setId(100L);

        when(storyRepo.find(100L)).thenReturn(s);
        when(columnRepo.find(colId)).thenReturn(new BoardColumn(BOARD_ID, "C", 1, 0));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/100/move")
                        .param("columnId", String.valueOf(colId)))
                .andExpect(status().isOk());

        verify(storyRepo).persist(argThat(story -> story.getSwimlaneId() == 99L));
    }

    @Test
    @DisplayName("POST Update : Target Column Null (Ignore WIP)")
    void update_TargetColumnNotFound_SkipsWipCheck() throws Exception {
        Story s = new Story(BOARD_ID, "Old", 5L); s.setId(10L);
        when(storyRepo.find(10L)).thenReturn(s);
        when(columnRepo.find(99L)).thenReturn(null);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/edit")
                        .param("name", "Updated")
                        .param("column", "99"))
                .andExpect(status().is3xxRedirection());

        verify(storyRepo).persist(s);
        assertEquals(99L, s.getColumnId());
    }

    @Test
    @DisplayName("POST Update : Erreur Nom Vide")
    void update_EmptyName() throws Exception {
        Story s = new Story(BOARD_ID, "Old", 5L); s.setId(10L);
        when(storyRepo.find(10L)).thenReturn(s);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/edit")
                        .param("name", "")
                        .param("column", "5"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("error"));
    }

    @Test
    @DisplayName("POST Update : Erreur WIP Limit")
    void update_WIPLimit() throws Exception {
        long targetId = 20L;
        Story current = new Story(BOARD_ID, "S", 5L); current.setId(10L);
        BoardColumn target = new BoardColumn(BOARD_ID, "T", 1, 1); target.setId(targetId);
        Story blocker = new Story(BOARD_ID, "Block", targetId); blocker.setId(99L);

        when(storyRepo.find(10L)).thenReturn(current);
        when(columnRepo.find(targetId)).thenReturn(target);
        when(storyRepo.findAll()).thenReturn(List.of(blocker));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/edit")
                        .param("name", "New")
                        .param("column", String.valueOf(targetId)))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("error"));
    }

    @Test
    @DisplayName("POST Update : Simple Column with WIP Check")
    void update_SimpleColumn_WipCheck() throws Exception {
        long targetId = 20L;
        Story current = new Story(BOARD_ID, "S", 5L); current.setId(10L);
        BoardColumn target = new BoardColumn(BOARD_ID, "Simple", 1, 10);
        target.setId(targetId);

        when(storyRepo.find(10L)).thenReturn(current);
        when(columnRepo.find(targetId)).thenReturn(target);
        when(storyRepo.findAll()).thenReturn(Collections.emptyList());

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/edit")
                        .param("name", "New")
                        .param("column", String.valueOf(targetId)))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("POST Update : Redirection si Story Null")
    void update_StoryNotFound() throws Exception {
        when(storyRepo.find(anyLong())).thenReturn(null);
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/999/edit")
                        .param("name", "S"))
                .andExpect(status().is3xxRedirection());
    }

    // --- TESTS DELETE ---

    @Test
    @DisplayName("POST Delete : Succès")
    void delete_Success() throws Exception {
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/delete"))
                .andExpect(status().is3xxRedirection());
        verify(storyRepo).remove(10L);
    }

    // --- TESTS MOVE ---

    @Test
    @DisplayName("POST Move : Succès simple")
    void move_Success() throws Exception {
        Story s = new Story(BOARD_ID, "S"); s.setId(100L);
        when(storyRepo.find(100L)).thenReturn(s);
        when(columnRepo.find(5L)).thenReturn(new BoardColumn(BOARD_ID, "C", 1, 0));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/100/move")
                        .param("columnId", "5"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST Move : Vers nouvelle colonne avec calcul Max Position")
    void move_ToDifferentColumn_CalculatesMaxPosition() throws Exception {
        long oldColId = 1L;
        long newColId = 2L;

        Story sToMove = new Story(BOARD_ID, "MoveMe", oldColId, 0);
        sToMove.setId(100L);
        Story existingInTarget = new Story(BOARD_ID, "TargetStory", newColId, 5);
        existingInTarget.setId(200L);

        when(storyRepo.find(100L)).thenReturn(sToMove);
        when(columnRepo.find(newColId)).thenReturn(new BoardColumn(BOARD_ID, "TargetCol", 2, 0));
        when(storyRepo.findAll()).thenReturn(List.of(sToMove, existingInTarget));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/100/move")
                        .param("columnId", String.valueOf(newColId)))
                .andExpect(status().isOk());

        assertEquals(5, sToMove.getPosition());
        verify(storyRepo, times(2)).persist(sToMove);
    }

    @Test
    @DisplayName("POST Move : NotFound")
    void move_NotFound() throws Exception {
        when(storyRepo.find(anyLong())).thenReturn(null);
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/999/move")
                        .param("columnId", "5"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST Move : Column Full")
    void move_ColumnFull() throws Exception {
        long colId = 20L;
        Story s = new Story(BOARD_ID, "S", 5L); s.setId(10L);
        BoardColumn c = new BoardColumn(BOARD_ID, "C", 1, 1); c.setId(colId);

        when(storyRepo.find(10L)).thenReturn(s);
        when(columnRepo.find(colId)).thenReturn(c);
        when(storyRepo.findAll()).thenReturn(List.of(new Story(BOARD_ID, "Block", colId)));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/move")
                        .param("columnId", String.valueOf(colId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST Move : Reorder Up")
    void move_ReorderInsideColumn_MoveUp() throws Exception {
        long colId = 1L;
        Story s1 = new Story(BOARD_ID, "S1", colId, 1); s1.setId(101L);
        Story s2 = new Story(BOARD_ID, "S2", colId, 2); s2.setId(102L);
        Story s3 = new Story(BOARD_ID, "S3", colId, 3); s3.setId(103L);
        Story other = new Story(99L, "Other", 99L, 5); other.setId(999L);

        when(storyRepo.find(103L)).thenReturn(s3);
        when(columnRepo.find(colId)).thenReturn(new BoardColumn(BOARD_ID, "Col1", 1, 0));
        when(storyRepo.findAll()).thenReturn(List.of(s1, s2, s3, other));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/103/move")
                        .param("columnId", String.valueOf(colId))
                        .param("position", "1"))
                .andExpect(status().isOk());

        verify(storyRepo, atLeastOnce()).persist(s3);
        verify(storyRepo, atLeastOnce()).persist(s1);
        verify(storyRepo, atLeastOnce()).persist(s2);
        verify(storyRepo, never()).persist(other);
    }

    @Test
    @DisplayName("POST Move : Reorder Down")
    void move_ReorderInsideColumn_MoveDown() throws Exception {
        long colId = 1L;
        Story s1 = new Story(BOARD_ID, "S1", colId, 1); s1.setId(101L);
        Story s2 = new Story(BOARD_ID, "S2", colId, 2); s2.setId(102L);
        Story s3 = new Story(BOARD_ID, "S3", colId, 3); s3.setId(103L);

        when(storyRepo.find(101L)).thenReturn(s1);
        when(columnRepo.find(colId)).thenReturn(new BoardColumn(BOARD_ID, "Col1", 1, 0));
        when(storyRepo.findAll()).thenReturn(List.of(s1, s2, s3));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/101/move")
                        .param("columnId", String.valueOf(colId))
                        .param("position", "3"))
                .andExpect(status().isOk());

        verify(storyRepo, atLeastOnce()).persist(s1);
        verify(storyRepo, atLeastOnce()).persist(s2);
        verify(storyRepo, atLeastOnce()).persist(s3);
    }

    @Test
    @DisplayName("POST Move : Same Position (No Action)")
    void move_SamePosition_DoesNothing() throws Exception {
        long colId = 1L;
        Story s1 = new Story(BOARD_ID, "S1", colId, 1); s1.setId(101L);
        when(storyRepo.find(101L)).thenReturn(s1);
        when(columnRepo.find(colId)).thenReturn(new BoardColumn(BOARD_ID, "Col1", 1, 0));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/101/move")
                        .param("columnId", String.valueOf(colId))
                        .param("position", "1"))
                .andExpect(status().isOk());

        verify(storyRepo, times(1)).persist(s1);
    }

    @Test
    @DisplayName("POST Move : Same Column, Null Position Param -> No Action")
    void move_SameColumn_NullPosition_DoesNothing() throws Exception {
        long colId = 1L;
        Story s1 = new Story(BOARD_ID, "S1", colId, 1); s1.setId(101L);
        when(storyRepo.find(101L)).thenReturn(s1);
        when(columnRepo.find(colId)).thenReturn(new BoardColumn(BOARD_ID, "Col1", 1, 0));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/101/move")
                        .param("columnId", String.valueOf(colId)))
                .andExpect(status().isOk());

        verify(storyRepo, times(1)).persist(s1);
    }
}