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
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;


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
        // Default: no backlog column or backlog without WIP limit (for most tests)
        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.emptyList());
        when(storyRepo.findAll()).thenReturn(Collections.emptyList());
        when(swimlaneRepo.findByBoardId(BOARD_ID)).thenReturn(Collections.emptyList());
    }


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
    @DisplayName("POST Create : Succès")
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
                        .param("name", "") // Nom vide
                        .param("column", "10"))
                .andExpect(status().isOk()) // Reste sur le formulaire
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
    @DisplayName("POST Create : Erreur WIP Limit (Colonne pleine)")
    void create_WIPLimit() throws Exception {

        long backlogColumnId = 0L;
        BoardColumn backlogCol = new BoardColumn(BOARD_ID, "BACKLOG", 1, 1); // Max 1
        backlogCol.setId(backlogColumnId);


        when(columnRepo.findByBoardId(BOARD_ID)).thenReturn(List.of(backlogCol));

        when(storyRepo.findAll()).thenReturn(List.of(new Story(BOARD_ID, "Exist", backlogColumnId)));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", "Trop")
                        .param("column", "10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("error"));

        verify(storyRepo, never()).persist(any());
    }

    @Test
    @DisplayName("GET Edit : Affichage succès")
    void showEditForm_Success() throws Exception {
        when(storyRepo.find(10L)).thenReturn(new Story(BOARD_ID, "S"));
        mockMvc.perform(get("/boards/" + BOARD_ID + "/stories/10/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("story-form"));
    }

    @Test
    @DisplayName("GET Edit : Redirection si Story introuvable")
    void showEditForm_StoryNotFound() throws Exception {
        when(storyRepo.find(anyLong())).thenReturn(null);
        mockMvc.perform(get("/boards/" + BOARD_ID + "/stories/999/edit"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("POST Update : Succès")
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
    @DisplayName("POST Update : Erreur si Nom Vide")
    void update_EmptyName() throws Exception {
        Story s = new Story(BOARD_ID, "Old", 5L); s.setId(10L);
        when(storyRepo.find(10L)).thenReturn(s);

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/edit")
                        .param("name", "") // Vide
                        .param("column", "5"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("error"));
    }

    @Test
    @DisplayName("POST Update : Erreur WIP Limit lors du changement de colonne")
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
                .andExpect(status().isOk()) // Reste sur le formulaire
                .andExpect(model().attributeExists("error"));

        verify(storyRepo, never()).persist(any());
    }

    @Test
    @DisplayName("POST Update : Redirection si Story introuvable")
    void update_StoryNotFound() throws Exception {
        when(storyRepo.find(anyLong())).thenReturn(null);
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/999/edit")
                        .param("name", "S"))
                .andExpect(status().is3xxRedirection());
    }


    @Test
    @DisplayName("POST Delete : Succès")
    void delete_Success() throws Exception {
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/10/delete"))
                .andExpect(status().is3xxRedirection());
        verify(storyRepo).remove(10L);
    }

    @Test
    @DisplayName("POST Move : Succès")
    void move_Success() throws Exception {
        Story s = new Story(BOARD_ID, "S"); s.setId(100L);
        when(storyRepo.find(100L)).thenReturn(s);
        when(columnRepo.find(5L)).thenReturn(new BoardColumn(BOARD_ID, "C", 1, 0));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/100/move")
                        .param("columnId", "5"))
                .andExpect(status().isOk());
        verify(storyRepo).persist(s);
    }

    @Test
    @DisplayName("POST Move : Erreur 404 si Story ou Colonne introuvable")
    void move_NotFound() throws Exception {
        when(storyRepo.find(anyLong())).thenReturn(null); // Story pas trouvée
        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/999/move")
                        .param("columnId", "5"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST Move : Erreur 400 si Colonne Pleine")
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
    @DisplayName("POST Create : Succès avec Description")
    void create_WithDescription_Success() throws Exception {

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories")
                        .param("name", "Story Desc")
                        .param("description", "Une description de test")
                        .param("column", "10"))
                .andExpect(status().is3xxRedirection());


        ArgumentCaptor<Story> argument = ArgumentCaptor.forClass(Story.class);
        verify(storyRepo).persist(argument.capture());


        assertEquals("Une description de test", argument.getValue().getDescription());
    }

    @Test
    @DisplayName("POST Update : Succès avec modification Description")
    void update_WithDescription_Success() throws Exception {
        Story s = new Story(BOARD_ID, "Old", 5L);
        s.setId(20L);
        s.setDescription("Old Desc");
        when(storyRepo.find(20L)).thenReturn(s);


        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/20/edit")
                        .param("name", "Updated")
                        .param("description", "Nouvelle description")
                        .param("column", "5"))
                .andExpect(status().is3xxRedirection());


        verify(storyRepo).persist(s);
        assertEquals("Nouvelle description", s.getDescription());
    }
    @Test
    @DisplayName("POST Move : Réorganisation interne (Monter une story)")
    void move_ReorderInsideColumn_MoveUp() throws Exception {

        long colId = 1L;
        Story s1 = new Story(BOARD_ID, "S1", colId, 1); s1.setId(101L);
        Story s2 = new Story(BOARD_ID, "S2", colId, 2); s2.setId(102L);
        Story s3 = new Story(BOARD_ID, "S3", colId, 3); s3.setId(103L); // Celle qu'on bouge


        when(storyRepo.find(103L)).thenReturn(s3);
        when(columnRepo.find(colId)).thenReturn(new BoardColumn(BOARD_ID, "Col1", 1, 0));
        when(storyRepo.findAll()).thenReturn(List.of(s1, s2, s3));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/103/move")
                        .param("columnId", String.valueOf(colId))
                        .param("position", "1")) // On la veut en haut
                .andExpect(status().isOk());


        verify(storyRepo, atLeastOnce()).persist(s3);
        verify(storyRepo, atLeastOnce()).persist(s1);
        verify(storyRepo, atLeastOnce()).persist(s2);
    }

    @Test
    @DisplayName("POST Move : Réorganisation interne (Descendre une story)")
    void move_ReorderInsideColumn_MoveDown() throws Exception {

        long colId = 1L;
        Story s1 = new Story(BOARD_ID, "S1", colId, 1); s1.setId(101L); // Celle qu'on bouge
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
    @DisplayName("POST Move : Changement colonne avec décalage des autres")
    void move_DifferentColumn_ShiftOthers() throws Exception {

        long oldColId = 1L;
        long newColId = 2L;

        Story s1 = new Story(BOARD_ID, "S1", oldColId, 1); s1.setId(101L);
        Story s2 = new Story(BOARD_ID, "S2", oldColId, 2); s2.setId(102L);
        Story s3 = new Story(BOARD_ID, "S3", oldColId, 3); s3.setId(103L);
        when(storyRepo.find(102L)).thenReturn(s2);
        when(columnRepo.find(newColId)).thenReturn(new BoardColumn(BOARD_ID, "Col2", 2, 0));
        when(storyRepo.findAll()).thenReturn(List.of(s1, s2, s3));

        mockMvc.perform(post("/boards/" + BOARD_ID + "/stories/102/move")
                        .param("columnId", String.valueOf(newColId)))
                .andExpect(status().isOk());


        verify(storyRepo, atLeastOnce()).persist(s3);
    }
}