package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.servlet.ModelAndView;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Story;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardColumnRepo; // Import ajouté
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;

import java.util.Collections;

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
    private BoardColumnRepo mockBoardColumnRepo; // Nouveau Mock pour les colonnes

    @InjectMocks
    private StoryController sut;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // Configuration de la Factory pour renvoyer tous les Repos mockés
        when(mockRepoFactory.getBoardRepo()).thenReturn(mockBoardRepo);
        when(mockRepoFactory.getStoryRepo()).thenReturn(mockStoryRepo);
        when(mockRepoFactory.getBoardColumnRepo()).thenReturn(mockBoardColumnRepo); // Ajout crucial

        // Pour éviter d'autres NPE si le contrôleur itère sur les colonnes,
        // on retourne une liste vide par défaut quand on cherche les colonnes d'un board.
        when(mockBoardColumnRepo.findByBoardId(anyLong())).thenReturn(Collections.emptyList());
    }

    @Test
    @DisplayName("UT_01: Doit afficher le formulaire de création si le board existe")
    void showCreateForm_should_return_view_with_model() {
        // GIVEN
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(new Board("Test Board"));

        // WHEN
        ModelAndView result = sut.showCreateForm(TEST_BOARD_ID);

        // THEN
        assertEquals("story-form", result.getViewName());
        assertTrue(result.getModel().containsKey("board"));
        assertTrue(result.getModel().containsKey("columns"));
    }

    @Test
    @DisplayName("UT_02: Doit rediriger vers la liste des boards si le board n'existe pas (GET)")
    void showCreateForm_should_redirect_if_board_missing() {
        // GIVEN
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(null);

        // WHEN
        ModelAndView result = sut.showCreateForm(TEST_BOARD_ID);

        // THEN
        assertEquals("redirect:/boards", result.getViewName());
    }

    @Test
    @DisplayName("UT_03: Doit créer et persister une Story valide")
    void createStory_should_persist_and_redirect() {
        // GIVEN
        String storyName = "Nouvelle fonctionnalité";
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(new Board("Test Board"));

        // WHEN
        ModelAndView result = sut.createStory(TEST_BOARD_ID, storyName, COLUMN_BACKLOG_ID);

        // THEN
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, result.getViewName());
        verify(mockStoryRepo, times(1)).persist(any(Story.class));
    }

    @Test
    @DisplayName("UT_04: Ne doit pas créer de Story si le nom est vide (Validation)")
    void createStory_should_fail_if_name_is_blank() {
        // GIVEN
        String emptyName = "   ";
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(new Board("Test Board"));

        // WHEN
        ModelAndView result = sut.createStory(TEST_BOARD_ID, emptyName, COLUMN_BACKLOG_ID);

        // THEN
        assertEquals("story-form", result.getViewName());
        assertTrue(result.getModel().containsKey("error"), "Un message d'erreur doit être présent");
        verify(mockStoryRepo, never()).persist(any(Story.class));
    }

    @Test
    @DisplayName("UT_05: Doit rediriger vers la liste des boards si le board n'existe pas (POST)")
    void createStory_should_redirect_if_board_missing() {
        // GIVEN
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(null);

        // WHEN
        ModelAndView result = sut.createStory(TEST_BOARD_ID, "Story Fantôme", COLUMN_BACKLOG_ID);

        // THEN
        assertEquals("redirect:/boards", result.getViewName());
        verify(mockStoryRepo, never()).persist(any());
    }
}