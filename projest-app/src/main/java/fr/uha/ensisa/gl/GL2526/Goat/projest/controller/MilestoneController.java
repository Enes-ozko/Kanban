package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import java.time.LocalDate;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Milestone;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;

@Controller
@RequestMapping("/milestones")
public class MilestoneController {

    @Autowired
    private RepoFactory repoFactory;

    @GetMapping
    public ModelAndView list() {
        ModelAndView modelAndView = new ModelAndView("milestones");
        modelAndView.addObject("milestones", repoFactory.getMilestoneRepo()
                .findAll()
                .stream()
                .collect(Collectors.toList()));
        return modelAndView;
    }

    @PostMapping
    public String create(
            @RequestParam("name") String name,
            @RequestParam(value = "startDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        if (name == null || name.isBlank()) {
            return "redirect:/milestones";
        }

        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            return "redirect:/milestones";
        }

        Milestone milestone = new Milestone(name.trim());
        milestone.setStartDate(startDate);
        milestone.setEndDate(endDate);

        repoFactory.getMilestoneRepo().persist(milestone);

        return "redirect:/milestones";
    }
}

