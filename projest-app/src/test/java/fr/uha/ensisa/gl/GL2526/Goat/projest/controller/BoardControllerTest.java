package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardColumnRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BoardController.class)
public class BoardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RepoFactory repoFactory;

    private BoardRepo boardRepo;
    private BoardColumnRepo boardColumnRepo;
    private StoryRepo storyRepo;

    @BeforeEach
    void setUp() {
        boardRepo = mock(BoardRepo.class);
        boardColumnRepo = mock(BoardColumnRepo.class);
        storyRepo = mock(StoryRepo.class);

        when(repoFactory.getBoardRepo()).thenReturn(boardRepo);
        when(repoFactory.getBoardColumnRepo()).thenReturn(boardColumnRepo);
        when(repoFactory.getStoryRepo()).thenReturn(storyRepo);
    }

    @Test
    @DisplayName("GET /boards : doit retourner la liste")
    void testList() throws Exception {
        List<Board> boards = Arrays.asList(new Board("B1"), new Board("B2"));
        when(boardRepo.findAll()).thenReturn(boards);

        mockMvc.perform(get("/boards"))
                .andExpect(status().isOk())
                .andExpect(view().name("boards"))
                .andExpect(model().attribute("boards", boards));
    }

    @Test
    @DisplayName("POST /boards : Nom vide -> Redirection sans créer")
    void testCreate_EmptyName() throws Exception {
        mockMvc.perform(post("/boards").param("name", "").param("description", "D"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/boards"));
        verify(boardRepo, never()).persist(any());
    }


    @Test
    @DisplayName("POST /boards : Description NULL -> Doit passer null au constructeur")
    void testCreate_NullDescription() throws Exception {
        when(boardColumnRepo.findByBoardId(anyLong())).thenReturn(Collections.emptyList());

        mockMvc.perform(post("/boards")
                        .param("name", "Board No Desc"))

                .andExpect(status().is3xxRedirection());

        ArgumentCaptor<Board> boardCaptor = ArgumentCaptor.forClass(Board.class);
        verify(boardRepo).persist(boardCaptor.capture());
        assertNull(boardCaptor.getValue().getDescription(), "La description devrait être null");
    }

    @Test
    @DisplayName("POST /boards : Description avec espaces -> Doit trimmer")
    void testCreate_TrimDescription() throws Exception {
        when(boardColumnRepo.findByBoardId(anyLong())).thenReturn(Collections.emptyList());

        mockMvc.perform(post("/boards")
                        .param("name", "Board Trim")
                        .param("description", "  My Desc  "))
                .andExpect(status().is3xxRedirection());

        ArgumentCaptor<Board> boardCaptor = ArgumentCaptor.forClass(Board.class);
        verify(boardRepo).persist(boardCaptor.capture());
        assertEquals("My Desc", boardCaptor.getValue().getDescription(), "La description devrait être trimmée");
    }


    @Test
    @DisplayName("GET /boards/{id} : Stories existent déjà -> Ne pas en créer (seedDemoStories return early)")
    void testView_StoriesAlreadyExist() throws Exception {
        long boardId = 1L;
        when(boardRepo.find(boardId)).thenReturn(new Board("B1"));
        when(boardColumnRepo.findByBoardId(boardId)).thenReturn(List.of(new BoardColumn(boardId, "C1", 1)));
        when(storyRepo.findByBoard(boardId)).thenReturn(List.of(new Story(boardId, "Existing Story", 1L)));

        mockMvc.perform(get("/boards/" + boardId))
                .andExpect(status().isOk());

        verify(storyRepo, never()).persist(any(Story.class));
    }

    @Test
    @DisplayName("GET /boards/{id} : Aucune colonne -> Ne pas créer de stories (seedDemoStories branch 2)")
    void testView_NoColumns_SoNoSeed() throws Exception {
        long boardId = 1L;
        when(boardRepo.find(boardId)).thenReturn(new Board("B1"));
        when(storyRepo.findByBoard(boardId)).thenReturn(Collections.emptyList()); // Pas de stories
        when(boardColumnRepo.findByBoardId(boardId))
                .thenReturn(List.of(new BoardColumn(boardId, "C1", 1))) // 1er appel
                .thenReturn(Collections.emptyList());

        mockMvc.perform(get("/boards/" + boardId))
                .andExpect(status().isOk());

        verify(storyRepo, never()).persist(any(Story.class));
    }



    @Test
    @DisplayName("GET /boards/{id} : Doublons de colonnes -> Déclenche la lambda de fusion (a,b) -> a")
    void testView_DuplicateColumns_TriggerMergeFunction() throws Exception {
        long boardId = 1L;
        when(boardRepo.find(boardId)).thenReturn(new Board("B1"));
        when(storyRepo.findByBoard(boardId)).thenReturn(Collections.emptyList());

        BoardColumn col1 = new BoardColumn(boardId, "Col", 1);
        col1.setId(10L);
        List<BoardColumn> duplicateCols = Arrays.asList(col1, col1);

        when(boardColumnRepo.findByBoardId(boardId)).thenReturn(duplicateCols);

        mockMvc.perform(get("/boards/" + boardId))
                .andExpect(status().isOk());


    }


    @Test
    @DisplayName("POST Move : Succès")
    void testMoveStory_Success() throws Exception {
        long boardId = 1L;
        long storyId = 10L;
        long colId = 20L;
        Story s = new Story(boardId, "S", 1L);
        s.setId(storyId);
        BoardColumn c = new BoardColumn(boardId, "C", 2);
        c.setId(colId);

        when(storyRepo.find(storyId)).thenReturn(s);
        when(boardColumnRepo.find(colId)).thenReturn(c);

        mockMvc.perform(post("/boards/1/stories/10/move").param("columnId", "20"))
                .andExpect(status().isOk());

        assertEquals(colId, s.getColumnId());
        verify(storyRepo).persist(s);
    }
}