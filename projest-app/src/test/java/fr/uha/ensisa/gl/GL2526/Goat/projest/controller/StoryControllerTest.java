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

    @Mock
    private BoardColumnRepo mockColumnRepo;

    @InjectMocks
    private StoryController sut; // System Under Test

    // --- Données de test (Vrais objets comme dans BoardColumnControllerTest) ---
    private final Board board = new Board("Test Board");
    private final BoardColumn colToDo = new BoardColumn(TEST_BOARD_ID, "To Do", 1, 0); // Pas de limite
    private final BoardColumn colDone = new BoardColumn(TEST_BOARD_ID, "Done", 2, 1); // Limite de 1 story

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // 1. Configuration de la factory
        when(mockRepoFactory.getBoardRepo()).thenReturn(mockBoardRepo);
        when(mockRepoFactory.getStoryRepo()).thenReturn(mockStoryRepo);
        when(mockRepoFactory.getBoardColumnRepo()).thenReturn(mockColumnRepo);

        // 2. Configuration des IDs (simulation DB)
        board.setId(TEST_BOARD_ID);
        colToDo.setId(10L);
        colDone.setId(20L);

        // 3. Comportements par défaut
        // Le board existe toujours
        when(mockBoardRepo.find(TEST_BOARD_ID)).thenReturn(board);
        // Les colonnes existent quand on les cherche par ID
        when(mockColumnRepo.find(colToDo.getId())).thenReturn(colToDo);
        when(mockColumnRepo.find(colDone.getId())).thenReturn(colDone);
        // Liste des colonnes du board
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(colToDo, colDone));
    }

    // --- TESTS CRÉATION ---

    @Test
    @DisplayName("UT_01: Afficher le formulaire de création")
    void showCreateForm_should_return_view() {
        ModelAndView result = sut.showCreateForm(TEST_BOARD_ID);

        assertEquals("story-form", result.getViewName());
        assertTrue(result.getModel().containsKey("board"));
    }

    @Test
    @DisplayName("UT_02: Créer une story valide doit persister et rediriger")
    void create_should_persist_and_redirect() {
        // État initial : aucune story en base
        when(mockStoryRepo.findAll()).thenReturn(Collections.emptyList());

        ModelAndView result = sut.createStory(TEST_BOARD_ID, "New Story", colToDo.getId());

        assertEquals("redirect:/boards/" + TEST_BOARD_ID, result.getViewName());
        verify(mockStoryRepo).persist(any(Story.class));
    }

    // --- TESTS ÉDITION (EDIT) ---

    @Test
    @DisplayName("UT_03: Afficher le formulaire d'édition avec la story chargée")
    void showEditForm_should_return_view_with_story() {
        Story story = new Story(TEST_BOARD_ID, "Existing Story");
        story.setId(100L);
        when(mockStoryRepo.find(100L)).thenReturn(story);

        ModelAndView result = sut.showEditForm(TEST_BOARD_ID, 100L);

        assertEquals("story-form", result.getViewName());
        assertEquals(story, result.getModel().get("story"));
    }

    @Test
    @DisplayName("UT_04: Modifier une story (nom et colonne) doit persister")
    void edit_should_update_and_persist() {
        Story story = new Story(TEST_BOARD_ID, "Old Name", colToDo.getId());
        story.setId(100L);

        when(mockStoryRepo.find(100L)).thenReturn(story);

        ModelAndView result = sut.updateStory(TEST_BOARD_ID, 100L, "New Name", colToDo.getId());

        assertEquals("redirect:/boards/" + TEST_BOARD_ID, result.getViewName());
        assertEquals("New Name", story.getName());
        verify(mockStoryRepo).persist(story);
    }

    // --- LE TEST CRITIQUE (WIP LIMIT) ---

    @Test
    @DisplayName("UT_05: Modifier vers une colonne pleine doit échouer (WIP Limit)")
    void edit_should_fail_if_target_column_full() {
        // 1. La story qu'on veut déplacer (Elle est actuellement dans 'To Do')
        Story currentStory = new Story(TEST_BOARD_ID, "Moving Story", colToDo.getId());
        currentStory.setId(100L);

        // 2. Une autre story qui occupe déjà la colonne cible ('Done', limite=1)
        Story blockingStory = new Story(TEST_BOARD_ID, "Blocker", colDone.getId());
        blockingStory.setId(200L);

        // 3. Configuration spécifique pour ce test
        when(mockStoryRepo.find(currentStory.getId())).thenReturn(currentStory);

        // IMPORTANT : On simule que la DB contient les deux stories
        // Ainsi, quand le contrôleur fera findAll().stream().filter(...), il trouvera blockingStory dans la colDone
        List<Story> allStories = Arrays.asList(currentStory, blockingStory);
        when(mockStoryRepo.findAll()).thenReturn(allStories);
        // Sécurité supplémentaire au cas où votre code utiliserait findByBoard
        when(mockStoryRepo.findByBoard(TEST_BOARD_ID)).thenReturn(allStories);

        // 4. Action : Essayer de déplacer vers 'Done' (ID 20L)
        ModelAndView result = sut.updateStory(TEST_BOARD_ID, currentStory.getId(), "New Name", colDone.getId());

        // 5. Vérifications
        // On doit rester sur le formulaire à cause de l'erreur
        assertEquals("story-form", result.getViewName());
        assertTrue(result.getModel().containsKey("error"), "Le modèle doit contenir une erreur WIP");

        // La position de la story ne doit pas avoir changé
        assertEquals(colToDo.getId(), currentStory.getColumnId());
    }

    // --- TESTS SUPPRESSION (DELETE) ---

    @Test
    @DisplayName("UT_06: Supprimer une story doit appeler remove")
    void delete_should_remove_story() {
        sut.deleteStory(TEST_BOARD_ID, 123L);

        verify(mockStoryRepo).remove(123L);
    }

    // --- TESTS MOVE (DRAG & DROP) ---

    @Test
    @DisplayName("UT_07: MoveStory doit mettre à jour la colonne")
    void moveStory_should_update_column() {
        Story story = new Story(TEST_BOARD_ID, "My Story");
        story.setId(50L);

        when(mockStoryRepo.find(50L)).thenReturn(story);
        when(mockStoryRepo.findAll()).thenReturn(Collections.singletonList(story));

        ResponseEntity<String> response = sut.moveStory(TEST_BOARD_ID, 50L, colToDo.getId());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(colToDo.getId(), story.getColumnId());
        verify(mockStoryRepo).persist(story);
    }
}