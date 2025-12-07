package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;

import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardColumnRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

public class BoardColumnControllerTest {

    private static final long TEST_BOARD_ID = 10L;

    @Mock
    private RepoFactory mockRepoFactory;

    @Mock
    private BoardColumnRepo mockColumnRepo;

    @InjectMocks
    private BoardColumnController sut;

    private final BoardColumn col1 = new BoardColumn(TEST_BOARD_ID, "To Do", 1, 0);
    private final BoardColumn col2 = new BoardColumn(TEST_BOARD_ID, "Doing", 2, 5);
    private final BoardColumn col3 = new BoardColumn(TEST_BOARD_ID, "Done", 3, 0);

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(mockRepoFactory.getBoardColumnRepo()).thenReturn(mockColumnRepo);

        col1.setId(1L);
        col2.setId(2L);
        col3.setId(3L);

        col1.setPosition(1);
        col2.setPosition(2);
        col3.setPosition(3);
    }


    @Test
    @DisplayName("UT_01: Create doit insérer en avant-dernière position et décaler la dernière")
    void create_should_insert_in_penultimate_position_and_shift_last() {
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, col2, col3));

        final String newName = "New Middle";

        sut.create(TEST_BOARD_ID, newName, 0); // Devrait être inséré à la position 3

        verify(mockColumnRepo).persist(col3);
        assertEquals(4, col3.getPosition(), "L'ancienne dernière colonne doit être décalée à la position 4.");

        ArgumentCaptor<BoardColumn> columnCaptor = ArgumentCaptor.forClass(BoardColumn.class);
        verify(mockColumnRepo, times(2)).persist(columnCaptor.capture()); // 2 appels (1 pour col3, 1 pour la nouvelle)

        BoardColumn newCol = columnCaptor.getValue();
        assertEquals(3, newCol.getPosition(), "La nouvelle colonne doit être insérée à la position 3.");
    }

    @Test
    @DisplayName("UT_02: Affichage du formulaire de création")
    void showCreateForm_should_return_correct_view_and_model() {
        ModelAndView result = sut.showCreateForm(TEST_BOARD_ID);
        assertEquals("boardcolumn", result.getViewName(), "La vue retournée doit être 'boardcolumn'");
        assertEquals(TEST_BOARD_ID, result.getModel().get("boardId"), "Le modèle doit contenir l'ID du board.");
    }


    @Test
    @DisplayName("UT_03: Déplacement de Droite à Gauche (Pos 3 -> 1) doit INCÉMENTER les intermédiaires")
    void moveColumn_right_to_left_should_shift_intermediates() {
        when(mockColumnRepo.find(col3.getId())).thenReturn(col3);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, col2, col3));

        sut.moveColumn(TEST_BOARD_ID, col3.getId(), 1);

        verify(mockColumnRepo).persist(col1);
        assertEquals(2, col1.getPosition());

        verify(mockColumnRepo).persist(col2);
        assertEquals(3, col2.getPosition());

        verify(mockColumnRepo, times(1)).persist(col3);
        assertEquals(1, col3.getPosition());
    }

    @Test
    @DisplayName("UT_04: Déplacement de Gauche à Droite (Pos 1 -> 3) doit DÉCRÉMENTER les intermédiaires")
    void moveColumn_left_to_right_should_shift_intermediates() {
        // Déplacer col1 (pos 1) vers pos 3. Col2 et Col3 doivent passer à 1 et 2.
        when(mockColumnRepo.find(col1.getId())).thenReturn(col1);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, col2, col3));

        sut.moveColumn(TEST_BOARD_ID, col1.getId(), 3);

        verify(mockColumnRepo).persist(col2);
        assertEquals(1, col2.getPosition());

        verify(mockColumnRepo).persist(col3);
        assertEquals(2, col3.getPosition());

        verify(mockColumnRepo, times(1)).persist(col1);
        assertEquals(3, col1.getPosition());
    }

    @Test
    @DisplayName("UT_05: Déplacement vers la même position (Pos 2 -> 2) ne doit rien faire")
    void moveColumn_to_same_position_should_do_nothing() {
        when(mockColumnRepo.find(col2.getId())).thenReturn(col2);

        sut.moveColumn(TEST_BOARD_ID, col2.getId(), 2);

        verify(mockColumnRepo, never()).persist(any(BoardColumn.class));
    }

    @Test
    @DisplayName("UT_10: Suppression d'une colonne doit la retirer et décrémenter les positions suivantes")
    void deleteColumn_should_remove_column_and_shift_subsequent_positions() {
        final long COLUMN_ID_TO_DELETE = col2.getId(); // On supprime 'Doing' (Pos 2)

        when(mockColumnRepo.find(COLUMN_ID_TO_DELETE)).thenReturn(col2);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, col3)); // Après suppression, il ne reste que 1 et 3

        sut.deleteColumn(TEST_BOARD_ID, COLUMN_ID_TO_DELETE);

        verify(mockColumnRepo, times(1)).remove(COLUMN_ID_TO_DELETE);


        verify(mockColumnRepo, times(1)).persist(col3);
        assertEquals(2, col3.getPosition(), "La colonne 3 doit passer à la position 2.");

        verify(mockColumnRepo, never()).persist(col1);

        verify(mockColumnRepo, times(1)).persist(any(BoardColumn.class));
    }

    @Test
    @DisplayName("UT_12: La modification doit mettre à jour le nom et maxStories sans changer la position")
    void editColumn_should_update_name_and_maxStories_and_persist() {
        final long COLUMN_ID = col1.getId(); // Col1 est à Pos 1
        final int OLD_POSITION = col1.getPosition();
        final String NEW_NAME = "Features Ready";
        final int NEW_MAX_STORIES = 15;

        when(mockColumnRepo.find(COLUMN_ID)).thenReturn(col1);

        sut.editColumn(TEST_BOARD_ID, COLUMN_ID, NEW_NAME, NEW_MAX_STORIES);

        verify(mockColumnRepo, times(1)).persist(col1);

        assertEquals(NEW_NAME, col1.getName(), "Le nom doit être mis à jour.");
        assertEquals(NEW_MAX_STORIES, col1.getMaxStories(), "MaxStories doit être mis à jour.");

        assertEquals(OLD_POSITION, col1.getPosition(), "La position ne doit pas changer après l'édition.");
    }

    @Test
    @DisplayName("UT_13: Modifier une colonne inexistante doit rediriger sans erreur")
    void editColumn_non_existent_should_redirect_without_persist() {
        final long NON_EXISTENT_ID = 999L;
        when(mockColumnRepo.find(NON_EXISTENT_ID)).thenReturn(null);

        RedirectView result = sut.editColumn(TEST_BOARD_ID, NON_EXISTENT_ID, "Test", 5);

        assertEquals("/boards/" + TEST_BOARD_ID, result.getUrl());
        verify(mockColumnRepo, never()).persist(any(BoardColumn.class));
    }
    @Test
    @DisplayName("UT_14: Afficher le formulaire d'édition pour une colonne existante")
    void showEditForm_should_return_correct_view_and_model_for_existing_column() {
        final long COLUMN_ID = col1.getId();

        when(mockColumnRepo.find(COLUMN_ID)).thenReturn(col1);

        ModelAndView mav = sut.showEditForm(TEST_BOARD_ID, COLUMN_ID);

        assertEquals("column-edit", mav.getViewName(), "La vue retournée doit être 'column-edit'");

        assertEquals(TEST_BOARD_ID, mav.getModel().get("boardId"), "Le modèle doit contenir l'ID du board.");
        assertEquals(col1, mav.getModel().get("column"), "Le modèle doit contenir l'objet BoardColumn à éditer.");
    }

    @Test
    @DisplayName("UT_15: Afficher le formulaire d'édition pour une colonne inexistante doit rediriger")
    void showEditForm_should_redirect_if_column_is_null() {
        final long NON_EXISTENT_ID = 999L;

        when(mockColumnRepo.find(NON_EXISTENT_ID)).thenReturn(null);

        ModelAndView mav = sut.showEditForm(TEST_BOARD_ID, NON_EXISTENT_ID);

        RedirectView redirectView = (RedirectView) mav.getView();
        assertEquals("/boards/" + TEST_BOARD_ID, redirectView.getUrl(), "Doit rediriger vers la page du board si la colonne n'est pas trouvée.");

        verify(mockColumnRepo, never()).findByBoardId(anyLong());
    }
}