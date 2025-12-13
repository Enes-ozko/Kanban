package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.StoryRepo;
import fr.uha.ensisa.gl.GL2526.Goat.projest.BoardColumn;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Collection;
import java.util.Comparator;

@Controller
@RequestMapping("/boards/{boardId}/columns")
public class BoardColumnController {

    @Autowired
    private RepoFactory repoFactory;

    @GetMapping("/new")
    public ModelAndView showCreateForm(@PathVariable("boardId") long boardId) {
        ModelAndView mav = new ModelAndView("boardcolumn");
        mav.addObject("boardId", boardId);
        return mav;
    }

    @PostMapping
    public String create(
            @PathVariable("boardId") long boardId,
            @RequestParam("name") String name,
            @RequestParam(value = "maxStories", defaultValue = "0") int maxStories,
            @RequestParam(value = "isSplit", defaultValue = "false") boolean isSplit) { // Ajout du paramètre isSplit

        if (name == null || name.isBlank()) {
            return "redirect:/boards/" + boardId;
        }

        Collection<BoardColumn> existingColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);

        // Si isSplit=true, on décale de 2 (pour les deux colonnes internes)
        final int columnsToInsert = isSplit ? 2 : 1;

        BoardColumn doneColumn = existingColumns.stream()
                .filter(col -> "Done".equalsIgnoreCase(col.getName()))
                .findFirst()
                .orElse(null);

        int targetPosition;

        if (doneColumn != null) {
            targetPosition = doneColumn.getPosition();

            // Décalage de 'Done' et de toutes les colonnes suivantes (+1 ou +2)
            existingColumns.stream()
                    .filter(col -> col.getPosition() >= targetPosition)
                    .forEach(col -> {
                        col.setPosition(col.getPosition() + columnsToInsert);
                        repoFactory.getBoardColumnRepo().persist(col);
                    });

        } else {
            // Pas de Done : Insérer à la fin
            BoardColumn lastColumn = existingColumns.stream()
                    .max(Comparator.comparingInt(BoardColumn::getPosition))
                    .orElse(null);

            targetPosition = lastColumn != null ? lastColumn.getPosition() + 1 : 1;
        }

        // --- CREATION ---
        String baseName = name.trim();

        if (isSplit) {
            // 1. Colonne DOING (WIP appliqué ici)
            BoardColumn columnDoing = new BoardColumn(boardId, baseName + " - DOING", targetPosition, maxStories); // <--- maxStories est ici
            repoFactory.getBoardColumnRepo().persist(columnDoing);

            // 2. Colonne DONE interne (WIP à 0)
            BoardColumn columnDone = new BoardColumn(boardId, baseName + " - DONE", targetPosition + 1, maxStories); // <-- CORRECTION: utilise maxStories
            repoFactory.getBoardColumnRepo().persist(columnDone);

        } else {
            // Mode colonne simple
            BoardColumn newColumn = new BoardColumn(boardId, baseName, targetPosition, maxStories);
            repoFactory.getBoardColumnRepo().persist(newColumn);
        }

