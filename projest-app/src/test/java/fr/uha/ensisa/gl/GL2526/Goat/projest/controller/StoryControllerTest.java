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
import fr.uha.ensisa.gl.GL2526.Goat.projest.StoryColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class StoryControllerTest {

    private static final long TEST_BOARD_ID = 1L;

    @Mock
    private RepoFactory mockRepoFactory;

    @Mock
    private BoardRepo mockBoardRepo;

    @Mock
    private StoryRepo mockStoryRepo;

    @InjectMocks
    private StoryController sut; // System Under Test (Le contrôleur à tester)

    @BeforeEach
    void setUp() {
        // Initialisation des mocks [cite: 616]
        MockitoAnnotations.openMocks(this);

        // On configure la factory pour qu'elle renvoie nos mocks de Repo [cite: 617]
        when(mockRepoFactory.getBoardRepo()).thenReturn(mockBoardRepo);
        when(mockRepoFactory.getStoryRepo()).thenReturn(mockStoryRepo);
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
        ModelAndView result = sut.createStory(TEST_BOARD_ID, storyName, StoryColumn.BACKLOG);

        // THEN
        // Vérification de la redirection vers la page du board
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, result.getViewName());

        // Vérification que la méthode persist a bien été appelée une fois [cite: 626]
        verify(mockStoryRepo, times(1)).persist(any(Story.class));
    }

    @Test
    @DisplayName("UT_04: Ne doit pas créer de Story si le nom est vide (Validation)")
    void createStory_should_fail_if_name_is_blank() {
        // GIVEN
        String emptyName = "   "; // Nom vide ou espaces
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(new Board("Test Board"));

        // WHEN
        ModelAndView result = sut.createStory(TEST_BOARD_ID, emptyName, StoryColumn.BACKLOG);

        // THEN
        // On doit rester sur la vue du formulaire
        assertEquals("story-form", result.getViewName());
        // Le modèle doit contenir une erreur
        assertTrue(result.getModel().containsKey("error"), "Un message d'erreur doit être présent");

        // IMPORTANT : On vérifie que rien n'a été sauvegardé en base
        verify(mockStoryRepo, never()).persist(any(Story.class));
    }

    @Test
    @DisplayName("UT_05: Doit rediriger vers la liste des boards si le board n'existe pas (POST)")
    void createStory_should_redirect_if_board_missing() {
        // GIVEN
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(null);

        // WHEN
        ModelAndView result = sut.createStory(TEST_BOARD_ID, "Story Fantôme", StoryColumn.BACKLOG);

        // THEN
        assertEquals("redirect:/boards", result.getViewName());
        verify(mockStoryRepo, never()).persist(any());
    }
}