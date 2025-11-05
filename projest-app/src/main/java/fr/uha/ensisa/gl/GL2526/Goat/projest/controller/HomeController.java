// Le package correspond à ton dossier
package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.beans.factory.annotation.Autowired;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;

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
}