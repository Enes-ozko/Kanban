package fr.uha.ensisa.gl.GL2526.Goat.projest.config;

// Importe les classes de tes autres modules
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem.RepoFactoryMem;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.templateresolver.SpringResourceTemplateResolver;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;
import org.thymeleaf.templatemode.TemplateMode;

/**
 * C'est le fichier de configuration principal de Spring.
 * Il remplace les anciens fichiers XML.
 */
@Configuration
@EnableWebMvc
// 1. Dit à Spring de scanner ce package pour trouver les @Controller
// (Il va trouver ton HomeController)
@ComponentScan(basePackages = "fr.uha.ensisa.gl.GL2526.Goat.projest.controller")
public class MvcConfiguration implements WebMvcConfigurer {

    /**
     * C'est le "View Resolver" (Page 14).
     * Il dit à Spring où trouver les fichiers HTML.
     */
    @Bean
    public SpringResourceTemplateResolver templateResolver() {
        SpringResourceTemplateResolver templateResolver = new SpringResourceTemplateResolver();
        // Le dossier où sont tes vues (HTML)
        templateResolver.setPrefix("/WEB-INF/views/");
        // L'extension des fichiers de vue
        templateResolver.setSuffix(".html");
        templateResolver.setTemplateMode(TemplateMode.HTML);
        templateResolver.setCharacterEncoding("UTF-8");
        templateResolver.setCacheable(false); // Bien pour le développement
        return templateResolver;
    }

    @Bean
    public SpringTemplateEngine templateEngine() {
        SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(templateResolver());
        templateEngine.setEnableSpringELCompiler(true);
        return templateEngine;
    }

    @Bean
    public ThymeleafViewResolver viewResolver() {
        ThymeleafViewResolver viewResolver = new ThymeleafViewResolver();
        viewResolver.setTemplateEngine(templateEngine());
        viewResolver.setCharacterEncoding("UTF-8");
        return viewResolver;
    }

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