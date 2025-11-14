package fr.uha.ensisa.gl.GL2526.Goat.projest.config;

// Importe les classes de tes autres modules
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem.RepoFactoryMem;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * C'est le fichier de configuration principal de Spring.
 * Il remplace les anciens fichiers XML.
 */
@Configuration
// 1. Dit à Spring de scanner ce package pour trouver les @Controller
// (Il va trouver ton HomeController)
@ComponentScan(basePackages = "fr.uha.ensisa.gl.GL2526.Goat.projest.controller")
public class MvcConfiguration implements WebMvcConfigurer {

    /**
     * C'est l'étape de la Page 17.
     * On dit à Spring de créer un "singleton" de notre usine de repository
     * pour que nos contrôleurs puissent l'utiliser.
     */
    @Bean
    public RepoFactory getRepoFactory() {
        // On utilise l'implémentation "en mémoire" de notre module projest-repo-mem
        return new RepoFactoryMem();
    }
}