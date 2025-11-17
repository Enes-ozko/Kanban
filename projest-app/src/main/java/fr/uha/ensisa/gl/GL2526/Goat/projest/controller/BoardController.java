package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import fr.uha.ensisa.gl.GL2526.Goat.projest.Board;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;

@Controller
@RequestMapping("/boards")
public class BoardController {

    @Autowired
    private RepoFactory repoFactory;

    @GetMapping
    public ModelAndView list() {
        ModelAndView modelAndView = new ModelAndView("boards");
        modelAndView.addObject("boards", repoFactory.getBoardRepo()
                .findAll()
                .stream()
                .collect(Collectors.toList()));
        return modelAndView;
    }

    @PostMapping
    public String create(@RequestParam("name") String name,
            @RequestParam(value = "description", required = false) String description) {

        if (name == null || name.isBlank()) {
            return "redirect:/boards";
        }

        Board board = new Board(name.trim(), description == null ? null : description.trim());
        repoFactory.getBoardRepo().persist(board);

        return "redirect:/boards";
    }
}

