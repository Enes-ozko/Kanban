package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.ModelAndView;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardColumnRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

public class StoryControllerTest {

    private static final long TEST_BOARD_ID = 1L;

    @Mock private RepoFactory mockRepoFactory;
    @Mock private BoardRepo mockBoardRepo;
    @Mock private StoryRepo mockStoryRepo;
    @Mock private BoardColumnRepo mockColumnRepo;

    @InjectMocks
    private StoryController sut;

    // Objets de données réels (Style collègue)
    private final Board board = new Board("Test Board");
    private final BoardColumn colToDo = new BoardColumn(TEST_BOARD_ID, "To Do", 1, 0); // Illimité
    private final BoardColumn colDone = new BoardColumn(TEST_BOARD_ID, "Done", 2, 1); // Max 1

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        when(mockRepoFactory.getBoardRepo()).thenReturn(mockBoardRepo);
        when(mockRepoFactory.getStoryRepo()).thenReturn(mockStoryRepo);
        when(mockRepoFactory.getBoardColumnRepo()).thenReturn(mockColumnRepo);

        // Config IDs
        board.setId(TEST_BOARD_ID);
        colToDo.setId(10L);
        colDone.setId(20L);

        // Comportement par défaut (Succès)
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(board);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(colToDo, colDone));
        when(mockColumnRepo.find(colToDo.getId())).thenReturn(colToDo);
        when(mockColumnRepo.find(colDone.getId())).thenReturn(colDone);
        when(mockStoryRepo.findAll()).thenReturn(Collections.emptyList());
    }

    // ==========================================
    // 1. TESTS AFFICHAGE (GET)
    // ==========================================

    @Test
    @DisplayName("GET Create: Succès")
    void showCreateForm_success() {
        ModelAndView res = sut.showCreateForm(TEST_BOARD_ID);
        assertEquals("story-form", res.getViewName());
    }

    @Test
    @DisplayName("GET Create: Redirection si Board inexistant")
    void showCreateForm_boardNotFound() {
        when(mockBoardRepo.find(99L)).thenReturn(null);
        ModelAndView res = sut.showCreateForm(99L);
        assertEquals("redirect:/boards", res.getViewName());
    }

    @Test
    @DisplayName("GET Edit: Succès")
    void showEditForm_success() {
        Story s = new Story(TEST_BOARD_ID, "S"); s.setId(100L);
        when(mockStoryRepo.find(100L)).thenReturn(s);

        ModelAndView res = sut.showEditForm(TEST_BOARD_ID, 100L);
        assertEquals("story-form", res.getViewName());
    }

    @Test
    @DisplayName("GET Edit: Redirection si Story inexistante")
    void showEditForm_storyNotFound() {
        when(mockStoryRepo.find(anyLong())).thenReturn(null);
        ModelAndView res = sut.showEditForm(TEST_BOARD_ID, 999L);
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, res.getViewName());
    }

    // ==========================================
    // 2. TESTS CREATION (POST)
    // ==========================================

    @Test
    @DisplayName("POST Create: Succès")
    void create_success() {
        ModelAndView res = sut.createStory(TEST_BOARD_ID, "New Story", colToDo.getId());
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, res.getViewName());
        verify(mockStoryRepo).persist(any(Story.class));
    }

    @Test
    @DisplayName("POST Create: Echec si nom vide")
    void create_emptyName() {
        ModelAndView res = sut.createStory(TEST_BOARD_ID, "   ", colToDo.getId());
        assertEquals("story-form", res.getViewName());
        verify(mockStoryRepo, never()).persist(any());
    }

    @Test
    @DisplayName("POST Create: Echec si Colonne Pleine (WIP)")
    void create_columnFull() {
        // La colonne DONE a une limite de 1. On simule qu'elle est pleine.
        Story existing = new Story(TEST_BOARD_ID, "Exist", colDone.getId());
        when(mockStoryRepo.findAll()).thenReturn(Collections.singletonList(existing));

        ModelAndView res = sut.createStory(TEST_BOARD_ID, "Too Much", colDone.getId());

        assertEquals("story-form", res.getViewName());
        assertTrue(res.getModel().containsKey("error"), "Doit avoir une erreur WIP");
        verify(mockStoryRepo, never()).persist(any());
    }

    @Test
    @DisplayName("POST Create: Redirection si Board inexistant")
    void create_boardNotFound() {
        when(mockBoardRepo.find(99L)).thenReturn(null);
        ModelAndView res = sut.createStory(99L, "S", colToDo.getId());
        assertEquals("redirect:/boards", res.getViewName());
    }

    // ==========================================
    // 3. TESTS MODIFICATION (POST)
    // ==========================================

    @Test
    @DisplayName("POST Edit: Succès")
    void edit_success() {
        Story s = new Story(TEST_BOARD_ID, "Old", colToDo.getId()); s.setId(100L);
        when(mockStoryRepo.find(100L)).thenReturn(s);

        ModelAndView res = sut.updateStory(TEST_BOARD_ID, 100L, "New", colToDo.getId());
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, res.getViewName());
        assertEquals("New", s.getName());
    }

    @Test
    @DisplayName("POST Edit: Echec si nom vide")
    void edit_emptyName() {
        Story s = new Story(TEST_BOARD_ID, "Old", colToDo.getId()); s.setId(100L);
        when(mockStoryRepo.find(100L)).thenReturn(s);

        ModelAndView res = sut.updateStory(TEST_BOARD_ID, 100L, "", colToDo.getId());
        assertEquals("story-form", res.getViewName());
        assertTrue(res.getModel().containsKey("error"));
    }

    @Test
    @DisplayName("POST Edit: Echec si Colonne Pleine (WIP Limit)")
    void edit_columnFull() {
        // Story à déplacer (actuellement dans ToDo)
        Story current = new Story(TEST_BOARD_ID, "Move", colToDo.getId()); current.setId(100L);

        // Story qui bloque (déjà dans Done)
        Story blocker = new Story(TEST_BOARD_ID, "Block", colDone.getId()); blocker.setId(200L);

        // Story "Bruit" (Autre board, Autre colonne) pour tester les filtres Lambda
        Story noise = new Story(99L, "Noise", 99L); noise.setId(300L);

        when(mockStoryRepo.find(100L)).thenReturn(current);

        // Simulation DB avec plusieurs éléments pour bien tester le stream.filter
        List<Story> list = Arrays.asList(current, blocker, noise);
        when(mockStoryRepo.findAll()).thenReturn(list);
        when(mockStoryRepo.findByBoard(TEST_BOARD_ID)).thenReturn(list);

        ModelAndView res = sut.updateStory(TEST_BOARD_ID, 100L, "New", colDone.getId());

        assertEquals("story-form", res.getViewName());
        assertTrue(res.getModel().containsKey("error"));
        assertEquals(colToDo.getId(), current.getColumnId()); // Pas bougé
    }

    @Test
    @DisplayName("POST Edit: Redirection si Story inexistante")
    void edit_storyNotFound() {
        when(mockStoryRepo.find(anyLong())).thenReturn(null);
        ModelAndView res = sut.updateStory(TEST_BOARD_ID, 999L, "S", 0L);
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, res.getViewName());
    }

    // ==========================================
    // 4. TESTS DELETE & MOVE
    // ==========================================

    @Test
    @DisplayName("POST Delete: Succès")
    void delete_success() {
        ModelAndView res = sut.deleteStory(TEST_BOARD_ID, 123L);
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, res.getViewName());
        verify(mockStoryRepo).remove(123L);
    }

    @Test
    @DisplayName("POST Move: Succès")
    void move_success() {
        Story s = new Story(TEST_BOARD_ID, "S"); s.setId(50L);
        when(mockStoryRepo.find(50L)).thenReturn(s);
        // Pas de limite sur ToDo, liste vide
        when(mockStoryRepo.findAll()).thenReturn(Collections.singletonList(s));

        ResponseEntity<String> res = sut.moveStory(TEST_BOARD_ID, 50L, colToDo.getId());
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(colToDo.getId(), s.getColumnId());
    }

    @Test
    @DisplayName("POST Move: Echec 404 si Story ou Colonne introuvable")
    void move_notFound() {
        // Cas Story null
        when(mockStoryRepo.find(anyLong())).thenReturn(null);
        ResponseEntity<String> r1 = sut.moveStory(TEST_BOARD_ID, 99L, colToDo.getId());
        assertEquals(HttpStatus.NOT_FOUND, r1.getStatusCode());

        // Cas Colonne null
        Story s = new Story(TEST_BOARD_ID, "S");
        when(mockStoryRepo.find(50L)).thenReturn(s);
        when(mockColumnRepo.find(999L)).thenReturn(null);

        ResponseEntity<String> r2 = sut.moveStory(TEST_BOARD_ID, 50L, 999L);
        assertEquals(HttpStatus.NOT_FOUND, r2.getStatusCode());
    }

    @Test
    @DisplayName("POST Move: Echec 400 si Colonne Pleine")
    void move_columnFull() {
        // Story à déplacer
        Story current = new Story(TEST_BOARD_ID, "M", colToDo.getId()); current.setId(100L);
        // Blocker dans Done (Max 1)
        Story blocker = new Story(TEST_BOARD_ID, "B", colDone.getId()); blocker.setId(200L);

        when(mockStoryRepo.find(100L)).thenReturn(current);
        List<Story> list = Arrays.asList(current, blocker);
        when(mockStoryRepo.findAll()).thenReturn(list);

        ResponseEntity<String> res = sut.moveStory(TEST_BOARD_ID, 100L, colDone.getId());
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        assertEquals("Column is full", res.getBody());
    }
}