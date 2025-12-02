package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.servlet.view.RedirectView;

import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.BoardColumnRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;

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

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(mockRepoFactory.getBoardColumnRepo()).thenReturn(mockColumnRepo);
    }

    @Test
    @DisplayName("UT_01: Doit créer et persister une nouvelle colonne")
    void create_should_persist_new_column() {
        final String newName = "Test Review";
        when(mockColumnRepo.findByBoardId(TEST_BOARD_ID)).thenReturn(Collections.emptyList());
        RedirectView result = sut.create(TEST_BOARD_ID, newName);

        // 1. Vérifie la redirection correcte
        assertEquals("/boards/" + TEST_BOARD_ID, result.getUrl(), "Doit rediriger vers la page du Board.");

        // 2. Vérifie que la méthode persist a été appelée exactement une fois
        verify(mockColumnRepo, times(1)).persist(any(BoardColumn.class));
    }

    @Test
    @DisplayName("UT_02: Ne doit pas persister si le nom de la colonne est vide")
    void create_should_not_persist_if_name_is_blank() {
        final String emptyName = "";
        RedirectView result = sut.create(TEST_BOARD_ID, emptyName);

        // 1. Vérifie la redirection correcte
        assertEquals("/boards/" + TEST_BOARD_ID, result.getUrl(), "Doit rediriger vers le Board.");

        // 2. Vérifie qu'aucune persistance n'a eu lieu
        verify(mockColumnRepo, never()).persist(any(BoardColumn.class));
    }
}