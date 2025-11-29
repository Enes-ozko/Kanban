package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Task;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;

import java.util.stream.Collectors;

@Controller
@RequestMapping("/tasks")
public class TaskController {

    @Autowired
    private RepoFactory repoFactory;

    @GetMapping
    public ModelAndView list() {
        ModelAndView modelAndView = new ModelAndView("tasks");
        modelAndView.addObject("tasks",
                repoFactory.getTaskRepo()
                           .findAll()
                           .stream()
                           .collect(Collectors.toList()));
        return modelAndView;
    }

    @PostMapping
    public String create(@RequestParam("name") String name) {

        if (name == null || name.isBlank()) {
            return "redirect:/tasks";
        }

        Task task = new Task(name.trim());
        repoFactory.getTaskRepo().persist(task);

        return "redirect:/tasks";
    }
}
