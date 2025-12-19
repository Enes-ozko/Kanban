package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Swimlane;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;

import java.util.Collection;
import java.util.Comparator;

@Controller
@RequestMapping("/boards/{boardId}/swimlanes")
public class SwimlaneController {

    @Autowired
    private RepoFactory repoFactory;

    @PostMapping
    public RedirectView create(
            @PathVariable("boardId") long boardId,
            @RequestParam("name") String name) {

        if (name == null || name.isBlank()) {
            return new RedirectView("/boards/" + boardId, true);
        }

        Collection<Swimlane> existingSwimlanes = repoFactory.getSwimlaneRepo().findByBoardId(boardId);

        Swimlane lastSwimlane = existingSwimlanes.stream()
                .max(Comparator.comparingInt(Swimlane::getPosition))
                .orElse(null);

        int newPosition;

        if (lastSwimlane != null) {
            newPosition = lastSwimlane.getPosition();
            lastSwimlane.setPosition(lastSwimlane.getPosition() + 1);
            repoFactory.getSwimlaneRepo().persist(lastSwimlane);
        } else {
            newPosition = 1;
        }

        Swimlane newSwimlane = new Swimlane(boardId, name.trim(), newPosition);
        repoFactory.getSwimlaneRepo().persist(newSwimlane);

        return new RedirectView("/boards/" + boardId, true);
    }

    @GetMapping("/edit/{swimlaneId}")
    public ModelAndView showEditForm(
            @PathVariable("boardId") long boardId,
            @PathVariable("swimlaneId") long swimlaneId) {

        Swimlane swimlane = repoFactory.getSwimlaneRepo().find(swimlaneId);

        if (swimlane == null || swimlane.getBoardId() != boardId) {
            return new ModelAndView("redirect:/boards/" + boardId);
        }

        ModelAndView mav = new ModelAndView("swimlane-edit");
        mav.addObject("boardId", boardId);
        mav.addObject("swimlane", swimlane);
        return mav;
    }

    @PostMapping("/{swimlaneId}/move")
    public RedirectView moveSwimlane(
            @PathVariable("boardId") long boardId,
            @PathVariable("swimlaneId") long swimlaneId,
            @RequestParam("newPosition") int newPosition) {

        Swimlane swimlaneToMove = repoFactory.getSwimlaneRepo().find(swimlaneId);

        if (swimlaneToMove == null || swimlaneToMove.getBoardId() != boardId) {
            return new RedirectView("/boards/" + boardId, true);
        }

        int oldPosition = swimlaneToMove.getPosition();

        if (oldPosition == newPosition) {
            return new RedirectView("/boards/" + boardId, true);
        }

        Collection<Swimlane> allSwimlanes = repoFactory.getSwimlaneRepo().findByBoardId(boardId);
        int maxPosition = allSwimlanes.size();
        int finalNewPosition = Math.max(1, Math.min(newPosition, maxPosition));

        if (finalNewPosition < oldPosition) {
            allSwimlanes.stream()
                    .filter(s -> s.getPosition() >= finalNewPosition && s.getPosition() < oldPosition)
                    .forEach(s -> {
                        s.setPosition(s.getPosition() + 1);
                        repoFactory.getSwimlaneRepo().persist(s);
                    });
        } else {
            allSwimlanes.stream()
                    .filter(s -> s.getPosition() > oldPosition && s.getPosition() <= finalNewPosition)
                    .forEach(s -> {
                        s.setPosition(s.getPosition() - 1);
                        repoFactory.getSwimlaneRepo().persist(s);
                    });
        }

        swimlaneToMove.setPosition(finalNewPosition);
        repoFactory.getSwimlaneRepo().persist(swimlaneToMove);

        return new RedirectView("/boards/" + boardId, true);
    }

    @PostMapping("/{swimlaneId}/delete")
    public String deleteSwimlane(
            @PathVariable("boardId") long boardId,
            @PathVariable("swimlaneId") long swimlaneId,
            RedirectAttributes redirectAttributes) {

        Swimlane swimlaneToDelete = repoFactory.getSwimlaneRepo().find(swimlaneId);

        if (swimlaneToDelete == null || swimlaneToDelete.getBoardId() != boardId) {
            return "redirect:/boards/" + boardId;
        }

        long storyCount = repoFactory.getStoryRepo()
                .findByBoard(boardId)
                .stream()
                .filter(story -> story.getSwimlaneId() == swimlaneId)
                .count();

        if (storyCount > 0) {
            redirectAttributes.addFlashAttribute(
                    "error_message",
                    "Cannot delete swimlane '" + swimlaneToDelete.getName() + "'. It contains " + storyCount + " stories."
            );
            return "redirect:/boards/" + boardId;
        }

        int deletedPosition = swimlaneToDelete.getPosition();
        repoFactory.getSwimlaneRepo().remove(swimlaneId);

        Collection<Swimlane> allSwimlanes = repoFactory.getSwimlaneRepo().findByBoardId(boardId);
        allSwimlanes.stream()
                .filter(s -> s.getPosition() > deletedPosition)
                .forEach(s -> {
                    s.setPosition(s.getPosition() - 1);
                    repoFactory.getSwimlaneRepo().persist(s);
                });

        return "redirect:/boards/" + boardId;
    }

    @PostMapping("/{swimlaneId}/edit")
    public RedirectView editSwimlane(
            @PathVariable("boardId") long boardId,
            @PathVariable("swimlaneId") long swimlaneId,
            @RequestParam("name") String newName) {

        Swimlane swimlaneToEdit = repoFactory.getSwimlaneRepo().find(swimlaneId);

        if (swimlaneToEdit == null || swimlaneToEdit.getBoardId() != boardId) {
            return new RedirectView("/boards/" + boardId, true);
        }

        if (newName == null || newName.isBlank()) {
            return new RedirectView("/boards/" + boardId, true);
        }

        swimlaneToEdit.setName(newName.trim());
        repoFactory.getSwimlaneRepo().persist(swimlaneToEdit);

        return new RedirectView("/boards/" + boardId, true);
    }
}
