package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import java.io.IOException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.beans.factory.annotation.Autowired;
import fr.uha.ensisa.gl.GL2526.Goat.projest.Issue;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

@Controller
public class HomeController {

    @Autowired
    public RepoFactory repoFactory;

    @RequestMapping(value = "/hello")
    public ModelAndView hello(@RequestParam(required = false, defaultValue = "World") String name) {
        ModelAndView ret = new ModelAndView("home");
        ret.addObject("name", name);
        return ret;
    }

    @RequestMapping(value = "/list")
    public ModelAndView list() {
        ModelAndView ret = new ModelAndView("list");

        // Convertit la Collection en Liste afin d'éviter le problème du .size dans Thymeleaf
        ret.addObject("tests", repoFactory.getIssueRepo().findAll()
                .stream().collect(Collectors.toList()));

        return ret;
    }

    @RequestMapping(value="/create")
    public String create(@RequestParam(required=true) String testName) throws IOException {

        Issue newIssue = new Issue();

        long id = repoFactory.getIssueRepo().count() + 1;
        while (repoFactory.getIssueRepo().find(id) != null) id++;

        newIssue.setId(id);
        newIssue.setName(testName);

        repoFactory.getIssueRepo().persist(newIssue);

        return "redirect:/list";
    }

    @GetMapping("/login")
    public String login() {
        return "redirect:/login.html";
    }

    @GetMapping("/welcome")
    public String welcome(@RequestParam(name = "username", required = false) String username) {
        if (username == null || username.isBlank()) {
            return "redirect:/welcome.html";
        }
        String encoded = UriUtils.encode(username, StandardCharsets.UTF_8);
        return "redirect:/welcome.html?username=" + encoded;
    }
}
