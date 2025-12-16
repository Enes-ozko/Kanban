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
import org.springframework.web.servlet.view.RedirectView;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    @Autowired
    private SwimlaneController controller;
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
    @DisplayName("POST Create: Insert before last swimlane (Cover 'if lastSwimlane != null' branch)")
    void create_WithExistingSwimlanes() throws Exception {
        Swimlane existing = new Swimlane(BOARD_ID, "Existing", 1);
        existing.setId(10L);
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.singletonList(existing));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes")
                        .param("name", "New Inserted"))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo).persist(existing);
        assert(existing.getPosition() == 2);
        verify(swimlaneRepo).persist(argThat(s -> s.getName().equals("New Inserted") && s.getPosition() == 1));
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
    @DisplayName("POST Create: Direct call with null name covers null check branch")
    void create_DirectCall_NullName() {
        RedirectView result = controller.create(BOARD_ID, null);
        assertEquals("/boards/" + BOARD_ID, result.getUrl());
        verify(swimlaneRepo, never()).persist(any());
    }



    @Test
    @DisplayName("POST Move: Move lane down (Simple case)")
    void move_ReorderDown() throws Exception {
        Swimlane lane1 = new Swimlane(BOARD_ID, "L1", 1); lane1.setId(1L);
        Swimlane lane2 = new Swimlane(BOARD_ID, "L2", 2); lane2.setId(2L);
        Swimlane lane3 = new Swimlane(BOARD_ID, "L3", 3); lane3.setId(3L);

        when(swimlaneRepo.find(1L)).thenReturn(lane1);
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Arrays.asList(lane1, lane2, lane3));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/1/move")
                        .param("newPosition", "3"))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo).persist(argThat(s -> s.getId() == 2L && s.getPosition() == 1));
        verify(swimlaneRepo).persist(argThat(s -> s.getId() == 3L && s.getPosition() == 2));
        verify(swimlaneRepo).persist(argThat(s -> s.getId() == 1L && s.getPosition() == 3));
    }


    @Test
    @DisplayName("POST Move: Move Down with Outliers (Covers complex logic branches in filters)")
    void move_ReorderDown_WithOutliers() throws Exception {

        Swimlane l1 = new Swimlane(BOARD_ID, "L1", 1); l1.setId(1L);
        Swimlane l2 = new Swimlane(BOARD_ID, "L2", 2); l2.setId(2L);
        Swimlane l3 = new Swimlane(BOARD_ID, "L3", 3); l3.setId(3L);
        Swimlane l4 = new Swimlane(BOARD_ID, "L4", 4); l4.setId(4L);

        when(swimlaneRepo.find(2L)).thenReturn(l2);
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Arrays.asList(l1, l2, l3, l4));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/2/move")
                        .param("newPosition", "3"))
                .andExpect(status().is3xxRedirection());


        verify(swimlaneRepo).persist(argThat(s -> s.getId() == 3L && s.getPosition() == 2));

        verify(swimlaneRepo).persist(argThat(s -> s.getId() == 2L && s.getPosition() == 3));

        verify(swimlaneRepo, never()).persist(l1);
        verify(swimlaneRepo, never()).persist(l4);
    }

    @Test
    @DisplayName("POST Move: Move lane up (Simple case)")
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
    @DisplayName("POST Move: Move Up with Outliers (Covers complex logic branches in filters)")
    void move_ReorderUp_WithOutliers() throws Exception {

        Swimlane l1 = new Swimlane(BOARD_ID, "L1", 1); l1.setId(1L);
        Swimlane l2 = new Swimlane(BOARD_ID, "L2", 2); l2.setId(2L);
        Swimlane l3 = new Swimlane(BOARD_ID, "L3", 3); l3.setId(3L);
        Swimlane l4 = new Swimlane(BOARD_ID, "L4", 4); l4.setId(4L);

        when(swimlaneRepo.find(3L)).thenReturn(l3);
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Arrays.asList(l1, l2, l3, l4));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/3/move")
                        .param("newPosition", "2"))
                .andExpect(status().is3xxRedirection());

        // L2 monte (2 -> 3)
        verify(swimlaneRepo).persist(argThat(s -> s.getId() == 2L && s.getPosition() == 3));
        // L3 descend (3 -> 2)
        verify(swimlaneRepo).persist(argThat(s -> s.getId() == 3L && s.getPosition() == 2));
        // L1 et L4 intacts
        verify(swimlaneRepo, never()).persist(l1);
        verify(swimlaneRepo, never()).persist(l4);
    }

    @Test
    @DisplayName("POST Move: Fail when swimlane not found")
    void move_NotFound() throws Exception {
        when(swimlaneRepo.find(999L)).thenReturn(null);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/999/move")
                        .param("newPosition", "2"))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo, never()).persist(any());
    }

    @Test
    @DisplayName("POST Move: Fail when Board ID mismatch")
    void move_BoardMismatch() throws Exception {
        Swimlane otherBoardLane = new Swimlane(999L, "Other", 1);
        otherBoardLane.setId(1L);
        when(swimlaneRepo.find(1L)).thenReturn(otherBoardLane);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/1/move")
                        .param("newPosition", "2"))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo, never()).persist(any());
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
    @DisplayName("GET Edit form: redirect when swimlane not found")
    void showEditForm_NotFound() throws Exception {
        when(swimlaneRepo.find(anyLong())).thenReturn(null);

        mockMvc.perform(get("/boards/" + BOARD_ID + "/swimlanes/edit/999"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("GET Edit Form: Fail when Board ID mismatch")
    void showEditForm_BoardMismatch() throws Exception {
        Swimlane otherBoardLane = new Swimlane(999L, "Other", 1);
        otherBoardLane.setId(1L);
        when(swimlaneRepo.find(1L)).thenReturn(otherBoardLane);

        mockMvc.perform(get("/boards/" + BOARD_ID + "/swimlanes/edit/1"))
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
    @DisplayName("POST Edit: Fail when swimlane not found")
    void edit_NotFound() throws Exception {
        when(swimlaneRepo.find(999L)).thenReturn(null);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/999/edit")
                        .param("name", "New Name"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("POST Edit: Fail when Board ID mismatch")
    void edit_BoardMismatch() throws Exception {
        Swimlane otherBoardLane = new Swimlane(999L, "Other", 1);
        otherBoardLane.setId(1L);
        when(swimlaneRepo.find(1L)).thenReturn(otherBoardLane);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/1/edit")
                        .param("name", "New Name"))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo, never()).persist(any());
    }


    @Test
    @DisplayName("POST Edit: Direct call with null name covers null check branch")
    void edit_DirectCall_NullName() {
        Swimlane lane = new Swimlane(BOARD_ID, "Old", 1);
        lane.setId(5L);
        when(swimlaneRepo.find(5L)).thenReturn(lane);

        RedirectView result = controller.editSwimlane(BOARD_ID, 5L, null);

        assertEquals("/boards/" + BOARD_ID, result.getUrl());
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
    @DisplayName("POST Delete: Success when stories exist but in DIFFERENT swimlane")
    void delete_Success_WithStoriesInOtherLane() throws Exception {
        Swimlane lane1 = new Swimlane(BOARD_ID, "L1", 1); lane1.setId(1L);
        when(swimlaneRepo.find(1L)).thenReturn(lane1);
        Story storyOther = new Story(BOARD_ID, "S_Other", 123L, 0);
        storyOther.setSwimlaneId(2L); // Pas 1L
        when(storyRepo.findByBoard(BOARD_ID)).thenReturn(Collections.singletonList(storyOther));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/1/delete"))
                .andExpect(status().is3xxRedirection());
        verify(swimlaneRepo).remove(1L);
    }

    @Test
    @DisplayName("POST Delete: redirect when lane not found")
    void delete_NotFound() throws Exception {
        when(swimlaneRepo.find(anyLong())).thenReturn(null);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/999/delete"))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo, never()).remove(anyLong());
    }

    @Test
    @DisplayName("POST Delete: Fail when Board ID mismatch")
    void delete_BoardMismatch() throws Exception {
        Swimlane otherBoardLane = new Swimlane(999L, "Other", 1);
        otherBoardLane.setId(1L);
        when(swimlaneRepo.find(1L)).thenReturn(otherBoardLane);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/swimlanes/1/delete"))
                .andExpect(status().is3xxRedirection());

        verify(swimlaneRepo, never()).remove(anyLong());
    }
}