        return "redirect:/boards/" + boardId;
    }

    @PostMapping("/{columnId}/move")
    public String moveColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            @RequestParam("newPosition") int newPosition) {

        BoardColumn columnToMove = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToMove == null || columnToMove.getBoardId() != boardId) {
            return "redirect:/boards/" + boardId;
        }

        int oldPosition = columnToMove.getPosition();

        if (oldPosition == newPosition) {
            return "redirect:/boards/" + boardId;
        }

        // Logique de déplacement (inchangée) ...

        columnToMove.setPosition(newPosition);
        repoFactory.getBoardColumnRepo().persist(columnToMove);

        return "redirect:/boards/" + boardId;
    }

    @PostMapping("/{columnId}/delete")
    public String deleteColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            RedirectAttributes redirectAttributes) {

        BoardColumn columnToDelete = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToDelete == null || columnToDelete.getBoardId() != boardId) {
            return "redirect:/boards/" + boardId;
        }

        // NOUVEAU: Interdire la suppression de BACKLOG et DONE (Problème 1)
        if ("BACKLOG".equalsIgnoreCase(columnToDelete.getName()) || "DONE".equalsIgnoreCase(columnToDelete.getName())) {
            redirectAttributes.addFlashAttribute("error_message",
                    "Cannot delete the default column '" + columnToDelete.getName() + "'.");
            return "redirect:/boards/" + boardId;
        }

        long storyCount = repoFactory.getStoryRepo().countByColumnId(columnId);

        if (storyCount > 0) {
            redirectAttributes.addFlashAttribute("error_message",
                    "Cannot delete column '" + columnToDelete.getName() + "'. It contains " + storyCount + " stories.");
            return "redirect:/boards/" + boardId;
        }

        int deletedPosition = columnToDelete.getPosition();

        repoFactory.getBoardColumnRepo().remove(columnId);

        Collection<BoardColumn> allColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);

        allColumns.stream()
                .filter(col -> col.getPosition() > deletedPosition)
                .forEach(col -> {
                    col.setPosition(col.getPosition() - 1);
                    repoFactory.getBoardColumnRepo().persist(col);
                });

        return "redirect:/boards/" + boardId;
    }

    // Dans BoardColumnController.java

    @PostMapping("/{columnId}/edit")
    public String editColumn(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId,
            @RequestParam("name") String newName,
            @RequestParam(value = "maxStories", defaultValue = "0") int newMaxStories) {

        BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            return "redirect:/boards/" + boardId;
        }

        if (newName == null || newName.isBlank()) {
            return "redirect:/boards/" + boardId;
        }

        // NOUVEAU: Bloquer la modification de la limite WIP pour les colonnes par défaut (BACKLOG et DONE)
        boolean isDefaultColumn = "BACKLOG".equalsIgnoreCase(columnToEdit.getName()) ||
                "DONE".equalsIgnoreCase(columnToEdit.getName());

        columnToEdit.setName(newName.trim());

        if (isDefaultColumn) {
            // Si c'est une colonne par défaut, on ignore la valeur envoyée par le formulaire
            // et on la force à 0 (illimité), même si elle était 0 avant.
            columnToEdit.setMaxStories(0);
        } else {
            // Sinon, on applique la nouvelle valeur WIP
            columnToEdit.setMaxStories(newMaxStories);
        }

        repoFactory.getBoardColumnRepo().persist(columnToEdit);

        return "redirect:/boards/" + boardId;
    }

    @GetMapping("/edit/{columnId}")
    public ModelAndView showEditForm(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long columnId) {

        BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId);

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            return new ModelAndView("redirect:/boards/" + boardId);
        }

        // NOUVEAU : Vérifier si c'est une colonne -DOING qui fait partie d'un split.
        if (columnToEdit.getName().endsWith(" - DOING")) {
            // Pour être sûr, on vérifie si la colonne -DONE existe juste après (par position)
            Collection<BoardColumn> allColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);

            boolean isSplitGroup = allColumns.stream()
                    .anyMatch(col -> col.getBoardId() == boardId
                            && col.getPosition() == columnToEdit.getPosition() + 1
                            && col.getName().equals(columnToEdit.getName().replace(" - DOING", " - DONE")));

            if (isSplitGroup) {
                // Renvoie vers le formulaire d'édition du groupe
                ModelAndView mav = new ModelAndView("column-group-edit");
                mav.addObject("boardId", boardId);
                // On retire le suffixe pour afficher le nom de base
                String baseName = columnToEdit.getName().replace(" - DOING", "");
                mav.addObject("columnName", baseName.trim());
                mav.addObject("maxStories", columnToEdit.getMaxStories());
                mav.addObject("columnId", columnId); // ID du DOING (le premier du groupe)
                return mav;
            }
        }

        // ANCIEN : Traitement pour les colonnes simples
        // NOTE: Ceci nécessite l'existence du template 'column-edit.html'
        ModelAndView mav = new ModelAndView("column-edit");
        mav.addObject("boardId", boardId);
        mav.addObject("column", columnToEdit);
        return mav;
    }

    @PostMapping("/{columnId}/edit-group")
    public String editSplitGroup(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long doingColumnId, // C'est l'ID de la colonne -DOING
            @RequestParam("name") String newBaseName,
            @RequestParam(value = "maxStories", defaultValue = "0") int newMaxStories) {

        BoardColumn columnDoing = repoFactory.getBoardColumnRepo().find(doingColumnId);

        if (columnDoing == null || columnDoing.getBoardId() != boardId || !columnDoing.getName().endsWith(" - DOING")) {
            return "redirect:/boards/" + boardId;
        }

        if (newBaseName == null || newBaseName.isBlank()) {
            return "redirect:/boards/" + boardId;
        }

        // 1. Trouver la colonne -DONE correspondante (par convention de nom et position)
        Collection<BoardColumn> allColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);
        BoardColumn columnDone = allColumns.stream()
                .filter(col -> col.getPosition() == columnDoing.getPosition() + 1
                        && col.getName().equals(columnDoing.getName().replace(" - DOING", " - DONE")))
                .findFirst()
                .orElse(null);

        // Si le second élément du split n'est pas trouvé, on ne modifie que le premier (erreur partielle)
        if (columnDone == null) {
            return "redirect:/boards/" + boardId;
        }

        String baseNameTrimmed = newBaseName.trim();

        // 2. Mettre à jour la colonne -DOING
        columnDoing.setName(baseNameTrimmed + " - DOING");
        columnDoing.setMaxStories(newMaxStories);
        repoFactory.getBoardColumnRepo().persist(columnDoing);

        // 3. Mettre à jour la colonne -DONE
        // Attention : la colonne DONE a toujours un maxStories de 0 (WIP non applicable ici)
        columnDone.setName(baseNameTrimmed + " - DONE");
        columnDone.setMaxStories(newMaxStories); // <-- CORRECTION: utilise newMaxStories
        repoFactory.getBoardColumnRepo().persist(columnDone);

        return "redirect:/boards/" + boardId;
    }

    @PostMapping("/{columnId}/delete-group")
    public String deleteSplitGroup(
            @PathVariable("boardId") long boardId,
            @PathVariable("columnId") long doingColumnId, // C'est l'ID de la colonne -DOING
            RedirectAttributes redirectAttributes) {

        BoardColumn columnDoing = repoFactory.getBoardColumnRepo().find(doingColumnId);

        if (columnDoing == null || columnDoing.getBoardId() != boardId || !columnDoing.getName().endsWith(" - DOING")) {
            return "redirect:/boards/" + boardId;
        }

        // 1. Trouver la colonne -DONE correspondante
        Collection<BoardColumn> allColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId);
        BoardColumn columnDone = allColumns.stream()
                .filter(col -> col.getPosition() == columnDoing.getPosition() + 1
                        && col.getName().equals(columnDoing.getName().replace(" - DOING", " - DONE")))
                .findFirst()
                .orElse(null);

        // Sécurité: Si on ne trouve pas les deux, on redirige.
        if (columnDone == null) {
            redirectAttributes.addFlashAttribute("error_message", "Inconsistent split column group structure. Cannot delete.");
            return "redirect:/boards/" + boardId;
        }

        // 2. Vérifier les stories dans les deux colonnes
        long storyCountDoing = repoFactory.getStoryRepo().countByColumnId(doingColumnId);
        long storyCountDone = repoFactory.getStoryRepo().countByColumnId(columnDone.getId());

        if (storyCountDoing > 0 || storyCountDone > 0) {
            String baseName = columnDoing.getName().replace(" - DOING", "");
            redirectAttributes.addFlashAttribute("error_message",
                    "Cannot delete split group '" + baseName.trim() + "'. It contains stories.");
            return "redirect:/boards/" + boardId;
        }

        // 3. Suppression
        int deletedPosition = columnDoing.getPosition();
        repoFactory.getBoardColumnRepo().remove(doingColumnId);
        repoFactory.getBoardColumnRepo().remove(columnDone.getId());

        // 4. Décalage des colonnes suivantes (on décale de 2 positions)
        allColumns.stream()
                .filter(col -> col.getPosition() > deletedPosition + 1) // On filtre les colonnes après la colonne -DONE
                .forEach(col -> {
                    col.setPosition(col.getPosition() - 2);
                    repoFactory.getBoardColumnRepo().persist(col);
                });

        // 5. Mise à jour de la colonne -DONE si elle est décalée (la colonne standard "Done")
        allColumns.stream()
                .filter(col -> col.getPosition() == deletedPosition + 1
                        && col.getName().equals("Done")) // Par exemple si une colonne "Done" standard était juste après le groupe
                .forEach(col -> {
                    col.setPosition(col.getPosition() - 2);
                    repoFactory.getBoardColumnRepo().persist(col);
                });

        return "redirect:/boards/" + boardId;
    }
}