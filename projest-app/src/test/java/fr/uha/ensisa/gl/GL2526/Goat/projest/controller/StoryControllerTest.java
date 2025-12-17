package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardColumnRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StoryController.class)
public class StoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RepoFactory repoFactory;

    @MockBean
    private StoryService storyService;

    private BoardRepo boardRepo;
    private StoryRepo storyRepo;
    private BoardColumnRepo columnRepo;

    private static final long BOARD_ID = 1L;

    @BeforeEach
    void setUp() {
        boardRepo = mock(BoardRepo.class);
        storyRepo = mock(StoryRepo.class);
        columnRepo = mock(BoardColumnRepo.class);

        when(repoFactory.getBoardRepo()).thenReturn(boardRepo);
        when(repoFactory.getStoryRepo()).thenReturn(storyRepo);
        when(repoFactory.getBoardColumnRepo()).thenReturn(columnRepo);

        Board board = new Board("Test Board");
        board.setId(BOARD_ID);
        when(boardRepo.find(BOARD_ID)).thenReturn(board);
    }

    // --- GET NEW ---

    @Test
    @DisplayName("GET New: Success")
    void showCreateForm_Success() throws Exception {
        mockMvc.perform(get("/boards/" + BOARD_ID + "/stories/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("story-form"))
                .andExpect(model().attributeExists("board", "columns"));
    }

    @Test
    @DisplayName("GET New: Board Not Found")
    void showCreateForm_BoardNotFound() throws Exception {
        when(boardRepo.find(BOARD_ID)).thenReturn(null);
        mockMvc.perform(get("/boards/" + BOARD_ID + "/stories/new"))
                .andExpect(status().is3xxRedirection())
                .andExpect(view().name("redirect:/boards"));
    }

    // --- POST CREATE ---

    @Test
    @DisplayName("POST Create: Success")
    void createStory_Success() throws Exception {
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", "Story Name")
                        .param("description", "Desc"))
                .andExpect(status().is3xxRedirection())
                .andExpect(view().name("redirect:/boards/" + BOARD_ID));

        verify(storyService).createStory(BOARD_ID, "Story Name", "Desc");
    }

    @Test
    @DisplayName("POST Create: Board Not Found")
    void createStory_BoardNotFound() throws Exception {
        when(boardRepo.find(BOARD_ID)).thenReturn(null);
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", "Story"))
                .andExpect(status().is3xxRedirection())
                .andExpect(view().name("redirect:/boards"));
    }

    @Test
    @DisplayName("POST Create: Empty Name")
    void createStory_EmptyName() throws Exception {
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("story-form"))
                .andExpect(model().attributeExists("error"));
    }

    @Test
    @DisplayName("POST Create: Catch IllegalStateException (WIP)")
    void createStory_CatchIllegalState() throws Exception {
        doThrow(new IllegalStateException("WIP limit")).when(storyService).createStory(anyLong(), anyString(), nullable(String.class));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", "Story"))
                .andExpect(status().isOk())
                .andExpect(view().name("story-form"))
                .andExpect(model().attribute("error", "WIP limit"));
    }

    @Test
    @DisplayName("POST Create: Catch Generic Exception")
    void createStory_CatchGenericException() throws Exception {
        // C'est le test CLÉ pour le "catch (Exception e)"
        doThrow(new RuntimeException("DB Error")).when(storyService).createStory(anyLong(), anyString(), nullable(String.class));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", "Story"))
                .andExpect(status().isOk())
                .andExpect(view().name("story-form"))
                .andExpect(model().attributeExists("error"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Une erreur est survenue")));
    }

    // --- GET EDIT ---

    @Test
    @DisplayName("GET Edit: Success")
    void showEditForm_Success() throws Exception {
        Story s = new Story(BOARD_ID, "S", 1L, 0); s.setId(10L);
        when(storyRepo.find(10L)).thenReturn(s);

        mockMvc.perform(get("/boards/" + BOARD_ID + "/stories/10/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("story-form"))
                .andExpect(model().attribute("story", s));
    }

    @Test
    @DisplayName("GET Edit: Board Not Found")
    void showEditForm_BoardNotFound() throws Exception {
        when(boardRepo.find(BOARD_ID)).thenReturn(null); // Board null
        mockMvc.perform(get("/boards/" + BOARD_ID + "/stories/10/edit"))
                .andExpect(status().is3xxRedirection())
                .andExpect(view().name("redirect:/boards/" + BOARD_ID));
    }

    @Test
    @DisplayName("GET Edit: Story Not Found")
    void showEditForm_StoryNotFound() throws Exception {
        when(storyRepo.find(10L)).thenReturn(null); // Story null
        mockMvc.perform(get("/boards/" + BOARD_ID + "/stories/10/edit"))
                .andExpect(status().is3xxRedirection())
                .andExpect(view().name("redirect:/boards/" + BOARD_ID));
    }

    // --- POST EDIT ---

    @Test
    @DisplayName("POST Edit: Success")
    void updateStory_Success() throws Exception {
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/edit")
                        .param("name", "Updated")
                        .param("column", "2"))
                .andExpect(status().is3xxRedirection());

        verify(storyService).updateStory(10L, "Updated", null, 2L);
    }

    @Test
    @DisplayName("POST Edit: Empty Name")
    void updateStory_EmptyName() throws Exception {
        // Le controlleur recharge la story pour réafficher le formulaire, donc il faut la mocker
        Story s = new Story(BOARD_ID, "S", 1L, 0); s.setId(10L);
        when(storyRepo.find(10L)).thenReturn(s);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/edit")
                        .param("name", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("story-form"))
                .andExpect(model().attributeExists("error"));
    }

    @Test
    @DisplayName("POST Edit: Catch IllegalStateException")
    void updateStory_CatchIllegalState() throws Exception {
        // Le controlleur recharge la story
        Story s = new Story(BOARD_ID, "S", 1L, 0); s.setId(10L);
        when(storyRepo.find(10L)).thenReturn(s);

        doThrow(new IllegalStateException("Full")).when(storyService).updateStory(anyLong(), anyString(), nullable(String.class), anyLong());

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/edit")
                        .param("name", "Updated")
                        .param("column", "2"))
                .andExpect(status().isOk())
                .andExpect(view().name("story-form"))
                .andExpect(model().attribute("error", "Full"));
    }

    // --- DELETE ---

    @Test
    @DisplayName("POST Delete")
    void deleteStory() throws Exception {
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/delete"))
                .andExpect(status().is3xxRedirection());
        verify(storyService).deleteStory(10L);
    }

    // --- MOVE (AJAX) ---

    @Test
    @DisplayName("POST Move: Success")
    void moveStory_Success() throws Exception {
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/move")
                        .param("columnId", "2")
                        .param("swimlaneId", "3")
                        .param("position", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string("Moved"));

        verify(storyService).moveStory(10L, 2L, 3L, 1);
    }

    @Test
    @DisplayName("POST Move: Not Found")
    void moveStory_NotFound() throws Exception {
        doThrow(new IllegalArgumentException("Not found")).when(storyService).moveStory(anyLong(), anyLong(), any(), any());

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/move")
                        .param("columnId", "2"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST Edit: Same Column Logic")
    void updateStory_SameColumn() throws Exception {
        Story s = new Story(BOARD_ID, "S", 1L, 0);
        s.setId(10L);
        s.setColumnId(2L); // Déjà dans la colonne 2
        when(storyRepo.find(10L)).thenReturn(s);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/edit")
                        .param("name", "Updated")
                        .param("column", "2")) // On envoie 2, qui est == actuel
                .andExpect(status().is3xxRedirection());

        // Vérifie que updateStory est appelé avec 2L
        verify(storyService).updateStory(10L, "Updated", null, 2L);
        // Note: Le "if" interne du service ne sera pas vérifié par Mockito ici,
        // mais Jacoco verra que le controller a bien passé le paramètre.
    }
    @Test
    @DisplayName("POST Create: Null Name (Missing Param)")
    void createStory_NullName() throws Exception {
        // CIBLE LA LIGNE 45 (Branche name == null)
        // On n'envoie PAS le paramètre "name" dans la requête.
        // Grâce à required=false, le contrôleur reçoit null.

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("description", "Desc")) // Pas de "name"
                .andExpect(status().isOk())
                .andExpect(view().name("story-form"))
                .andExpect(model().attribute("error", "Story name is required"));
    }
    @Test
    @DisplayName("POST Edit: Null Name (Missing Param)")
    void updateStory_NullName() throws Exception {
        // CIBLE LA LIGNE 91 (Branche name == null)

        Story s = new Story(BOARD_ID, "S", 1L, 0); s.setId(10L);
        when(storyRepo.find(10L)).thenReturn(s);

        // On n'envoie PAS le paramètre "name"
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/edit")
                        .param("column", "2"))
                .andExpect(status().isOk())
                .andExpect(view().name("story-form"))
                .andExpect(model().attribute("error", "Story name cannot be empty"));
    }

    @Test
    @DisplayName("POST Move: Bad Request (WIP)")
    void moveStory_BadRequest() throws Exception {
        doThrow(new IllegalStateException("Full")).when(storyService).moveStory(anyLong(), anyLong(), any(), any());

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/move")
                        .param("columnId", "2"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Full"));
    }
}