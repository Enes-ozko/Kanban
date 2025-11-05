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

    // ======================================================
    // == LIGNE MANQUANTE (Page 17) [cite: 527-531] =========
    // ======================================================
    @Autowired
    public RepoFactory repoFactory;
    // ======================================================


    /**
     * C'est le "mapping" de la Page 14.
     * Il répond à l'URL /hello
     */
    @RequestMapping(value = "/hello")
    public ModelAndView hello(@RequestParam(required = false, defaultValue = "World") String name) {
        // Indique que la vue à utiliser est "home" (donc /WEB-INF/views/home.html)
        ModelAndView ret = new ModelAndView("home");

        // Ajoute la variable "name" au modèle
        ret.addObject("name", name);
        return ret;
    }
}