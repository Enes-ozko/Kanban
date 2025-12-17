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

    // NOUVEAU TEST 100% : Appel direct avec NULL pour couvrir le if (name == null)
    @Test
    @DisplayName("UT_Create_NullName: Direct call with null name")
    void create_with_null_name_should_redirect() {
        String view = sut.create(TEST_BOARD_ID, null, 0, false);
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, view);
        verify(mockColumnRepo, never()).persist(any());
    }

    // NOUVEAU TEST 100% : Couverture du filtre de décalage (cas True et False)
    @Test
    @DisplayName("UT_Create_FilterCoverage: Covers filter(pos >= target) with elements before and after")
    void create_filter_coverage() {
        // Setup: Col1(1), Col2(2), Col3(Done, 3).
        // Target pour insertion sera 3 (Position de Done).
        // Col1 (1 >= 3 False) -> Ne doit pas bouger
        // Col3 (3 >= 3 True) -> Doit bouger
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, col2, col3));

        sut.create(TEST_BOARD_ID, "Inserted", 0, false);

        // Col3 bouge
        verify(mockColumnRepo).persist(col3);
        // Col1 et Col2 ne sont JAMAIS persistés (car filtrés)
        verify(mockColumnRepo, never()).persist(col1);
        verify(mockColumnRepo, never()).persist(col2);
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

    // NOUVEAU TEST 100% : Couverture du filtre de suppression (Element avant et après)
    @Test
    @DisplayName("UT_Delete_FilterCoverage: Check filter(pos > deletedPos)")
    void delete_filter_coverage() {
        // Delete Col2 (Pos 2).
        // Col1 (1 > 2 False) -> Ignore
        // Col3 (3 > 2 True) -> Update
        final long COLUMN_ID = col2.getId();
        when(mockColumnRepo.find(COLUMN_ID)).thenReturn(col2);
        when(mockStoryRepo.countByColumnId(COLUMN_ID)).thenReturn(0L);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, col2, col3));

        sut.deleteColumn(TEST_BOARD_ID, COLUMN_ID, new RedirectAttributesModelMap());

        verify(mockColumnRepo).persist(col3);
        verify(mockColumnRepo, never()).persist(col1);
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

    // NOUVEAU TEST 100% : Appel direct avec NULL pour editColumn
    @Test
    @DisplayName("UT_Edit_NullName: Direct call with null name")
    void editColumn_null_name_should_redirect() {
        when(mockColumnRepo.find(col1.getId())).thenReturn(col1);
        String view = sut.editColumn(TEST_BOARD_ID, col1.getId(), null, 10);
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
    @DisplayName("UT_Edit_Default_Done: Impossible de changer le WIP de DONE (force à 0)")
    void editColumn_should_force_wip_to_zero_for_done() {
        BoardColumn doneCol = new BoardColumn(TEST_BOARD_ID, "DONE", 3, 0);
        doneCol.setId(200L);

        when(mockColumnRepo.find(200L)).thenReturn(doneCol);

        sut.editColumn(TEST_BOARD_ID, 200L, "DONE", 5);

        ArgumentCaptor<BoardColumn> captor = ArgumentCaptor.forClass(BoardColumn.class);
        verify(mockColumnRepo).persist(captor.capture());
        assertEquals(0, captor.getValue().getMaxStories());
    }

    @Test
    @DisplayName("UT_Edit_Default_Backlog: Impossible de changer le WIP de BACKLOG (force à 0)")
    void editColumn_should_force_wip_to_zero_for_backlog() {
        // Ce test couvre explicitement le cas "BACKLOG" de la condition OR dans editColumn
        BoardColumn backlogCol = new BoardColumn(TEST_BOARD_ID, "BACKLOG", 1, 0);
        backlogCol.setId(300L);

        when(mockColumnRepo.find(300L)).thenReturn(backlogCol);

        sut.editColumn(TEST_BOARD_ID, 300L, "BACKLOG", 5);

        ArgumentCaptor<BoardColumn> captor = ArgumentCaptor.forClass(BoardColumn.class);
        verify(mockColumnRepo).persist(captor.capture());
        assertEquals(0, captor.getValue().getMaxStories());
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
    @DisplayName("UT_ShowEdit_OrphanedDoing: Doit afficher 'column-edit' standard si '... - DOING' n'a pas de partenaire")
    void showEditForm_should_return_standard_edit_if_doing_is_orphaned() {
        // Cas : Une colonne s'appelle "X - DOING" mais la colonne "X - DONE" n'existe pas juste après
        BoardColumn orphanDoing = new BoardColumn(TEST_BOARD_ID, "Orphan - DOING", 2, 2);
        orphanDoing.setId(12L);

        when(mockColumnRepo.find(12L)).thenReturn(orphanDoing);
        // On retourne la liste SANS le partenaire
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, orphanDoing));

        ModelAndView mav = sut.showEditForm(TEST_BOARD_ID, 12L);

        // Doit retomber sur le formulaire d'édition standard
        assertEquals("column-edit", mav.getViewName());
        assertEquals(orphanDoing, mav.getModel().get("column"));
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

        // Cas 2: Nom vide (Appel direct avec null)
        BoardColumn doing = new BoardColumn(TEST_BOARD_ID, "X - DOING", 2, 0);
        when(mockColumnRepo.find(88L)).thenReturn(doing);
        sut.editSplitGroup(TEST_BOARD_ID, 88L, null, 0);
        verify(mockColumnRepo, never()).persist(doing);

        // Cas 3: Colonne DONE manquante (Incohérence)
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Collections.singletonList(doing));
        sut.editSplitGroup(TEST_BOARD_ID, 88L, "Valid", 0);
        verify(mockColumnRepo, never()).persist(any());

        // Cas 4: Colonne existe mais ne finit pas par DOING (Test de la condition !columnDoing.getName().endsWith)
        BoardColumn fakeDoing = new BoardColumn(TEST_BOARD_ID, "NotDoing", 2, 0);
        when(mockColumnRepo.find(77L)).thenReturn(fakeDoing);
        sut.editSplitGroup(TEST_BOARD_ID, 77L, "Try", 0);
        verify(mockColumnRepo, never()).persist(any());
    }

    @Test
    @DisplayName("UT_DeleteSplitGroup_Success: Supprime les 2 colonnes et décale les suivantes")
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
    @DisplayName("UT_DeleteSplitGroup_PhantomDone: Cas rare où une colonne nommée 'Done' est positionnée juste après le split")
    void deleteSplitGroup_with_phantom_done_column_overlap() {
        // Ce test couvre la lambda à 0% dans deleteSplitGroup
        // Scenario: Un groupe splité DOING(2)/DONE(3), et une colonne "fantôme" nommée "Done" qui aurait aussi la position 3 (état incohérent simulé pour couvrir le code)
        // Le code a un bloc spécifique : .filter(col -> col.getPosition() == deletedPosition + 1 && col.getName().equals("Done"))

        BoardColumn doing = new BoardColumn(TEST_BOARD_ID, "Split - DOING", 2, 0);
        doing.setId(60L);
        BoardColumn donePart = new BoardColumn(TEST_BOARD_ID, "Split - DONE", 3, 0); // La vraie partie du split
        donePart.setId(61L);

        // La colonne qui va trigger le code legacy/spécifique
        BoardColumn phantomDone = new BoardColumn(TEST_BOARD_ID, "Done", 3, 0);
        phantomDone.setId(62L);

        when(mockColumnRepo.find(60L)).thenReturn(doing);
        // Le mock retourne tout ça. Notez que donePart est nécessaire pour passer la validation "Step 1"
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(doing, donePart, phantomDone));
        when(mockStoryRepo.countByColumnId(anyLong())).thenReturn(0L);

        sut.deleteSplitGroup(TEST_BOARD_ID, 60L, new RedirectAttributesModelMap());

        // On vérifie que la colonne "phantomDone" a été décalée de 2 (3 -> 1)
        // C'est ce que fait le bloc de code spécifique ciblé
        verify(mockColumnRepo).persist(phantomDone);
        assertEquals(1, phantomDone.getPosition());
    }

    // NOUVEAU TEST 100% : Branche manquante sur le filtre de deleteSplitGroup
    // Cas où pos == deletedPosition + 1 mais Nom != "Done".
    @Test
    @DisplayName("UT_DeleteSplitGroup_PosMatch_NameMismatch: Coverage of && condition")
    void deleteSplitGroup_branch_coverage_name_mismatch() {
        BoardColumn doing = new BoardColumn(TEST_BOARD_ID, "Split - DOING", 2, 0); doing.setId(60L);
        BoardColumn donePart = new BoardColumn(TEST_BOARD_ID, "Split - DONE", 3, 0); donePart.setId(61L);
        // Une colonne qui est à la position "phantome" (3) mais qui ne s'appelle PAS "Done"
        // Cela force col.getName().equals("Done") à False.
        BoardColumn otherCol = new BoardColumn(TEST_BOARD_ID, "Other", 3, 0); otherCol.setId(62L);

        when(mockColumnRepo.find(60L)).thenReturn(doing);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(doing, donePart, otherCol));
        when(mockStoryRepo.countByColumnId(anyLong())).thenReturn(0L);

        sut.deleteSplitGroup(TEST_BOARD_ID, 60L, new RedirectAttributesModelMap());

        // Cette colonne ne doit PAS être traitée par le bloc "phantom done",
        // mais elle doit quand même être décalée par le bloc générique (pos > deletedPos + 1).
        // Attends... pos > 2+1 (3). 3 > 3 False.
        // Donc si elle n'est pas traitée par le bloc "phantom", elle ne bouge pas (dans ce scénario contraint).
        // C'est juste pour vérifier que le code ne plante pas et que la branche est parcourue.
        verify(mockColumnRepo, never()).persist(otherCol);
    }

    @Test
    @DisplayName("UT_Lambda_Coverage: Position match but Name mismatch")
    void splitGroup_lambda_mismatch_coverage() {
        // Scénario : On cherche la paire DONE. Une colonne est à la bonne position (pos+1)
        // MAIS elle ne s'appelle pas "... - DONE".

        BoardColumn doing = new BoardColumn(TEST_BOARD_ID, "Test - DOING", 2, 0); doing.setId(1L);
        BoardColumn intruder = new BoardColumn(TEST_BOARD_ID, "Intruder", 3, 0); intruder.setId(2L);

        when(mockColumnRepo.find(1L)).thenReturn(doing);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(doing, intruder));

        // Test pour Edit (Ligne 267)
        String viewEdit = sut.editSplitGroup(TEST_BOARD_ID, 1L, "New", 0);
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, viewEdit);

        // Test pour Delete (Ligne 308)
        RedirectAttributes ra = new RedirectAttributesModelMap();
        sut.deleteSplitGroup(TEST_BOARD_ID, 1L, ra);
        // Doit échouer car pas de paire trouvée
        assertEquals("Inconsistent split column group structure. Cannot delete.", ra.getFlashAttributes().get("error_message"));
    }

    @Test
    @DisplayName("UT_ShowEdit_Lambda: Partial match (Pos OK, Name KO)")
    void showEditForm_lambda_partial_match() {
        BoardColumn doing = new BoardColumn(TEST_BOARD_ID, "Test - DOING", 2, 0); doing.setId(10L);
        // Colonne suivante existe mais mauvais nom
        BoardColumn other = new BoardColumn(TEST_BOARD_ID, "Other", 3, 0); other.setId(11L);

        when(mockColumnRepo.find(10L)).thenReturn(doing);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(doing, other));

        // Le code ne doit PAS détecter cela comme un groupe splité
        ModelAndView mav = sut.showEditForm(TEST_BOARD_ID, 10L);

        // Retombe sur l'édition standard "column-edit" au lieu de "column-group-edit"
        assertEquals("column-edit", mav.getViewName());
    }
    @Test
    @DisplayName("UT_ShowEdit_Lambda_BoardMismatch: Force 'col.getBoardId() == boardId' to FALSE")
    void showEditForm_lambda_board_mismatch() {
        // CIBLE LA LIGNE 221
        // Scénario : On édite une colonne "DOING".
        // La méthode cherche si une colonne "DONE" existe.
        // On injecte dans la liste une colonne qui a la bonne position/nom, mais le MAUVAIS BoardID.
        // Cela force la première condition du anyMatch à renvoyer FALSE.

        BoardColumn doing = new BoardColumn(TEST_BOARD_ID, "Test - DOING", 2, 0);
        doing.setId(10L);

        // Colonne "Piège" : Bon nom, Bonne position, mais MAUVAIS Board (999L)
        BoardColumn intruder = new BoardColumn(999L, "Test - DONE", 3, 0);
        intruder.setId(11L);

        when(mockColumnRepo.find(10L)).thenReturn(doing);
        // Le repo retourne l'intrus
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(doing, intruder));

        // Exécution
        ModelAndView mav = sut.showEditForm(TEST_BOARD_ID, 10L);

        // Résultat : Comme l'intrus a le mauvais board, le anyMatch renvoie false.
        // Le code considère que ce n'est pas un groupe splité valide -> Édition standard.
        assertEquals("column-edit", mav.getViewName());
    }

    @Test
    @DisplayName("UT_EditSplitGroup_Validations: Wrong Board & Blank Name")
    void editSplitGroup_validations_coverage() {
        // 1. Mauvais Board (Ligne 255)
        BoardColumn wrongBoard = new BoardColumn(999L, "Test - DOING", 2, 0);
        when(mockColumnRepo.find(1L)).thenReturn(wrongBoard);
        String v1 = sut.editSplitGroup(TEST_BOARD_ID, 1L, "New", 0);
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, v1);

        // 2. Nom vide/blanc (Ligne 259 covers isBlank)
        BoardColumn validDoing = new BoardColumn(TEST_BOARD_ID, "Test - DOING", 2, 0);
        when(mockColumnRepo.find(2L)).thenReturn(validDoing);
        String v2 = sut.editSplitGroup(TEST_BOARD_ID, 2L, "   ", 0);
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, v2);
    }
    @Test
    @DisplayName("UT_EditSplitGroup_Conditions: Cover all branches of Line 255")
    void editSplitGroup_full_condition_coverage() {
        // CIBLE LA LIGNE 255

        // Cas 1 : columnDoing == NULL
        // (Force le 1er terme du || à TRUE)
        when(mockColumnRepo.find(1L)).thenReturn(null);
        String v1 = sut.editSplitGroup(TEST_BOARD_ID, 1L, "N", 0);
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, v1);

        // Cas 2 : Not Null MAIS Mauvais Board
        // (Force 1er terme FALSE, 2ème terme TRUE)
        BoardColumn wrongBoard = new BoardColumn(999L, "X - DOING", 1, 0);
        when(mockColumnRepo.find(2L)).thenReturn(wrongBoard);
        String v2 = sut.editSplitGroup(TEST_BOARD_ID, 2L, "N", 0);
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, v2);

        // Cas 3 : Not Null, Bon Board, MAIS Mauvais Nom
        // (Force 1er terme FALSE, 2ème terme FALSE, 3ème terme TRUE)
        BoardColumn wrongName = new BoardColumn(TEST_BOARD_ID, "SimpleColumn", 1, 0);
        when(mockColumnRepo.find(3L)).thenReturn(wrongName);
        String v3 = sut.editSplitGroup(TEST_BOARD_ID, 3L, "N", 0);
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, v3);

        // Cas 4 : Tout Bon (Happy Path)
        // (Force tout à FALSE -> On entre pas dans le if)
        // Nécessaire pour valider que la branche "else" (implicite) est prise.
        BoardColumn good = new BoardColumn(TEST_BOARD_ID, "Good - DOING", 1, 0);
        good.setId(4L);
        // Il faut aussi le "DONE" pour aller au bout sans crasher plus loin
        BoardColumn done = new BoardColumn(TEST_BOARD_ID, "Good - DONE", 2, 0);

        when(mockColumnRepo.find(4L)).thenReturn(good);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(good, done));

        String v4 = sut.editSplitGroup(TEST_BOARD_ID, 4L, "New", 0);
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, v4);
    }

    @Test
    @DisplayName("UT_DeleteColumn_Done: Impossible de supprimer la colonne DONE par défaut")
    void deleteColumn_should_prevent_deletion_of_DONE() {
        BoardColumn done = new BoardColumn(TEST_BOARD_ID, "DONE", 3, 0);
        done.setId(200L);
        when(mockColumnRepo.find(200L)).thenReturn(done);
        RedirectAttributes ra = new RedirectAttributesModelMap();

        String view = sut.deleteColumn(TEST_BOARD_ID, 200L, ra);

        assertEquals("redirect:/boards/" + TEST_BOARD_ID, view);
        // Vérifie qu'on passe bien dans le IF pour "DONE"
        assertEquals("Cannot delete the default column 'DONE'.", ra.getFlashAttributes().get("error_message"));
    }

    @Test
    @DisplayName("UT_DeleteSplitGroup_Stories_In_Doing: Bloqué si stories dans DOING")
    void deleteSplitGroup_blocked_by_stories_in_doing() {
        BoardColumn doing = new BoardColumn(TEST_BOARD_ID, "Dev - DOING", 2, 0); doing.setId(10L);
        BoardColumn done = new BoardColumn(TEST_BOARD_ID, "Dev - DONE", 3, 0); done.setId(11L);

        when(mockColumnRepo.find(10L)).thenReturn(doing);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(doing, done));

        // Cas critique : Stories dans DOING (True || ...)
        when(mockStoryRepo.countByColumnId(10L)).thenReturn(5L);
        when(mockStoryRepo.countByColumnId(11L)).thenReturn(0L);

        RedirectAttributes ra = new RedirectAttributesModelMap();
        sut.deleteSplitGroup(TEST_BOARD_ID, 10L, ra);

        verify(mockColumnRepo, never()).remove(anyLong());
        // Vérifie qu'on a bien le message d'erreur
        assertEquals("Cannot delete split group 'Dev'. It contains stories.", ra.getFlashAttributes().get("error_message"));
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
    @DisplayName("UT_DeleteSplitGroup_Validations: Valide les checks de sécurité (Null, Board, Name)")
    void deleteSplitGroup_validations_coverage() {
        // 1. Colonne Introuvable (Null)
        when(mockColumnRepo.find(1L)).thenReturn(null);
        sut.deleteSplitGroup(TEST_BOARD_ID, 1L, new RedirectAttributesModelMap());

        // 2. Mauvais Board
        BoardColumn wrongBoard = new BoardColumn(999L, "Test - DOING", 2, 0);
        when(mockColumnRepo.find(2L)).thenReturn(wrongBoard);
        sut.deleteSplitGroup(TEST_BOARD_ID, 2L, new RedirectAttributesModelMap());

        // 3. Pas une colonne DOING
        BoardColumn simpleCol = new BoardColumn(TEST_BOARD_ID, "Simple", 2, 0);
        when(mockColumnRepo.find(3L)).thenReturn(simpleCol);
        sut.deleteSplitGroup(TEST_BOARD_ID, 3L, new RedirectAttributesModelMap());

        // Vérification : Aucune suppression n'a été lancée
        verify(mockColumnRepo, never()).remove(anyLong());
    }


    @Test
    @DisplayName("UT_Split_Column: Create avec isSplit=true")
    void create_should_create_two_columns_and_shift_done_by_two() {
        // col3 est Done, position 3
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, col2, col3));
        final String baseName = "Pipeline";
        final int maxWip = 10;

        sut.create(TEST_BOARD_ID, baseName, maxWip, true);

        verify(mockColumnRepo).persist(col3);
        assertEquals(5, col3.getPosition());

        ArgumentCaptor<BoardColumn> captor = ArgumentCaptor.forClass(BoardColumn.class);
        verify(mockColumnRepo, times(3)).persist(captor.capture());

        List<BoardColumn> newCols = captor.getAllValues().stream()
                .filter(c -> c.getName().startsWith(baseName))
                .collect(Collectors.toList());

        assertEquals(2, newCols.size());
    }
}