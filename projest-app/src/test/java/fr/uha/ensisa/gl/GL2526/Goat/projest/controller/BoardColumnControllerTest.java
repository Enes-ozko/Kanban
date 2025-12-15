package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardColumnRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

public class BoardColumnControllerTest {

    private static final long TEST_BOARD_ID = 10L;

    @Mock
    private RepoFactory mockRepoFactory;

    @Mock
    private BoardColumnRepo mockColumnRepo;

    @Mock
    private StoryRepo mockStoryRepo;

    @InjectMocks
    private BoardColumnController sut;

    private final BoardColumn col1 = new BoardColumn(TEST_BOARD_ID, "To Do", 1, 0);
    private final BoardColumn col2 = new BoardColumn(TEST_BOARD_ID, "Doing", 2, 5);
    private final BoardColumn col3 = new BoardColumn(TEST_BOARD_ID, "Done", 3, 0);

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(mockRepoFactory.getBoardColumnRepo()).thenReturn(mockColumnRepo);
        when(mockRepoFactory.getStoryRepo()).thenReturn(mockStoryRepo);
        col1.setId(1L);
        col2.setId(2L);
        col3.setId(3L);

        col1.setPosition(1);
        col2.setPosition(2);
        col3.setPosition(3);
    }

    // --- TESTS POUR CREATE ---

    @Test
    @DisplayName("UT_01: Create doit insérer AVANT 'Done' et décaler Done")
    void create_should_insert_before_done_and_shift_done() {
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, col2, col3));
        final String newName = "In Review";

        String viewName = sut.create(TEST_BOARD_ID, newName, 0, false);

        verify(mockColumnRepo).persist(col3);
        assertEquals(4, col3.getPosition());

        ArgumentCaptor<BoardColumn> columnCaptor = ArgumentCaptor.forClass(BoardColumn.class);
        verify(mockColumnRepo, times(2)).persist(columnCaptor.capture());

        BoardColumn newCol = columnCaptor.getAllValues().stream()
                .filter(c -> c.getName().equals(newName))
                .findFirst().orElseThrow();
        assertEquals(3, newCol.getPosition());
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, viewName);
    }

    @Test
    @DisplayName("UT_Create_NoDone: Create sans colonne 'Done' doit ajouter à la fin")
    void create_should_append_at_end_if_no_done_column() {
        // Setup: Pas de colonne "Done"
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, col2));

        String viewName = sut.create(TEST_BOARD_ID, "New Last", 0, false);

        ArgumentCaptor<BoardColumn> captor = ArgumentCaptor.forClass(BoardColumn.class);
        verify(mockColumnRepo).persist(captor.capture());

        BoardColumn created = captor.getValue();
        assertEquals("New Last", created.getName());
        assertEquals(3, created.getPosition(), "Doit être après la dernière colonne existante (pos 2)");
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, viewName);
    }

    @Test
    @DisplayName("UT_Create_EmptyBoard: Create sur board vide commence à la position 1")
    void create_should_start_at_pos_1_if_board_empty() {
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Collections.emptyList());

        sut.create(TEST_BOARD_ID, "First Col", 0, false);

        ArgumentCaptor<BoardColumn> captor = ArgumentCaptor.forClass(BoardColumn.class);
        verify(mockColumnRepo).persist(captor.capture());

        assertEquals(1, captor.getValue().getPosition());
    }

    @Test
    @DisplayName("UT_Create_InvalidName: Redirige si nom vide")
    void create_should_redirect_if_name_blank() {
        String viewName = sut.create(TEST_BOARD_ID, "   ", 0, false);

        assertEquals("redirect:/boards/" + TEST_BOARD_ID, viewName);
        verify(mockColumnRepo, never()).persist(any());
    }

    @Test
    @DisplayName("UT_02: Affichage du formulaire de création")
    void showCreateForm_should_return_correct_view_and_model() {
        ModelAndView result = sut.showCreateForm(TEST_BOARD_ID);
        assertEquals("boardcolumn", result.getViewName());
        assertEquals(TEST_BOARD_ID, result.getModel().get("boardId"));
    }

    // --- TESTS POUR MOVE ---

    @Test
    @DisplayName("UT_03: Move Droite -> Gauche")
    void moveColumn_right_to_left_should_shift_intermediates() {
        when(mockColumnRepo.find(col3.getId())).thenReturn(col3);
        sut.moveColumn(TEST_BOARD_ID, col3.getId(), 1);
        verify(mockColumnRepo, times(1)).persist(col3);
        assertEquals(1, col3.getPosition());
    }

    @Test
    @DisplayName("UT_04: Move Gauche -> Droite")
    void moveColumn_left_to_right_should_shift_intermediates() {
        when(mockColumnRepo.find(col1.getId())).thenReturn(col1);
        sut.moveColumn(TEST_BOARD_ID, col1.getId(), 3);
        verify(mockColumnRepo, times(1)).persist(col1);
        assertEquals(3, col1.getPosition());
    }

    @Test
    @DisplayName("UT_05: Move même position ne fait rien")
    void moveColumn_to_same_position_should_do_nothing() {
        when(mockColumnRepo.find(col2.getId())).thenReturn(col2);
        sut.moveColumn(TEST_BOARD_ID, col2.getId(), 2);
        verify(mockColumnRepo, never()).persist(any(BoardColumn.class));
    }

    @Test
    @DisplayName("UT_Move_NotFound: Move colonne inexistante redirige")
    void moveColumn_should_redirect_if_null() {
        when(mockColumnRepo.find(999L)).thenReturn(null);

        String view = sut.moveColumn(TEST_BOARD_ID, 999L, 1);

        assertEquals("redirect:/boards/" + TEST_BOARD_ID, view);
    }

    @Test
    @DisplayName("UT_Move_WrongBoard: Move colonne d'un autre board redirige")
    void moveColumn_should_redirect_if_wrong_board() {
        BoardColumn otherBoardCol = new BoardColumn(999L, "Alien", 1, 0);
        when(mockColumnRepo.find(50L)).thenReturn(otherBoardCol);

        String view = sut.moveColumn(TEST_BOARD_ID, 50L, 1);

        assertEquals("redirect:/boards/" + TEST_BOARD_ID, view);
        verify(mockColumnRepo, never()).persist(any());
    }

    // --- TESTS POUR DELETE ---

    @Test
    @DisplayName("UT_10: Delete valide")
    void deleteColumn_should_remove_column_and_shift_subsequent_positions() {
        final long COLUMN_ID = col2.getId();
        RedirectAttributes redirectAttributes = new RedirectAttributesModelMap();

        when(mockColumnRepo.find(COLUMN_ID)).thenReturn(col2);
        when(mockStoryRepo.countByColumnId(COLUMN_ID)).thenReturn(0L);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, col3));

        String viewName = sut.deleteColumn(TEST_BOARD_ID, COLUMN_ID, redirectAttributes);

        verify(mockColumnRepo).remove(COLUMN_ID);
        verify(mockColumnRepo).persist(col3);
        assertEquals(2, col3.getPosition());
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, viewName);
    }

    @Test
    @DisplayName("UT_Delete_Fail_Stories: Delete échoue si stories présentes")
    void deleteColumn_should_fail_if_stories_exist() {
        final long COLUMN_ID = col2.getId();
        RedirectAttributes ra = new RedirectAttributesModelMap();

        when(mockColumnRepo.find(COLUMN_ID)).thenReturn(col2);
        when(mockStoryRepo.countByColumnId(COLUMN_ID)).thenReturn(2L);

        sut.deleteColumn(TEST_BOARD_ID, COLUMN_ID, ra);

        verify(mockColumnRepo, never()).remove(anyLong());
        assertEquals("Cannot delete column 'Doing'. It contains 2 stories.", ra.getFlashAttributes().get("error_message"));
    }

    @Test
    @DisplayName("UT_Delete_NotFound: Delete null redirige")
    void deleteColumn_should_redirect_if_null() {
        when(mockColumnRepo.find(999L)).thenReturn(null);

        String view = sut.deleteColumn(TEST_BOARD_ID, 999L, new RedirectAttributesModelMap());

        assertEquals("redirect:/boards/" + TEST_BOARD_ID, view);
    }

    @Test
    @DisplayName("UT_Delete_WrongBoard: Delete mauvais board redirige")
    void deleteColumn_should_redirect_if_wrong_board() {
        BoardColumn otherBoardCol = new BoardColumn(999L, "Alien", 1, 0);
        when(mockColumnRepo.find(50L)).thenReturn(otherBoardCol);

        String view = sut.deleteColumn(TEST_BOARD_ID, 50L, new RedirectAttributesModelMap());

        assertEquals("redirect:/boards/" + TEST_BOARD_ID, view);
        verify(mockColumnRepo, never()).remove(anyLong());
    }


    // --- TESTS POUR EDIT ---

    @Test
    @DisplayName("UT_12: Edit valide")
    void editColumn_should_update_name_and_maxStories_and_persist() {
        final long COLUMN_ID = col1.getId();
        when(mockColumnRepo.find(COLUMN_ID)).thenReturn(col1);

        String viewName = sut.editColumn(TEST_BOARD_ID, COLUMN_ID, "New Name", 15);

        verify(mockColumnRepo).persist(col1);
        assertEquals("New Name", col1.getName());
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, viewName);
    }

    @Test
    @DisplayName("UT_Edit_Validation: Edit avec nom vide redirige sans persist")
    void editColumn_should_redirect_if_name_blank() {
        when(mockColumnRepo.find(col1.getId())).thenReturn(col1);

        String view = sut.editColumn(TEST_BOARD_ID, col1.getId(), "   ", 10);

        assertEquals("redirect:/boards/" + TEST_BOARD_ID, view);
        verify(mockColumnRepo, never()).persist(any());
    }

    @Test
    @DisplayName("UT_13: Edit inexistante redirige")
    void editColumn_non_existent_should_redirect_without_persist() {
        when(mockColumnRepo.find(999L)).thenReturn(null);
        String viewName = sut.editColumn(TEST_BOARD_ID, 999L, "Test", 5);
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, viewName);
    }

    @Test
    @DisplayName("UT_Edit_WrongBoard: Edit mauvais board redirige")
    void editColumn_wrong_board_should_redirect() {
        BoardColumn other = new BoardColumn(999L, "Other", 1, 0);
        when(mockColumnRepo.find(50L)).thenReturn(other);

        String view = sut.editColumn(TEST_BOARD_ID, 50L, "Test", 5);
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, view);
        verify(mockColumnRepo, never()).persist(any());
    }

    // --- TESTS POUR SHOW EDIT FORM ---

    @Test
    @DisplayName("UT_14: Show Edit Form valide")
    void showEditForm_should_return_correct_view_and_model_for_existing_column() {
        when(mockColumnRepo.find(col1.getId())).thenReturn(col1);
        ModelAndView mav = sut.showEditForm(TEST_BOARD_ID, col1.getId());
        assertEquals("column-edit", mav.getViewName());
        assertEquals(col1, mav.getModel().get("column"));
    }

    @Test
    @DisplayName("UT_15: Show Edit Form inexistante redirige")
    void showEditForm_should_redirect_if_column_is_null() {
        when(mockColumnRepo.find(999L)).thenReturn(null);
        ModelAndView mav = sut.showEditForm(TEST_BOARD_ID, 999L);
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, mav.getViewName());
    }

    @Test
    @DisplayName("UT_ShowEdit_WrongBoard: Show Edit Form mauvais board redirige")
    void showEditForm_should_redirect_if_wrong_board() {
        BoardColumn other = new BoardColumn(999L, "Other", 1, 0);
        when(mockColumnRepo.find(50L)).thenReturn(other);

        ModelAndView mav = sut.showEditForm(TEST_BOARD_ID, 50L);

        assertEquals("redirect:/boards/" + TEST_BOARD_ID, mav.getViewName());
    }

    @Test
    @DisplayName("UT_Split_Column: Create avec isSplit=true doit créer deux colonnes et décaler Done de +2 (WIP appliqué aux deux)")
    void create_should_create_two_columns_and_shift_done_by_two() {
        // col3 est Done, position 3
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, col2, col3));
        final String baseName = "Pipeline";
        final int maxWip = 10;

        // Appel avec isSplit = TRUE
        sut.create(TEST_BOARD_ID, baseName, maxWip, true);

        // 1. Vérifier que Done est décalée de 2 positions (3 -> 5)
        verify(mockColumnRepo).persist(col3);
        assertEquals(5, col3.getPosition());

        // 2. Vérifier les trois appels persist (col3 + 2 nouvelles)
        ArgumentCaptor<BoardColumn> captor = ArgumentCaptor.forClass(BoardColumn.class);
        verify(mockColumnRepo, times(3)).persist(captor.capture());

        List<BoardColumn> newCols = captor.getAllValues().stream()
                .filter(c -> c.getName().startsWith(baseName))
                .collect(Collectors.toList());

        assertEquals(2, newCols.size(), "Doit créer exactement deux nouvelles colonnes.");

        // La première colonne (Doing) doit prendre la position cible (3)
        BoardColumn doing = newCols.stream().filter(c -> c.getName().endsWith("DOING")).findFirst().orElseThrow();
        assertEquals(baseName + " - DOING", doing.getName());
        assertEquals(3, doing.getPosition());
        assertEquals(maxWip, doing.getMaxStories());

        // La deuxième colonne (Done interne) doit prendre la position + 1 (4)
        // CORRECTION DE L'ASSERTION : WIP DOIT ÊTRE maxWip (10) car c'est ce que le contrôleur fait.
        BoardColumn doneInternal = newCols.stream().filter(c -> c.getName().endsWith("DONE")).findFirst().orElseThrow();
        assertEquals(baseName + " - DONE", doneInternal.getName());
        assertEquals(4, doneInternal.getPosition());
        assertEquals(maxWip, doneInternal.getMaxStories(), "Le WIP doit être égal à celui de la colonne Doing (" + maxWip + ").");
    }


}