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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BoardController.class)
public class BoardControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private BoardController boardController; // Injection directe pour les tests hors MockMvc

    @MockBean private RepoFactory repoFactory;
    private BoardRepo boardRepo;
    private BoardColumnRepo columnRepo;
    private StoryRepo storyRepo;
    private SwimlaneRepo swimlaneRepo;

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
    }

    @Test
    void listBoards() throws Exception {
        when(boardRepo.findAll()).thenReturn(List.of(new Board("B1")));
        mockMvc.perform(get("/boards")).andExpect(status().isOk());
    }

    @Test
    void createBoard_Success() throws Exception {
        when(columnRepo.findByBoardId(anyLong())).thenReturn(Collections.emptyList());
        mockMvc.perform(post("/boards").param("name", "B").param("description", "D"))
                .andExpect(status().is3xxRedirection());
        verify(boardRepo).persist(any());
    }

    @Test
    void createBoard_EmptyName() throws Exception {
        mockMvc.perform(post("/boards").param("name", ""))
                .andExpect(status().is3xxRedirection());
        verify(boardRepo, never()).persist(any());
    }

    @Test
    @DisplayName("Test direct : create avec name=null (branche manquante)")
    void createBoard_DirectNullName() {
        // MockMvc ne permet pas facilement d'envoyer 'null' sur un paramètre requis,
        // mais le code le gère. On appelle donc la méthode directement.
        String result = boardController.create(null, "Description");
        assertEquals("redirect:/boards", result);
        verify(boardRepo, never()).persist(any());
    }

    @Test
    void createBoard_NullDescription() throws Exception {
        when(columnRepo.findByBoardId(anyLong())).thenReturn(Collections.emptyList());
        mockMvc.perform(post("/boards").param("name", "B"))
                .andExpect(status().is3xxRedirection());
        ArgumentCaptor<Board> captor = ArgumentCaptor.forClass(Board.class);
        verify(boardRepo).persist(captor.capture());
        assertNull(captor.getValue().getDescription());
    }

    @Test
    void viewBoard_Success() throws Exception {
        when(boardRepo.find(1L)).thenReturn(new Board("B"));
        when(columnRepo.findByBoardId(1L)).thenReturn(List.of(new BoardColumn(1L, "C", 1, 0)));
        when(swimlaneRepo.findByBoardId(1L)).thenReturn(List.of(new Swimlane(1L, "Default", 1)));
        mockMvc.perform(get("/boards/1")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Test view : avec stories pour déclencher les lambdas (Filter & Sort)")
    void viewBoard_WithStoriesAndSorting() throws Exception {
        long boardId = 1L;
        long colId = 10L;

        // Setup Board
        Board board = new Board("B");
        board.setId(boardId);
        when(boardRepo.find(boardId)).thenReturn(board);

        // Setup Column
        BoardColumn col = new BoardColumn(boardId, "Col", 1, 0);
        col.setId(colId);
        when(columnRepo.findByBoardId(boardId)).thenReturn(List.of(col));

        // Ensure there is at least one swimlane so defaultLaneId computation succeeds
        when(swimlaneRepo.findByBoardId(boardId)).thenReturn(List.of(new Swimlane(boardId, "Default", 1)));

        // Setup Stories
        // S1 : Position 2
        Story s1 = new Story(boardId, "Story 1", colId, 2);
        // S2 : Position 1 (Devrait être trié avant S1)
        Story s2 = new Story(boardId, "Story 2", colId, 1);
        // S3 : Autre colonne (Ne devrait pas être dans la liste de 'col')
        Story s3 = new Story(boardId, "Story 3", 99L, 0);

        when(storyRepo.findByBoard(boardId)).thenReturn(List.of(s1, s2, s3));

        mockMvc.perform(get("/boards/1"))
                .andExpect(status().isOk())
                // BoardController.view adds 'storiesBySwimlaneAndColumn' to the model
                .andExpect(model().attributeExists("storiesBySwimlaneAndColumn"));

        
    }

    @Test
    @DisplayName("Test view : doublons de colonnes pour déclencher la fonction de merge (a,b)->a")
    void viewBoard_DuplicateColumns_TriggersMergeFunction() throws Exception {
        long boardId = 1L;
        when(boardRepo.find(boardId)).thenReturn(new Board("B"));

        // Setup : La même instance de colonne renvoyée deux fois
        BoardColumn col = new BoardColumn(boardId, "Col", 1, 0);
        col.setId(10L);
        when(columnRepo.findByBoardId(boardId)).thenReturn(List.of(col, col));

        // Provide a default swimlane for the board view
        when(swimlaneRepo.findByBoardId(boardId)).thenReturn(List.of(new Swimlane(boardId, "Default", 1)));

        mockMvc.perform(get("/boards/1"))
                .andExpect(status().isOk());

        // Ce test couvre la lambda de fusion dans Collectors.toMap : (a, b) -> a
    }

    @Test
    void viewBoard_NotFound() throws Exception {
        when(boardRepo.find(99L)).thenReturn(null);
        mockMvc.perform(get("/boards/99")).andExpect(status().is3xxRedirection());
    }
}