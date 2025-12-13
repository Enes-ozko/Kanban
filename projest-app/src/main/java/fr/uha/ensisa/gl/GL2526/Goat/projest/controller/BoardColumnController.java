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
    public ModelAndView showCreateForm(@PathVariable("boardId") final long boardId) { // Added final
        final ModelAndView mav = new ModelAndView("boardcolumn"); // Added final
        mav.addObject("boardId", boardId);
        return mav;
    }

    @PostMapping
    public String create(
            @PathVariable("boardId") final long boardId, // Added final
            @RequestParam("name") final String name, // Added final
            @RequestParam(value = "maxStories", defaultValue = "0") final int maxStories, // Added final
            @RequestParam(value = "isSplit", defaultValue = "false") final boolean isSplit) { // Added final

        if (name == null || name.isBlank()) {
            return "redirect:/boards/" + boardId;
        }

        final Collection<BoardColumn> existingColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId); // Added final

        // Si isSplit=true, on décale de 2 (pour les deux colonnes internes)
        final int columnsToInsert = isSplit ? 2 : 1;

        final BoardColumn doneColumn = existingColumns.stream() // Added final
                .filter(col -> "Done".equalsIgnoreCase(col.getName()))
                .findFirst()
                .orElse(null);

        final int targetPosition; // Added final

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
            final BoardColumn lastColumn = existingColumns.stream() // Added final
                    .max(Comparator.comparingInt(BoardColumn::getPosition))
                    .orElse(null);

            targetPosition = lastColumn != null ? lastColumn.getPosition() + 1 : 1;
        }

        // --- CREATION ---
        final String baseName = name.trim(); // Added final

        if (isSplit) {
            // 1. Colonne DOING (WIP appliqué ici)
            final BoardColumn columnDoing = new BoardColumn(boardId, baseName + " - DOING", targetPosition, maxStories); // Added final
            repoFactory.getBoardColumnRepo().persist(columnDoing);

            // 2. Colonne DONE interne (WIP à la même limite)
            final BoardColumn columnDone = new BoardColumn(boardId, baseName + " - DONE", targetPosition + 1, maxStories); // Added final + CORRECTION
            repoFactory.getBoardColumnRepo().persist(columnDone);

        } else {
            // Mode colonne simple
            final BoardColumn newColumn = new BoardColumn(boardId, baseName, targetPosition, maxStories); // Added final
            repoFactory.getBoardColumnRepo().persist(newColumn);
        }

        return "redirect:/boards/" + boardId;
    }

    @PostMapping("/{columnId}/move")
    public String moveColumn(
            @PathVariable("boardId") final long boardId, // Added final
            @PathVariable("columnId") final long columnId, // Added final
            @RequestParam("newPosition") final int newPosition) { // Added final

        final BoardColumn columnToMove = repoFactory.getBoardColumnRepo().find(columnId); // Added final

        if (columnToMove == null || columnToMove.getBoardId() != boardId) {
            return "redirect:/boards/" + boardId;
        }

        final int oldPosition = columnToMove.getPosition(); // Added final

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
            @PathVariable("boardId") final long boardId, // Added final
            @PathVariable("columnId") final long columnId, // Added final
            final RedirectAttributes redirectAttributes) { // Added final

        final BoardColumn columnToDelete = repoFactory.getBoardColumnRepo().find(columnId); // Added final

        if (columnToDelete == null || columnToDelete.getBoardId() != boardId) {
            return "redirect:/boards/" + boardId;
        }

        // NOUVEAU: Interdire la suppression de BACKLOG et DONE (Problème 1)
        if ("BACKLOG".equalsIgnoreCase(columnToDelete.getName()) || "DONE".equalsIgnoreCase(columnToDelete.getName())) {
            redirectAttributes.addFlashAttribute("error_message",
                    "Cannot delete the default column '" + columnToDelete.getName() + "'.");
            return "redirect:/boards/" + boardId;
        }

        final long storyCount = repoFactory.getStoryRepo().countByColumnId(columnId); // Added final

        if (storyCount > 0) {
            redirectAttributes.addFlashAttribute("error_message",
                    "Cannot delete column '" + columnToDelete.getName() + "'. It contains " + storyCount + " stories.");
            return "redirect:/boards/" + boardId;
        }

        final int deletedPosition = columnToDelete.getPosition(); // Added final

        repoFactory.getBoardColumnRepo().remove(columnId);

        final Collection<BoardColumn> allColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId); // Added final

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
            @PathVariable("boardId") final long boardId, // Added final
            @PathVariable("columnId") final long columnId, // Added final
            @RequestParam("name") final String newName, // Added final
            @RequestParam(value = "maxStories", defaultValue = "0") final int newMaxStories) { // Added final

        final BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId); // Added final

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            return "redirect:/boards/" + boardId;
        }

        if (newName == null || newName.isBlank()) {
            return "redirect:/boards/" + boardId;
        }

        // NOUVEAU: Bloquer la modification de la limite WIP pour les colonnes par défaut (BACKLOG et DONE)
        final boolean isDefaultColumn = "BACKLOG".equalsIgnoreCase(columnToEdit.getName()) || // Added final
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
            @PathVariable("boardId") final long boardId, // Added final
            @PathVariable("columnId") final long columnId) { // Added final

        final BoardColumn columnToEdit = repoFactory.getBoardColumnRepo().find(columnId); // Added final

        if (columnToEdit == null || columnToEdit.getBoardId() != boardId) {
            return new ModelAndView("redirect:/boards/" + boardId);
        }

        // NOUVEAU : Vérifier si c'est une colonne -DOING qui fait partie d'un split.
        if (columnToEdit.getName().endsWith(" - DOING")) {
            // Pour être sûr, on vérifie si la colonne -DONE existe juste après (par position)
            final Collection<BoardColumn> allColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId); // Added final

            final boolean isSplitGroup = allColumns.stream() // Added final
                    .anyMatch(col -> col.getBoardId() == boardId
                            && col.getPosition() == columnToEdit.getPosition() + 1
                            && col.getName().equals(columnToEdit.getName().replace(" - DOING", " - DONE")));

            if (isSplitGroup) {
                // Renvoie vers le formulaire d'édition du groupe
                final ModelAndView mav = new ModelAndView("column-group-edit"); // Added final
                mav.addObject("boardId", boardId);
                // On retire le suffixe pour afficher le nom de base
                final String baseName = columnToEdit.getName().replace(" - DOING", ""); // Added final
                mav.addObject("columnName", baseName.trim());
                mav.addObject("maxStories", columnToEdit.getMaxStories());
                mav.addObject("columnId", columnId); // ID du DOING (le premier du groupe)
                return mav;
            }
        }

        // ANCIEN : Traitement pour les colonnes simples
        // NOTE: Ceci nécessite l'existence du template 'column-edit.html'
        final ModelAndView mav = new ModelAndView("column-edit"); // Added final
        mav.addObject("boardId", boardId);
        mav.addObject("column", columnToEdit);
        return mav;
    }

    @PostMapping("/{columnId}/edit-group")
    public String editSplitGroup(
            @PathVariable("boardId") final long boardId, // Added final
            @PathVariable("columnId") final long doingColumnId, // Added final
            @RequestParam("name") final String newBaseName, // Added final
            @RequestParam(value = "maxStories", defaultValue = "0") final int newMaxStories) { // Added final

        final BoardColumn columnDoing = repoFactory.getBoardColumnRepo().find(doingColumnId); // Added final

        if (columnDoing == null || columnDoing.getBoardId() != boardId || !columnDoing.getName().endsWith(" - DOING")) {
            return "redirect:/boards/" + boardId;
        }

        if (newBaseName == null || newBaseName.isBlank()) {
            return "redirect:/boards/" + boardId;
        }

        // 1. Trouver la colonne -DONE correspondante (par convention de nom et position)
        final Collection<BoardColumn> allColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId); // Added final
        final BoardColumn columnDone = allColumns.stream() // Added final
                .filter(col -> col.getPosition() == columnDoing.getPosition() + 1
                        && col.getName().equals(columnDoing.getName().replace(" - DOING", " - DONE")))
                .findFirst()
                .orElse(null);

        // Si le second élément du split n'est pas trouvé, on ne modifie que le premier (erreur partielle)
        if (columnDone == null) {
            return "redirect:/boards/" + boardId;
        }

        final String baseNameTrimmed = newBaseName.trim(); // Added final

        // 2. Mettre à jour la colonne -DOING
        columnDoing.setName(baseNameTrimmed + " - DOING");
        columnDoing.setMaxStories(newMaxStories);
        repoFactory.getBoardColumnRepo().persist(columnDoing);

        // 3. Mettre à jour la colonne -DONE
        // On applique la même limite WIP aux deux colonnes du groupe
        columnDone.setName(baseNameTrimmed + " - DONE");
        columnDone.setMaxStories(newMaxStories);
        repoFactory.getBoardColumnRepo().persist(columnDone);

        return "redirect:/boards/" + boardId;
    }

    @PostMapping("/{columnId}/delete-group")
    public String deleteSplitGroup(
            @PathVariable("boardId") final long boardId, // Added final
            @PathVariable("columnId") final long doingColumnId, // Added final
            final RedirectAttributes redirectAttributes) { // Added final

        final BoardColumn columnDoing = repoFactory.getBoardColumnRepo().find(doingColumnId); // Added final

        if (columnDoing == null || columnDoing.getBoardId() != boardId || !columnDoing.getName().endsWith(" - DOING")) {
            return "redirect:/boards/" + boardId;
        }

        // 1. Trouver la colonne -DONE correspondante
        final Collection<BoardColumn> allColumns = repoFactory.getBoardColumnRepo().findByBoardId(boardId); // Added final
        final BoardColumn columnDone = allColumns.stream() // Added final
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
        final long storyCountDoing = repoFactory.getStoryRepo().countByColumnId(doingColumnId); // Added final
        final long storyCountDone = repoFactory.getStoryRepo().countByColumnId(columnDone.getId()); // Added final

        if (storyCountDoing > 0 || storyCountDone > 0) {
            final String baseName = columnDoing.getName().replace(" - DOING", ""); // Added final
            redirectAttributes.addFlashAttribute("error_message",
                    "Cannot delete split group '" + baseName.trim() + "'. It contains stories.");
            return "redirect:/boards/" + boardId;
        }

        // 3. Suppression
        final int deletedPosition = columnDoing.getPosition(); // Added final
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