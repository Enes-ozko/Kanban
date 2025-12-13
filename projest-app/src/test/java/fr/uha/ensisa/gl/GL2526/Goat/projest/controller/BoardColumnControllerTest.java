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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.TestInstance;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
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

    // Variables pour les tests de groupe splité
    private BoardColumn splitDoing;
    private BoardColumn splitDone;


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

        splitDoing = new BoardColumn(TEST_BOARD_ID, "Review - DOING", 3, 5);
        splitDoing.setId(10L);
        splitDone = new BoardColumn(TEST_BOARD_ID, "Review - DONE", 4, 5);
        splitDone.setId(11L);
    }

    // --- TESTS POUR CREATE (incluant Split Group) ---

    @Test
    @DisplayName("UT_01: Create doit insérer AVANT 'Done' et décaler Done")
    void create_should_insert_before_done_and_shift_done() {
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, col2, col3));
        final String newName = "In Review";

        sut.create(TEST_BOARD_ID, newName, 0, false);

        // Vérification du décalage
        verify(mockColumnRepo).persist(col3);
        assertEquals(4, col3.getPosition());

        ArgumentCaptor<BoardColumn> columnCaptor = ArgumentCaptor.forClass(BoardColumn.class);
        verify(mockColumnRepo, times(2)).persist(columnCaptor.capture());

        BoardColumn newCol = columnCaptor.getAllValues().stream()
                .filter(c -> c.getName().equals(newName))
                .findFirst().orElseThrow();
        assertEquals(3, newCol.getPosition());
    }

    @Test
    @DisplayName("UT_Split_Create_WIP: Create Split doit créer deux colonnes avec la même limite WIP et décaler de +2")
    void create_split_should_create_two_columns_with_same_wip_and_shift_by_two() {
        // col3 est Done, position 3
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, col2, col3));
        final String baseName = "Pipeline";
        final int maxWip = 8; // Limite WIP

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

        // La première colonne (Doing)
        BoardColumn doing = newCols.stream().filter(c -> c.getName().endsWith("DOING")).findFirst().orElseThrow();
        assertEquals(baseName + " - DOING", doing.getName());
        assertEquals(3, doing.getPosition());
        assertEquals(maxWip, doing.getMaxStories(), "Le WIP doit être la limite définie.");

        // La deuxième colonne (Done interne)
        BoardColumn doneInternal = newCols.stream().filter(c -> c.getName().endsWith("DONE")).findFirst().orElseThrow();
        assertEquals(baseName + " - DONE", doneInternal.getName());
        assertEquals(4, doneInternal.getPosition());
        // Le WIP doit être la même limite pour DONE interne.
        assertEquals(maxWip, doneInternal.getMaxStories(), "Le WIP doit être la même limite pour DONE interne.");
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

    // --- TESTS POUR DELETE ---

    @Test
    @DisplayName("UT_10: Delete valide (colonne simple)")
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
    @DisplayName("UT_Delete_Default_BACKLOG: Suppression de BACKLOG doit échouer")
    void deleteColumn_should_fail_for_backlog() {
        final BoardColumn backlog = new BoardColumn(TEST_BOARD_ID, "BACKLOG", 0, 0);
        backlog.setId(99L);
        when(mockColumnRepo.find(99L)).thenReturn(backlog);
        RedirectAttributes ra = new RedirectAttributesModelMap();
        sut.deleteColumn(TEST_BOARD_ID, 99L, ra);
        assertEquals("Cannot delete the default column 'BACKLOG'.", ra.getFlashAttributes().get("error_message"));
        verify(mockColumnRepo, never()).remove(anyLong());
    }

    // --- TESTS POUR EDIT ---

    @Test
    @DisplayName("UT_12: Edit valide (colonne simple)")
    void editColumn_should_update_name_and_maxStories_and_persist() {
        final long COLUMN_ID = col1.getId();
        when(mockColumnRepo.find(COLUMN_ID)).thenReturn(col1);

        String viewName = sut.editColumn(TEST_BOARD_ID, COLUMN_ID, "New Name", 15);

        verify(mockColumnRepo).persist(col1);
        assertEquals("New Name", col1.getName());
        assertEquals(15, col1.getMaxStories());
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, viewName);
    }

    @Test
    @DisplayName("UT_Edit_Default_WIP_Blocked: Edit sur DONE doit ignorer le WIP max Stories et le forcer à 0")
    void editColumn_should_ignore_wip_for_done() {
        final BoardColumn done = new BoardColumn(TEST_BOARD_ID, "DONE", 5, 10); // Simuler une ancienne limite de 10
        done.setId(98L);
        when(mockColumnRepo.find(98L)).thenReturn(done);

        // Tenter de changer la limite à 50
        sut.editColumn(TEST_BOARD_ID, 98L, "DONE", 50);

        verify(mockColumnRepo).persist(done);
        assertEquals(0, done.getMaxStories(), "Le WIP doit être forcé à 0 (illimité) pour DONE.");
    }

    // --- TESTS POUR EDIT SPLIT GROUP ---

    @Test
    @DisplayName("UT_ShowEdit_Split: Show Edit Form doit retourner 'column-group-edit' pour un groupe splité")
    void showEditForm_should_return_group_edit_view_for_split_column() {
        when(mockColumnRepo.find(splitDoing.getId())).thenReturn(splitDoing);
        // On mocke la liste pour s'assurer que le code trouve la colonne DONE interne juste après
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, splitDoing, splitDone, col3));

        ModelAndView mav = sut.showEditForm(TEST_BOARD_ID, splitDoing.getId());

        assertEquals("column-group-edit", mav.getViewName());
        assertEquals(5, mav.getModel().get("maxStories"), "Doit renvoyer la limite WIP du DOING.");
        assertEquals("Review", mav.getModel().get("columnName"), "Doit renvoyer le nom de base.");
    }

    @Test
    @DisplayName("UT_EditGroup: Edit Split Group doit mettre à jour le nom et le WIP des deux colonnes")
    void editSplitGroup_should_update_both_columns_name_and_wip() {
        final long doingId = splitDoing.getId();
        final int newWip = 15;
        final String newBaseName = "QA";

        when(mockColumnRepo.find(doingId)).thenReturn(splitDoing);
        // Simuler le contexte où les deux colonnes existent
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(splitDoing, splitDone));

        String viewName = sut.editSplitGroup(TEST_BOARD_ID, doingId, newBaseName, newWip);

        // Vérification de la colonne DOING
        assertEquals(newBaseName + " - DOING", splitDoing.getName());
        assertEquals(newWip, splitDoing.getMaxStories());

        // Vérification de la colonne DONE interne
        assertEquals(newBaseName + " - DONE", splitDone.getName());
        // Le WIP doit être mis à jour sur DONE
        assertEquals(newWip, splitDone.getMaxStories(), "Le WIP doit être mis à jour sur DONE interne.");

        verify(mockColumnRepo, times(2)).persist(any(BoardColumn.class));
        assertEquals("redirect:/boards/" + TEST_BOARD_ID, viewName);
    }

    // --- TESTS POUR DELETE SPLIT GROUP ---

    @Test
    @DisplayName("UT_DeleteGroup: Delete Split Group doit supprimer les deux colonnes et décaler de -2")
    void deleteSplitGroup_should_remove_both_and_shift_subsequent_positions() {
        // Setup : col1(1), col2(2), splitDoing(3), splitDone(4), col3(5)
        col3.setPosition(5); // Ajustement pour que col3 soit derrière le groupe
        final long doingId = splitDoing.getId();

        when(mockColumnRepo.find(doingId)).thenReturn(splitDoing);
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Arrays.asList(col1, col2, splitDoing, splitDone, col3));
        when(mockStoryRepo.countByColumnId(anyLong())).thenReturn(0L); // Pas de stories

        RedirectAttributes ra = new RedirectAttributesModelMap();
        sut.deleteSplitGroup(TEST_BOARD_ID, doingId, ra);

        // Vérifications de la suppression
        verify(mockColumnRepo).remove(splitDoing.getId());
        verify(mockColumnRepo).remove(splitDone.getId());

        // Vérification du décalage (-2)
        verify(mockColumnRepo).persist(col3); // col3 devrait être la seule persistée pour le décalage
        assertEquals(3, col3.getPosition(), "La colonne 'Done' (pos 5) doit se décaler à 3.");
        assertFalse(ra.getFlashAttributes().containsKey("error_message"));
    }
}