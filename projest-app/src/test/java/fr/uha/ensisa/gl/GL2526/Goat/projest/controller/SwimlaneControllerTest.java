package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Swimlane;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.SwimlaneRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(SwimlaneController.class)
public class SwimlaneControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RepoFactory repoFactory;

    private SwimlaneRepo swimlaneRepo;
    private StoryRepo storyRepo;

    private static final long BOARD_ID = 1L;

    @BeforeEach
    void setUp() {
        swimlaneRepo = mock(SwimlaneRepo.class);
        when(repoFactory.getSwimlaneRepo()).thenReturn(swimlaneRepo);

        storyRepo = mock(StoryRepo.class);
        when(repoFactory.getStoryRepo()).thenReturn(storyRepo);
        when(storyRepo.findByBoard(BOARD_ID)).thenReturn(Collections.emptyList());
    }

    @Test
    @DisplayName("POST Create: success with valid name")
    void create_Success() throws Exception {
        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes")
                        .param("name", "Frontend"))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo, atLeastOnce()).persist(any(Swimlane.class));
    }

    @Test
    @DisplayName("POST Create: blank name redirects without persisting")
    void create_BlankName() throws Exception {
        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes")
                        .param("name", " "))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo, never()).persist(any());
    }

    @Test
    @DisplayName("GET Edit form: success when swimlane exists for board")
    void showEditForm_Success() throws Exception {
        Swimlane lane = new Swimlane(BOARD_ID, "Lane A", 1);
        lane.setId(10L);
        when(swimlaneRepo.find(10L)).thenReturn(lane);

        mockMvc.perform(get("/boards/" + BOARD_ID + "/swimlanes/edit/10"))
                .andExpect(status().isOk())
                .andExpect(view().name("swimlane-edit"));
    }

    @Test
    @DisplayName("GET Edit form: redirect when swimlane not found or board mismatch")
    void showEditForm_NotFound() throws Exception {
        when(swimlaneRepo.find(anyLong())).thenReturn(null);

        mockMvc.perform(get("/boards/" + BOARD_ID + "/swimlanes/edit/999"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("POST Edit: success updates name")
    void edit_Success() throws Exception {
        Swimlane lane = new Swimlane(BOARD_ID, "Old", 1);
        lane.setId(5L);
        when(swimlaneRepo.find(5L)).thenReturn(lane);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/5/edit")
                        .param("name", "New Name"))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo).persist(lane);
    }

    @Test
    @DisplayName("POST Edit: blank name just redirects, no persist")
    void edit_BlankName() throws Exception {
        Swimlane lane = new Swimlane(BOARD_ID, "Old", 1);
        lane.setId(5L);
        when(swimlaneRepo.find(5L)).thenReturn(lane);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/5/edit")
                        .param("name", ""))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo, never()).persist(any());
    }

    @Test
    @DisplayName("POST Move: move lane up and shift others down")
    void move_ReorderUp() throws Exception {
        Swimlane lane1 = new Swimlane(BOARD_ID, "L1", 1); lane1.setId(1L);
        Swimlane lane2 = new Swimlane(BOARD_ID, "L2", 2); lane2.setId(2L);
        Swimlane lane3 = new Swimlane(BOARD_ID, "L3", 3); lane3.setId(3L);

        when(swimlaneRepo.find(3L)).thenReturn(lane3);
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Arrays.asList(lane1, lane2, lane3));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/3/move")
                        .param("newPosition", "1"))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo, atLeastOnce()).persist(lane1);
        verify(swimlaneRepo, atLeastOnce()).persist(lane2);
        verify(swimlaneRepo, atLeastOnce()).persist(lane3);
    }

    @Test
    @DisplayName("POST Move: same position is a no-op redirect")
    void move_SamePosition() throws Exception {
        Swimlane lane = new Swimlane(BOARD_ID, "L1", 1); lane.setId(1L);
        when(swimlaneRepo.find(1L)).thenReturn(lane);
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.singletonList(lane));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/1/move")
                        .param("newPosition", "1"))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo, never()).persist(any());
    }

    @Test
    @DisplayName("POST Delete: removes lane and shifts positions of following lanes")
    void delete_Success() throws Exception {
        Swimlane lane1 = new Swimlane(BOARD_ID, "L1", 1); lane1.setId(1L);
        Swimlane lane2 = new Swimlane(BOARD_ID, "L2", 2); lane2.setId(2L);

        when(swimlaneRepo.find(1L)).thenReturn(lane1);
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Arrays.asList(lane1, lane2));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/1/delete"))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo).remove(1L);
        verify(swimlaneRepo, atLeastOnce()).persist(lane2);
    }

    @Test
    @DisplayName("POST Delete: blocked when lane contains stories")
    void delete_BlockedWhenLaneHasStories() throws Exception {
        Swimlane lane1 = new Swimlane(BOARD_ID, "L1", 1); lane1.setId(1L);
        when(swimlaneRepo.find(1L)).thenReturn(lane1);

        Story story = new Story(BOARD_ID, "S1", 123L, 0);
        story.setSwimlaneId(1L);
        when(storyRepo.findByBoard(BOARD_ID)).thenReturn(Collections.singletonList(story));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/1/delete"))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo, never()).remove(anyLong());
    }

    @Test
    @DisplayName("POST Delete: redirect when lane not found")
    void delete_NotFound() throws Exception {
        when(swimlaneRepo.find(anyLong())).thenReturn(null);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/999/delete"))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo, never()).remove(anyLong());
    }
}
