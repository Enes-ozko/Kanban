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
    void viewBoard_NotFound() throws Exception {
        when(boardRepo.find(99L)).thenReturn(null);
        mockMvc.perform(get("/boards/99")).andExpect(status().is3xxRedirection());
    }
}