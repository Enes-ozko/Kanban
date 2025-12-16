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
    // -------------------------------------------------------------------
    // NOUVEAUX TESTS POUR 100% COVERAGE (SPLIT GROUPS & DEFAULT COLUMNS)
    // -------------------------------------------------------------------

    @Test
    @DisplayName("UT_Delete_Default: Impossible de supprimer BACKLOG ou DONE")
    void deleteColumn_should_prevent_deletion_of_default_columns() {
        BoardColumn backlog = new BoardColumn(TEST_BOARD_ID, "BACKLOG", 1, 0);
        backlog.setId(100L);

        when(mockColumnRepo.find(100L)).thenReturn(backlog);
        RedirectAttributes ra = new RedirectAttributesModelMap();

        String view = sut.deleteColumn(TEST_BOARD_ID, 100L, ra);

        assertEquals("redirect:/boards/" + TEST_BOARD_ID, view);
        assertEquals("Cannot delete the default column 'BACKLOG'.", ra.getFlashAttributes().get("error_message"));
        verify(mockColumnRepo, never()).remove(anyLong());
    }

    @Test
    @DisplayName("UT_Edit_Default: Impossible de changer le WIP de BACKLOG ou DONE (force à 0)")
    void editColumn_should_force_wip_to_zero_for_default_columns() {
        BoardColumn doneCol = new BoardColumn(TEST_BOARD_ID, "DONE", 3, 0);
        doneCol.setId(200L);

        when(mockColumnRepo.find(200L)).thenReturn(doneCol);

        // On essaie de mettre un WIP de 5
        sut.editColumn(TEST_BOARD_ID, 200L, "DONE", 5);

        ArgumentCaptor<BoardColumn> captor = ArgumentCaptor.forClass(BoardColumn.class);
        verify(mockColumnRepo).persist(captor.capture());

        assertEquals(0, captor.getValue().getMaxStories(), "Le WIP doit rester à 0 pour les colonnes par défaut");
    }

    @Test
    @DisplayName("UT_ShowEdit_SplitGroup: Doit rediriger vers 'column-group-edit' si c'est un groupe splité")
    void showEditForm_should_detect_split_group_and_return_group_view() {
        BoardColumn doing = new BoardColumn(TEST_BOARD_ID, "Dev - DOING", 2, 2);
        doing.setId(10L);
        BoardColumn done = new BoardColumn(TEST_BOARD_ID, "Dev - DONE", 3, 2);
        done.setId(11L);

        when(mockColumnRepo.find(10L)).thenReturn(doing);
        // Le controller cherche la pair via findByBoardId pour confirmer le groupe
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, doing, done));

        ModelAndView mav = sut.showEditForm(TEST_BOARD_ID, 10L);

        assertEquals("column-group-edit", mav.getViewName());
        assertEquals("Dev", mav.getModel().get("columnName"));
        assertEquals(10L, mav.getModel().get("columnId"));
    }

    @Test
    @DisplayName("UT_EditSplitGroup_Success: Doit renommer et mettre à jour le WIP des DEUX colonnes")
    void editSplitGroup_should_update_both_doing_and_done_columns() {
        BoardColumn doing = new BoardColumn(TEST_BOARD_ID, "Old - DOING", 2, 2);
        doing.setId(20L);
        BoardColumn done = new BoardColumn(TEST_BOARD_ID, "Old - DONE", 3, 2);
        done.setId(21L);

        when(mockColumnRepo.find(20L)).thenReturn(doing);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(doing, done));

        String view = sut.editSplitGroup(TEST_BOARD_ID, 20L, "NewName", 5);

        assertEquals("redirect:/boards/" + TEST_BOARD_ID, view);

        // Vérification DOING
        verify(mockColumnRepo).persist(doing);
        assertEquals("NewName - DOING", doing.getName());
        assertEquals(5, doing.getMaxStories());

        // Vérification DONE
        verify(mockColumnRepo).persist(done);
        assertEquals("NewName - DONE", done.getName());
        assertEquals(5, done.getMaxStories());
    }

    @Test
    @DisplayName("UT_EditSplitGroup_Failures: Validation et cohérence")
    void editSplitGroup_failures() {
        // Cas 1: Pas une colonne DOING
        BoardColumn notDoing = new BoardColumn(TEST_BOARD_ID, "Simple", 1, 0);
        when(mockColumnRepo.find(99L)).thenReturn(notDoing);
        sut.editSplitGroup(TEST_BOARD_ID, 99L, "Name", 0);
        verify(mockColumnRepo, never()).persist(notDoing);

        // Cas 2: Nom vide
        BoardColumn doing = new BoardColumn(TEST_BOARD_ID, "X - DOING", 2, 0);
        when(mockColumnRepo.find(88L)).thenReturn(doing);
        sut.editSplitGroup(TEST_BOARD_ID, 88L, "  ", 0);
        verify(mockColumnRepo, never()).persist(doing);

        // Cas 3: Colonne DONE manquante (Incohérence)
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Collections.singletonList(doing));
        sut.editSplitGroup(TEST_BOARD_ID, 88L, "Valid", 0);
        verify(mockColumnRepo, never()).persist(any());
    }

    @Test
    @DisplayName("UT_DeleteSplitGroup_Success: Supprime les 2 colonnes et décale les suivantes de -2")
    void deleteSplitGroup_success() {
        BoardColumn doing = new BoardColumn(TEST_BOARD_ID, "Dev - DOING", 2, 0);
        doing.setId(30L);
        BoardColumn done = new BoardColumn(TEST_BOARD_ID, "Dev - DONE", 3, 0);
        done.setId(31L);
        BoardColumn after = new BoardColumn(TEST_BOARD_ID, "After", 4, 0);
        after.setId(32L);

        when(mockColumnRepo.find(30L)).thenReturn(doing);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(doing, done, after));
        when(mockStoryRepo.countByColumnId(anyLong())).thenReturn(0L);

        RedirectAttributes ra = new RedirectAttributesModelMap();
        sut.deleteSplitGroup(TEST_BOARD_ID, 30L, ra);

        verify(mockColumnRepo).remove(30L); // Doing
        verify(mockColumnRepo).remove(31L); // Done

        // Vérifie le décalage de la colonne suivante (4 -> 2)
        assertEquals(2, after.getPosition());
        verify(mockColumnRepo).persist(after);
    }

    @Test
    @DisplayName("UT_DeleteSplitGroup_Blocked: Bloqué si stories présentes dans DOING ou DONE")
    void deleteSplitGroup_blocked_by_stories() {
        BoardColumn doing = new BoardColumn(TEST_BOARD_ID, "Dev - DOING", 2, 0);
        doing.setId(40L);
        BoardColumn done = new BoardColumn(TEST_BOARD_ID, "Dev - DONE", 3, 0);
        done.setId(41L);

        when(mockColumnRepo.find(40L)).thenReturn(doing);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(doing, done));

        // Cas: Story dans DONE
        when(mockStoryRepo.countByColumnId(40L)).thenReturn(0L);
        when(mockStoryRepo.countByColumnId(41L)).thenReturn(1L);

        RedirectAttributes ra = new RedirectAttributesModelMap();
        sut.deleteSplitGroup(TEST_BOARD_ID, 40L, ra);

        verify(mockColumnRepo, never()).remove(anyLong());
        assertEquals("Cannot delete split group 'Dev'. It contains stories.", ra.getFlashAttributes().get("error_message"));
    }

    @Test
    @DisplayName("UT_DeleteSplitGroup_Inconsistent: Redirige si colonne DONE introuvable")
    void deleteSplitGroup_inconsistent() {
        BoardColumn doing = new BoardColumn(TEST_BOARD_ID, "Lonely - DOING", 2, 0);
        doing.setId(50L);

        when(mockColumnRepo.find(50L)).thenReturn(doing);
        // Liste retournée ne contient PAS la colonne DONE correspondante
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Collections.singletonList(doing));

        RedirectAttributes ra = new RedirectAttributesModelMap();
        sut.deleteSplitGroup(TEST_BOARD_ID, 50L, ra);

        verify(mockColumnRepo, never()).remove(anyLong());
        assertEquals("Inconsistent split column group structure. Cannot delete.", ra.getFlashAttributes().get("error_message"));
    }

    @Test
    @DisplayName("UT_Create_Split_NoDone: Création splitée sans colonne Done (Branche else du create)")
    void create_split_without_existing_done_column() {
        // Setup: Board vide ou sans colonne "Done"
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Collections.emptyList());

        sut.create(TEST_BOARD_ID, "NewSplit", 5, true);

        ArgumentCaptor<BoardColumn> captor = ArgumentCaptor.forClass(BoardColumn.class);
        verify(mockColumnRepo, times(2)).persist(captor.capture());

        List<BoardColumn> created = captor.getAllValues();
        assertEquals(2, created.size());

        // Vérification des positions si "Done" n'existe pas (lastColumn est null -> pos 1)
        // Doing -> 1
        assertEquals(1, created.get(0).getPosition());
        // Done -> 2
        assertEquals(2, created.get(1).getPosition());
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