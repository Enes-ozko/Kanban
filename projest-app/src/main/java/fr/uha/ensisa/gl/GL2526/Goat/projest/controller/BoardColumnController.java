package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping; // NOUVEAU
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView; // NOUVEAU
import org.springframework.web.servlet.view.RedirectView;

import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn; // NOUVEAU
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;

@Controller
@RequestMapping("/boards/{boardId}/columns") // Les URL de ce contrôleur sont /boards/{boardId}/columns
public class BoardColumnController {

    @Autowired
    private RepoFactory repoFactory;

    // --- 1. AFFICHER LE FORMULAIRE DE CRÉATION (GET /boards/{boardId}/columns/new) ---
    // Nous utilisons '/new' pour afficher le formulaire dans le template 'boardcolumn'
    @GetMapping("/new")
    public ModelAndView showCreateForm(@PathVariable("boardId") long boardId) {
        ModelAndView mav = new ModelAndView("boardcolumn");
        mav.addObject("boardId", boardId);
        return mav;
    }

    // --- 2. TRAITER LA CRÉATION (POST /boards/{boardId}/columns) ---
    @PostMapping // Le formulaire de la vue va poster ici.
    public RedirectView create(
            @PathVariable("boardId") long boardId,
            @RequestParam("name") String name) {

        if (name == null || name.isBlank()) {
            return new RedirectView("/boards/" + boardId); // Redirige si le nom est vide
        }

        // 1. Déterminer la position (ajoute après la dernière colonne existante)
        long lastPosition = repoFactory.getBoardColumnRepo()
                .findByBoardId(boardId)
                .stream()
                .mapToLong(BoardColumn::getPosition)
                .max()
                .orElse(0);

        // 2. Créer l'entité BoardColumn
        BoardColumn newColumn = new BoardColumn(boardId, name.trim(), (int) (lastPosition + 1));
        repoFactory.getBoardColumnRepo().persist(newColumn);

        // 3. Rediriger vers la vue du Board (page de votre ami)
        return new RedirectView("/boards/" + boardId);
    }
}