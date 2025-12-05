package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import org.mockito.MockitoAnnotations;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.http.ResponseEntity; // N'oubliez pas cet import !
import org.springframework.http.HttpStatus;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardColumnRepo; // Import ajouté
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;

import java.util.Collections;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class StoryControllerTest {

    private static final long TEST_BOARD_ID = 1L;
    private static final long COLUMN_BACKLOG_ID = 0L;

    @Mock
    private RepoFactory mockRepoFactory;

    @Mock
    private BoardRepo mockBoardRepo;

    @Mock
    private StoryRepo mockStoryRepo;

    @Mock
    private BoardColumnRepo mockBoardColumnRepo;

    @InjectMocks
    private StoryController sut;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        when(mockRepoFactory.getBoardRepo()).thenReturn(mockBoardRepo);
        when(mockRepoFactory.getStoryRepo()).thenReturn(mockStoryRepo);
        when(mockRepoFactory.getBoardColumnRepo()).thenReturn(mockBoardColumnRepo);
        when(mockBoardColumnRepo.findByBoardId(anyLong())).thenReturn(Collections.emptyList());
    }

    @Test
    @DisplayName("UT_01: Doit afficher le formulaire de création si le board existe")
    void showCreateForm_should_return_view_with_model() {
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(new Board("Test Board"));

        ModelAndView result = sut.showCreateForm(TEST_BOARD_ID);

        assertEquals("story-form", result.getViewName());
        assertTrue(result.getModel().containsKey("board"));
        assertTrue(result.getModel().containsKey("columns"));
    }

    @Test
    @DisplayName("UT_02: Doit rediriger vers la liste des boards si le board n'existe pas (GET)")
    void showCreateForm_should_redirect_if_board_missing() {
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(null);

        ModelAndView result = sut.showCreateForm(TEST_BOARD_ID);

        assertEquals("redirect:/boards", result.getViewName());
    }

    @Test
    @DisplayName("UT_03: Doit créer et persister une Story valide")
    void createStory_should_persist_and_redirect() {

        String storyName = "Nouvelle fonctionnalité";
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(new Board("Test Board"));


        ModelAndView result = sut.createStory(TEST_BOARD_ID, storyName, COLUMN_BACKLOG_ID);

        assertEquals("redirect:/boards/" + TEST_BOARD_ID, result.getViewName());
        verify(mockStoryRepo, times(1)).persist(any(Story.class));
    }

    @Test
    @DisplayName("UT_04: Ne doit pas créer de Story si le nom est vide (Validation)")
    void createStory_should_fail_if_name_is_blank() {
        String emptyName = "   ";
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(new Board("Test Board"));

        ModelAndView result = sut.createStory(TEST_BOARD_ID, emptyName, COLUMN_BACKLOG_ID);

        assertEquals("story-form", result.getViewName());
        assertTrue(result.getModel().containsKey("error"), "Un message d'erreur doit être présent");
        verify(mockStoryRepo, never()).persist(any(Story.class));
    }

    @Test
    @DisplayName("UT_05: Doit rediriger vers la liste des boards si le board n'existe pas (POST)")
    void createStory_should_redirect_if_board_missing() {
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(null);

        ModelAndView result = sut.createStory(TEST_BOARD_ID, "Story Fantôme", COLUMN_BACKLOG_ID);

        assertEquals("redirect:/boards", result.getViewName());
        verify(mockStoryRepo, never()).persist(any());
    }

    @Test
    @DisplayName("UT_06: moveStory - Doit trouver la colonne cible et déplacer la story")
    void moveStory_should_execute_lambda_and_return_ok() {
        // GIVEN
        long boardId = 1L;
        long storyId = 50L;
        long targetColumnId = 200L;

        Board mockBoard = new Board("Board Test");
        Story mockStory = mock(Story.class);

        fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn mockTargetColumn = mock(fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn.class);
        when(mockTargetColumn.getId()).thenReturn(targetColumnId);

        when(mockBoardRepo.find(boardId)).thenReturn(mockBoard);
        when(mockStoryRepo.find(storyId)).thenReturn(mockStory);
        when(mockBoardColumnRepo.findByBoardId(boardId)).thenReturn(Collections.singletonList(mockTargetColumn));
        when(mockBoardColumnRepo.find(targetColumnId)).thenReturn(mockTargetColumn);

        ResponseEntity<String> result = sut.moveStory(boardId, storyId, targetColumnId);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        verify(mockStoryRepo, times(1)).persist(mockStory);
    }

    @Test
    @DisplayName("UT_07: moveStory - Doit échouer ou rediriger si le board n'existe pas")
    void moveStory_should_return_error_if_board_missing() {
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(null);

        ResponseEntity<String> result = sut.moveStory(TEST_BOARD_ID, 1L, 2L);

        assertTrue(result.getStatusCode().is4xxClientError() || result.getStatusCode().is3xxRedirection());

        verify(mockStoryRepo, never()).persist(any());
    }


    @Test
    @DisplayName("UT_08: createStory - Doit entrer dans la lambda et persister")
    void createStory_should_execute_lambda_logic() {
        // GIVEN
        long boardId = 1L;
        long targetColumnId = 100L;
        String storyName = "Story Lambda Test";

        Board mockBoard = new Board("Test Board");
        fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn mockColumn = mock(fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn.class);
        when(mockColumn.getId()).thenReturn(targetColumnId);

        when(mockBoardRepo.find(boardId)).thenReturn(mockBoard);
        when(mockBoardColumnRepo.findByBoardId(boardId)).thenReturn(Collections.singletonList(mockColumn));

        ModelAndView result = sut.createStory(boardId, storyName, targetColumnId);

        verify(mockStoryRepo, times(1)).persist(any(Story.class));
        assertEquals("redirect:/boards/" + boardId, result.getViewName());
    }
    @Test
    @DisplayName("UT_09: createStory - Erreur si la colonne est pleine (Couverture Lambda create)")
    void createStory_should_fail_when_column_is_full() {
        long boardId = 1L;
        long columnId = 10L;
        int maxStories = 2; // On fixe une limite

        Board mockBoard = new Board("Board Test");

        fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn mockColumn = mock(fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn.class);
        when(mockColumn.getId()).thenReturn(columnId);
        when(mockColumn.getMaxStories()).thenReturn(maxStories);
        when(mockColumn.getName()).thenReturn("To Do");

        Story s1 = mock(Story.class); when(s1.getBoardId()).thenReturn(boardId); when(s1.getColumnId()).thenReturn(columnId);
        Story s2 = mock(Story.class); when(s2.getBoardId()).thenReturn(boardId); when(s2.getColumnId()).thenReturn(columnId);
        List<Story> existingStories = Arrays.asList(s1, s2);

        when(mockBoardRepo.find(boardId)).thenReturn(mockBoard);
        when(mockBoardColumnRepo.find(columnId)).thenReturn(mockColumn);
        when(mockStoryRepo.findAll()).thenReturn(existingStories);

        ModelAndView result = sut.createStory(boardId, "Trop de travail", columnId);

        assertEquals("story-form", result.getViewName());
        assertTrue(result.getModel().containsKey("error"));
        verify(mockStoryRepo, never()).persist(any(Story.class));
    }

    @Test
    @DisplayName("UT_10: moveStory - Erreur si la colonne cible est pleine (Couverture Lambda move)")
    void moveStory_should_fail_when_target_column_is_full() {
        // GIVEN
        long boardId = 1L;
        long storyId = 50L;
        long currentColumnId = 10L;
        long targetColumnId = 20L;
        int maxStories = 1;

        Story storyToMove = mock(Story.class);
        when(storyToMove.getBoardId()).thenReturn(boardId);
        when(storyToMove.getColumnId()).thenReturn(currentColumnId);

        fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn targetColumn = mock(fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn.class);
        when(targetColumn.getId()).thenReturn(targetColumnId);
        when(targetColumn.getMaxStories()).thenReturn(maxStories);

        Story existingStory = mock(Story.class);
        when(existingStory.getBoardId()).thenReturn(boardId);
        when(existingStory.getColumnId()).thenReturn(targetColumnId);

        List<Story> allStories = Arrays.asList(existingStory, storyToMove);

        when(mockStoryRepo.find(storyId)).thenReturn(storyToMove);
        when(mockBoardColumnRepo.find(targetColumnId)).thenReturn(targetColumn);
        when(mockStoryRepo.findAll()).thenReturn(allStories);

        ResponseEntity<String> result = sut.moveStory(boardId, storyId, targetColumnId);

        assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
        assertEquals("Column is full", result.getBody());
        verify(storyToMove, never()).setColumnId(targetColumnId);
    }

    @Test
    @DisplayName("UT_11: createStory - Succès même avec limite si pas atteinte")
    void createStory_should_succeed_with_limit_not_reached() {
        long boardId = 1L;
        long columnId = 10L;

        Board mockBoard = new Board("Test");
        fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn mockColumn = mock(fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn.class);
        when(mockColumn.getMaxStories()).thenReturn(5);

        when(mockBoardRepo.find(boardId)).thenReturn(mockBoard);
        when(mockBoardColumnRepo.find(columnId)).thenReturn(mockColumn);
        when(mockStoryRepo.findAll()).thenReturn(Collections.emptyList());

        sut.createStory(boardId, "Ok Story", columnId);

        verify(mockStoryRepo).persist(any(Story.class));
    }
}